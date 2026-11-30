package ma.enset.customer.command;

import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.enset.customer.command.CustomerCommands.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerCommandController {
    public record CustomerInput(@NotBlank String name,@NotBlank String address,@NotBlank @Email String email,@NotBlank String phone) { }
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
