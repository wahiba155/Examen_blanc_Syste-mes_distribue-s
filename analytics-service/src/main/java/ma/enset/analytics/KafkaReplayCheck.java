package ma.enset.analytics;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.enset.contracts.OrderMessages.OrderSale;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.state.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Component;

/** Test de démarrage : republie un vrai événement existant, jamais une vente artificielle. */
@Component @Profile("test")
public class KafkaReplayCheck implements CommandLineRunner {
    private final StreamsBuilderFactoryBean factory;
    private final ObjectMapper json;
    private final String servers;
    public KafkaReplayCheck(StreamsBuilderFactoryBean factory,ObjectMapper json,@Value("${spring.kafka.bootstrap-servers}") String servers) { this.factory=factory; this.json=json; this.servers=servers; }
    @Override public void run(String... args) throws Exception {
        var partition=new TopicPartition("order-activated",0);
        ConsumerRecord<String,String> original=null;
        var consumerProperties=new Properties();
        consumerProperties.put("bootstrap.servers",servers); consumerProperties.put("key.deserializer",StringDeserializer.class); consumerProperties.put("value.deserializer",StringDeserializer.class);
        consumerProperties.put("enable.auto.commit","false"); consumerProperties.put("isolation.level","read_committed");
        try (var consumer=new KafkaConsumer<String,String>(consumerProperties)) {
            consumer.assign(List.of(partition)); consumer.seekToBeginning(List.of(partition));
            for (int i=0;i<30 && original==null;i++) {
                var records=consumer.poll(Duration.ofSeconds(1));
                if (!records.isEmpty()) original=records.iterator().next();
            }
        }
        if (original==null) throw new IllegalStateException("TEST Kafka : activer d'abord une commande réelle");
        var sale=json.readValue(original.value(),OrderSale.class);
        long start=sale.activatedAt().toEpochMilli()/5000*5000;
        ReadOnlyWindowStore<String,AnalyticsTopology.Totals> store=null;
        for (int i=0;i<120 && store==null;i++) {
            var streams=factory.getKafkaStreams();
            if (streams!=null && streams.state()==KafkaStreams.State.RUNNING) {
                try { store=streams.store(StoreQueryParameters.fromNameAndType("order-windows",QueryableStoreTypes.windowStore())); }
                catch (org.apache.kafka.streams.errors.InvalidStateStoreException ignored) { }
            }
            if (store==null) Thread.sleep(1000);
        }
        if (store==null) throw new IllegalStateException("TEST Kafka : store indisponible");
        AnalyticsTopology.Totals before=null;
        for (int i=0;i<30 && before==null;i++) { before=store.fetch("all",start); if (before==null) Thread.sleep(1000); }
        if (before==null) throw new IllegalStateException("TEST Kafka : fenêtre d'origine absente (rétention 24 h)");
        var producerProperties=new Properties();
        producerProperties.put("bootstrap.servers",servers); producerProperties.put("key.serializer",StringSerializer.class); producerProperties.put("value.serializer",StringSerializer.class); producerProperties.put("acks","all");
        long offset;
        try (var producer=new KafkaProducer<String,String>(producerProperties)) {
            offset=producer.send(new ProducerRecord<>("order-activated",0,original.timestamp(),original.key(),original.value())).get(30,TimeUnit.SECONDS).offset();
        }
        boolean processed=false;
        try (var admin=Admin.create(Map.of("bootstrap.servers",servers))) {
            for (int i=0;i<60 && !processed;i++) {
                var committed=admin.listConsumerGroupOffsets("order-analytics-v1").partitionsToOffsetAndMetadata().get(10,TimeUnit.SECONDS).get(partition);
                processed=committed!=null && committed.offset()>offset;
                if (!processed) Thread.sleep(500);
            }
        }
        var after=store.fetch("all",start);
        if (!processed || !before.equals(after)) throw new IllegalStateException("TEST Kafka : le doublon a modifié les statistiques ou n'a pas été consommé");
        System.out.printf("TEST Kafka REUSSI : événement réel orderId=%s répété à offset=%d et consommé. Fenêtre=%d, avant=%s, après=%s. Aucun double comptage.%n",sale.orderId(),offset,start,before,after);
    }
}
