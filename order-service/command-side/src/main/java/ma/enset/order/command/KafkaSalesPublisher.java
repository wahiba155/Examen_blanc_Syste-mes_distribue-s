package ma.enset.order.command;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.enset.contracts.OrderMessages.*;
import org.apache.kafka.clients.admin.NewTopic;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.*;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component @ProcessingGroup("order-sales")
public class KafkaSalesPublisher {
    private final KafkaTemplate<String,String> kafka;
    private final ObjectMapper json;
    public KafkaSalesPublisher(KafkaTemplate<String,String> kafka, ObjectMapper json) { this.kafka=kafka; this.json=json; }
    @Bean NewTopic salesTopic() { return TopicBuilder.name("order-activated").partitions(1).replicas(1).config("retention.ms",Long.toString(Duration.ofDays(7).toMillis())).build(); }
    @EventHandler @DisallowReplay
    public void on(OrderActivated e) throws Exception {
        // Accusé Kafka avant validation du token Axon MySQL : publication au moins une fois.
        kafka.send("order-activated",null,e.activatedAt().toEpochMilli(),e.id(),json.writeValueAsString(new OrderSale(e.id(),e.total(),e.activatedAt()))).get(30,TimeUnit.SECONDS);
    }
}
