package ma.enset.inventory.query;
import org.axonframework.config.ConfigurerModule;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.context.annotation.*;
@Configuration
public class ProcessingConfig {
    @Bean ConfigurerModule reliableProjection() {
        return configurer -> configurer.eventProcessing(p -> p.registerDefaultListenerInvocationErrorHandler(c -> PropagatingErrorHandler.instance()));
    }
}
