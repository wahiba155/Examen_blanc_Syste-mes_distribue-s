package ma.enset.inventory.query;
import java.math.BigDecimal;
import jakarta.persistence.*;
import ma.enset.contracts.InventoryMessages.ProductStatus;
@Entity @Table(name="products")
public class ProductEntity {
    @Id public String id;
    public String name;
    @Column(precision=19,scale=2) public BigDecimal price;
    public int stockQuantity;
    @Enumerated(EnumType.STRING) public ProductStatus status;
    // Référence locale au catalogue ; aucune relation JPA interservice.
    public String categoryId;
    public ProductEntity() { }
}
