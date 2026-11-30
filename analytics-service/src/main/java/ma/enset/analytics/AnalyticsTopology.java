package ma.enset.analytics;

import java.math.BigDecimal;
import java.time.Duration;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.enset.contracts.OrderMessages.OrderSale;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.*;
import org.apache.kafka.streams.state.*;
import org.springframework.context.annotation.*;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JsonSerde;

@Configuration @EnableKafkaStreams
public class AnalyticsTopology {
    public record Totals(long count, BigDecimal total) { }
    @Bean KStream<String,OrderSale> orderStream(StreamsBuilder builder,ObjectMapper json) {
        var saleSerde=new JsonSerde<>(OrderSale.class,json).noTypeInfo();
        var totalSerde=new JsonSerde<>(Totals.class,json).noTypeInfo();
        builder.addStateStore(Stores.keyValueStoreBuilder(Stores.persistentKeyValueStore("seen-orders"),Serdes.String(),Serdes.Long()));
        KStream<String,OrderSale> sales=builder.stream("order-activated",Consumed.with(Serdes.String(),Serdes.String()))
            .mapValues(value -> {
                try { return json.readValue(value,OrderSale.class); }
                catch (Exception ex) { throw new IllegalArgumentException("Événement de vente invalide",ex); }
            })
            .filter((key,sale) -> sale.orderId()!=null && sale.total()!=null && sale.total().signum()>=0 && sale.activatedAt()!=null)
            .selectKey((key,sale) -> sale.orderId())
            .repartition(Repartitioned.with(Serdes.String(),saleSerde));
        KStream<String,OrderSale> unique=sales.process(() -> new ContextualProcessor<String,OrderSale,String,OrderSale>() {
            private KeyValueStore<String,Long> seen;
            @Override public void init(ProcessorContext<String,OrderSale> context) { super.init(context); seen=context.getStateStore("seen-orders"); }
            @Override public void process(org.apache.kafka.streams.processor.api.Record<String,OrderSale> record) {
                if (seen.get(record.key())==null) {
                    seen.put(record.key(),record.value().activatedAt().toEpochMilli());
                    context().forward(record.withTimestamp(record.value().activatedAt().toEpochMilli()));
                }
            }
        },"seen-orders");
        unique.groupBy((id,sale) -> "all",Grouped.with(Serdes.String(),saleSerde))
            .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5)))
            .aggregate(() -> new Totals(0,BigDecimal.ZERO),
                (key,sale,total) -> new Totals(total.count()+1,total.total().add(sale.total())),
                Materialized.<String,Totals,WindowStore<org.apache.kafka.common.utils.Bytes,byte[]>>as("order-windows")
                    .withKeySerde(Serdes.String()).withValueSerde(totalSerde).withRetention(Duration.ofDays(1)))
            .toStream().foreach((window,total) -> System.out.printf("Fenêtre [%s,%s[ : nombre=%d, montant=%s%n",window.window().startTime(),window.window().endTime(),total.count(),total.total()));
        return unique;
    }
}
