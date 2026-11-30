package ma.enset.customer.command;

import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import ma.enset.contracts.CustomerMessages.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerCommandController {
    private final CommandGateway commands;
    public CustomerCommandController(CommandGateway commands) { this.commands = commands; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> create(@Valid @RequestBody CustomerInput input) {
        String id = UUID.randomUUID().toString();
        commands.sendAndWait(new CreateCustomer(id, input.name(), input.address(), input.email(), input.phone()));
        return Map.of("id", id);
    }
    @PutMapping("/{id}")
    public Map<String,String> update(@PathVariable String id, @Valid @RequestBody CustomerInput input) {
        commands.sendAndWait(new UpdateCustomer(id, input.name(), input.address(), input.email(), input.phone()));
        return Map.of("id", id);
    }
}
