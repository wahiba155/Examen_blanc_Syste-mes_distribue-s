package ma.enset.contracts;

import java.math.BigDecimal;
import java.util.List;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class InventoryMessages {
    private InventoryMessages() { }
    public enum ProductStatus { AVAILABLE, OUT_OF_STOCK, IN_PRODUCTION, ABANDONED }
    public record CategoryCreated(String id, String name, String description) { }
    public record CategoryView(String id, String name, String description) { }
    public record CategoryList(List<CategoryView> categories) { }
    public record GetCategories() { }
    public record GetCategory(String id) { }
    public record ReserveStock(@TargetAggregateIdentifier String id, String orderId, int quantity) { }
    public record ReleaseStock(@TargetAggregateIdentifier String id, String orderId) { }
    public record ProductSaved(String id, String name, BigDecimal price, int stockQuantity, ProductStatus status, String categoryId) { }
    public record StockReserved(String id, String orderId, int quantity) { }
    public record StockReleased(String id, String orderId, int quantity) { }
    public record StockSet(String id, int quantity, ProductStatus status) { }
    public record ProductView(String id, String name, BigDecimal price, int stockQuantity, ProductStatus status, String categoryId) { }
    public record ProductList(List<ProductView> products) { }
    public record GetProducts() { }
    public record GetProduct(String id) { }
}
