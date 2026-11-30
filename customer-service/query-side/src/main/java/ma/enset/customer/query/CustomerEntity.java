package ma.enset.customer.query;
import jakarta.persistence.*;
@Entity @Table(name="customers")
public class CustomerEntity {
    @Id public String id;
    public String name;
    public String address;
    public String email;
    public String phone;
    public CustomerEntity() { }
}
