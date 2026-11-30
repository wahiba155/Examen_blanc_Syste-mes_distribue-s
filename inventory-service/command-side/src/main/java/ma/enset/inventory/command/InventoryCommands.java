package ma.enset.inventory.command;
import java.math.BigDecimal;
import ma.enset.contracts.InventoryMessages.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public final class InventoryCommands {
    private InventoryCommands() { }
    public record CreateCategory(@TargetAggregateIdentifier String id,String name,String description) { }
    public record CreateProduct(@TargetAggregateIdentifier String id,String name,BigDecimal price,int stockQuantity,ProductStatus status,String categoryId) { }
    public record UpdateProduct(@TargetAggregateIdentifier String id,String name,BigDecimal price,ProductStatus status,String categoryId) { }
    public record SetStock(@TargetAggregateIdentifier String id,int quantity) { }
}
