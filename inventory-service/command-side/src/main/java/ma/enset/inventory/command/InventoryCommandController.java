package ma.enset.inventory.command;

import java.util.*;
import java.math.BigDecimal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.enset.contracts.InventoryMessages.*;
import ma.enset.inventory.command.InventoryCommands.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class InventoryCommandController {
    public record CategoryInput(@NotBlank String name,@NotBlank String description) { }
    public record ProductInput(@NotBlank String name,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=17,fraction=2) BigDecimal price,@Min(0) int stockQuantity,@NotNull ProductStatus status,@NotBlank String categoryId) { }
    public record StockInput(@NotNull @Min(0) Integer quantity) { }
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
