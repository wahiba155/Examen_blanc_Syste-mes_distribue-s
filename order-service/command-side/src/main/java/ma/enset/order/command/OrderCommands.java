package ma.enset.order.command;
import java.math.BigDecimal;
import java.time.LocalDate;
import ma.enset.contracts.OrderMessages.OrderStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public final class OrderCommands {
    private OrderCommands() { }
    public record CreateOrder(@TargetAggregateIdentifier String id,String customerId,LocalDate deliveryDate,String deliveryAddress) { }
    public record AddOrderItem(@TargetAggregateIdentifier String id,String itemId,String productId,int quantity,BigDecimal discount) { }
    public record ChangeOrderStatus(@TargetAggregateIdentifier String id,OrderStatus status) { }
}
