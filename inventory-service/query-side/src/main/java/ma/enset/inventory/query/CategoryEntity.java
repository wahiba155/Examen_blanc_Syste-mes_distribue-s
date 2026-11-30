package ma.enset.inventory.query;
import jakarta.persistence.*;
@Entity @Table(name="categories")
public class CategoryEntity {
    @Id public String id;
    public String name;
    public String description;
    public CategoryEntity() { }
}
