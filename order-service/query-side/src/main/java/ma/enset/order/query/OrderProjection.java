package ma.enset.order.query;

import java.math.*;
import java.util.List;
import ma.enset.contracts.OrderMessages.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @ProcessingGroup("order-projection")
public class OrderProjection {
    private final OrderRepository repository;
    public OrderProjection(OrderRepository repository) { this.repository=repository; }
    @EventHandler @Transactional public void on(OrderCreated e) {
        var o=new OrderEntity(); o.id=e.id(); o.customerId=e.customerId(); o.orderDate=e.orderDate(); o.deliveryDate=e.deliveryDate(); o.deliveryAddress=e.deliveryAddress(); o.status=OrderStatus.CREATED; repository.save(o);
    }
    @EventHandler @Transactional public void on(OrderItemAdded e) {
        var o=repository.findById(e.id()).orElseThrow();
        if (o.items.stream().noneMatch(i -> i.id.equals(e.itemId()))) {
            var i=new OrderItemEntity(); i.id=e.itemId(); i.productId=e.productId(); i.quantity=e.quantity(); i.unitPrice=e.unitPrice(); i.discount=e.discount(); o.items.add(i); repository.save(o);
        }
    }
    @EventHandler @Transactional public void on(OrderActivated e) { updateStatus(e.id(),OrderStatus.ACTIVATED); }
    @EventHandler @Transactional public void on(OrderStatusChanged e) { updateStatus(e.id(),e.status()); }
    private void updateStatus(String id, OrderStatus status) { var o=repository.findById(id).orElseThrow(); o.status=status; repository.save(o); }
    @QueryHandler @Transactional(readOnly=true) public OrderList handle(GetOrders q) { return new OrderList(repository.findAll().stream().map(this::view).toList()); }
    @QueryHandler @Transactional(readOnly=true) public OrderView handle(GetOrder q) { return repository.findById(q.id()).map(this::view).orElse(null); }
    private OrderView view(OrderEntity o) {
        var lines=o.items.stream().map(i -> new ItemView(i.id,i.productId,i.quantity,i.unitPrice,i.discount)).toList();
        var total=lines.stream().map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())).multiply(BigDecimal.ONE.subtract(i.discount())))
            .reduce(BigDecimal.ZERO,BigDecimal::add).setScale(2,RoundingMode.HALF_UP);
        return new OrderView(o.id,o.customerId,o.orderDate,o.deliveryDate,o.deliveryAddress,o.status,lines,total);
    }
}
