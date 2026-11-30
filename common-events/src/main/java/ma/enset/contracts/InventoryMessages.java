package ma.enset.contracts;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class InventoryMessages {
    private InventoryMessages() { }
    public enum ProductStatus { AVAILABLE, OUT_OF_STOCK, IN_PRODUCTION, ABANDONED }
    public record CreateCategory(@TargetAggregateIdentifier String id, String name, String description) { }
    public record CategoryCreated(String id, String name, String description) { }
    public record CategoryView(String id, String name, String description) { }
    public record GetCategories() { }
    public record GetCategory(String id) { }
    public record CategoryInput(@NotBlank String name, @NotBlank String description) { }
    public record CreateProduct(@TargetAggregateIdentifier String id, String name, BigDecimal price, int stockQuantity, ProductStatus status, String categoryId) { }
    public record UpdateProduct(@TargetAggregateIdentifier String id, String name, BigDecimal price, ProductStatus status, String categoryId) { }
    public record SetStock(@TargetAggregateIdentifier String id, int quantity) { }
    public record ReserveStock(@TargetAggregateIdentifier String id, String orderId, int quantity) { }
    public record ReleaseStock(@TargetAggregateIdentifier String id, String orderId) { }
    public record ProductSaved(String id, String name, BigDecimal price, int stockQuantity, ProductStatus status, String categoryId) { }
    public record StockReserved(String id, String orderId, int quantity) { }
    public record StockReleased(String id, String orderId, int quantity) { }
    public record StockSet(String id, int quantity, ProductStatus status) { }
    public record ProductView(String id, String name, BigDecimal price, int stockQuantity, ProductStatus status, String categoryId) { }
    public record GetProducts() { }
    public record GetProduct(String id) { }
    public record ProductInput(@NotBlank String name, @NotNull @DecimalMin(value="0", inclusive=false) BigDecimal price, @Min(0) int stockQuantity, @NotNull ProductStatus status, @NotBlank String categoryId) { }
    public record StockInput(@Min(0) int quantity) { }
}
