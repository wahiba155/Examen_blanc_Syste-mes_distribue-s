package ma.enset.order.query;
import java.math.BigDecimal;
import jakarta.persistence.*;
@Entity @Table(name="order_items")
public class OrderItemEntity {
    @Id public String id;
    public String productId;
    public int quantity;
    @Column(precision=19,scale=2) public BigDecimal unitPrice;
    @Column(precision=7,scale=6) public BigDecimal discount;
    public OrderItemEntity() { }
}
