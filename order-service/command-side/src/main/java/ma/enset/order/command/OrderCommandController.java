package ma.enset.order.command;

import java.util.*;
import jakarta.validation.Valid;
import ma.enset.contracts.OrderMessages.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/orders")
public class OrderCommandController {
    private final CommandGateway commands;
    public OrderCommandController(CommandGateway commands) { this.commands=commands; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> create(@Valid @RequestBody OrderInput c) {
        String id=UUID.randomUUID().toString(); commands.sendAndWait(new CreateOrder(id,c.customerId(),c.deliveryDate(),c.deliveryAddress())); return Map.of("id",id);
    }
    @PostMapping("/{id}/items") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> item(@PathVariable String id,@Valid @RequestBody ItemInput c) {
        String itemId=UUID.randomUUID().toString(); commands.sendAndWait(new AddOrderItem(id,itemId,c.productId(),c.quantity(),c.discount())); return Map.of("id",itemId);
    }
    @PutMapping("/{id}/status") public Map<String,String> status(@PathVariable String id,@Valid @RequestBody StatusInput c) {
        commands.sendAndWait(new ChangeOrderStatus(id,c.status())); return Map.of("id",id);
    }
}
