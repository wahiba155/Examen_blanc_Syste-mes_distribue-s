package ma.enset.contracts;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import jakarta.validation.constraints.*;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class OrderMessages {
    private OrderMessages() { }
    public enum OrderStatus { CREATED, ACTIVATED, ABANDONED, PREPARING, SHIPPED, DELIVERED }
    public record CreateOrder(@TargetAggregateIdentifier String id, String customerId, LocalDate deliveryDate, String deliveryAddress) { }
    public record AddOrderItem(@TargetAggregateIdentifier String id, String itemId, String productId, int quantity, BigDecimal discount) { }
    public record ChangeOrderStatus(@TargetAggregateIdentifier String id, OrderStatus status) { }
    public record OrderCreated(String id, String customerId, Instant orderDate, LocalDate deliveryDate, String deliveryAddress) { }
    public record OrderItemAdded(String id, String itemId, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) { }
    public record OrderStatusChanged(String id, OrderStatus status) { }
    public record OrderActivated(String id, BigDecimal total, Instant activatedAt) { }
    public record ItemView(String id, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) { }
    public record OrderView(String id, String customerId, Instant orderDate, LocalDate deliveryDate, String deliveryAddress, OrderStatus status, List<ItemView> items, BigDecimal total) { }
    public record GetOrders() { }
    public record GetOrder(String id) { }
    public record OrderInput(@NotBlank String customerId, @NotNull @FutureOrPresent LocalDate deliveryDate, @NotBlank String deliveryAddress) { }
    public record ItemInput(@NotBlank String productId, @Min(1) int quantity, @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal discount) { }
    public record StatusInput(@NotNull OrderStatus status) { }
    // Identifiant de commande = clé de dédoublonnage, date métier = horodatage Kafka.
    public record OrderSale(String orderId, BigDecimal total, Instant activatedAt) { }
    public record WindowStats(long start, long end, long count, BigDecimal total) { }
}
