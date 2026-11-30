package ma.enset.inventory.command;

import java.util.*;
import jakarta.validation.Valid;
import ma.enset.contracts.InventoryMessages.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class InventoryCommandController {
    private final CommandGateway commands;
    public InventoryCommandController(CommandGateway commands) { this.commands=commands; }
    @PostMapping("/categories") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> category(@Valid @RequestBody CategoryInput c) {
        String id=UUID.randomUUID().toString(); commands.sendAndWait(new CreateCategory(id,c.name(),c.description())); return Map.of("id",id);
    }
    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> product(@Valid @RequestBody ProductInput c) {
        String id=UUID.randomUUID().toString(); commands.sendAndWait(new CreateProduct(id,c.name(),c.price(),c.stockQuantity(),c.status(),c.categoryId())); return Map.of("id",id);
    }
    @PutMapping("/products/{id}")
    public Map<String,String> update(@PathVariable String id, @Valid @RequestBody ProductInput c) {
        commands.sendAndWait(new UpdateProduct(id,c.name(),c.price(),c.status(),c.categoryId())); return Map.of("id",id);
    }
    @PutMapping("/products/{id}/stock")
    public Map<String,String> stock(@PathVariable String id, @Valid @RequestBody StockInput c) {
        commands.sendAndWait(new SetStock(id,c.quantity())); return Map.of("id",id);
    }
}
