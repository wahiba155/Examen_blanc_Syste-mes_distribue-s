package ma.enset.order.command;
import org.axonframework.config.ConfigurerModule;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.context.annotation.*;
@Configuration
public class ProcessingConfig {
    @Bean ConfigurerModule reliablePublication() {
        return configurer -> configurer.eventProcessing(p -> p.registerDefaultListenerInvocationErrorHandler(c -> PropagatingErrorHandler.instance()));
    }
}
