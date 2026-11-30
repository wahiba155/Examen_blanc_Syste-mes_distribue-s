package ma.enset.analytics;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.*;
import org.springframework.http.*;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/analytics")
public class AnalyticsController {
    public record WindowStats(long start,long end,long count,BigDecimal total) { }
    private final StreamsBuilderFactoryBean factory;
    public AnalyticsController(StreamsBuilderFactoryBean factory) { this.factory=factory; }
    @GetMapping("/windows") public ResponseEntity<?> windows() {
        var streams=factory.getKafkaStreams();
        if (streams==null || streams.state()!=KafkaStreams.State.RUNNING) return unavailable();
        try {
            ReadOnlyWindowStore<String,AnalyticsTopology.Totals> store=streams.store(StoreQueryParameters.fromNameAndType("order-windows",QueryableStoreTypes.windowStore()));
            List<WindowStats> rows=new ArrayList<>();
            try (var entries=store.fetch("all",Instant.now().minus(Duration.ofDays(1)),Instant.now())) {
                entries.forEachRemaining(e -> rows.add(new WindowStats(e.key,e.key+5000,e.value.count(),e.value.total())));
            }
            return ResponseEntity.ok(rows.reversed().stream().limit(120).toList());
        } catch (InvalidStateStoreException ex) { return unavailable(); }
    }
    private ResponseEntity<?> unavailable() { return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("message","Kafka Streams en cours de démarrage ou de restauration")); }
}
