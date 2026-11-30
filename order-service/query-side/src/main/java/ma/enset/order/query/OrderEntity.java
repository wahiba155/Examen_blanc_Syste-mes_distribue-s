package ma.enset.order.query;
import java.time.*;
import java.util.*;
import jakarta.persistence.*;
import ma.enset.contracts.OrderMessages.OrderStatus;
@Entity @Table(name="orders")
public class OrderEntity {
    @Id public String id;
    public String customerId;
    public Instant orderDate;
    public LocalDate deliveryDate;
    public String deliveryAddress;
    @Enumerated(EnumType.STRING) public OrderStatus status;
    @OneToMany(cascade=CascadeType.ALL, orphanRemoval=true)
    @JoinColumn(name="order_id",nullable=false)
    public List<OrderItemEntity> items=new ArrayList<>();
    public OrderEntity() { }
}
