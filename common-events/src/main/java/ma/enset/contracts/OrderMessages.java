package ma.enset.contracts;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public final class OrderMessages {
    private OrderMessages() { }
    public enum OrderStatus { CREATED, ACTIVATED, ABANDONED, PREPARING, SHIPPED, DELIVERED }
    public record OrderCreated(String id, String customerId, Instant orderDate, LocalDate deliveryDate, String deliveryAddress) { }
    public record OrderItemAdded(String id, String itemId, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) { }
    public record OrderStatusChanged(String id, OrderStatus status) { }
    public record OrderActivated(String id, BigDecimal total, Instant activatedAt) { }
    public record ItemView(String id, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) { }
    public record OrderView(String id, String customerId, Instant orderDate, LocalDate deliveryDate, String deliveryAddress, OrderStatus status, List<ItemView> items, BigDecimal total) { }
    public record OrderList(List<OrderView> orders) { }
    public record GetOrders() { }
    public record GetOrder(String id) { }
    // Identifiant de commande = clé de dédoublonnage, date métier = horodatage Kafka.
    public record OrderSale(String orderId, BigDecimal total, Instant activatedAt) { }
}
