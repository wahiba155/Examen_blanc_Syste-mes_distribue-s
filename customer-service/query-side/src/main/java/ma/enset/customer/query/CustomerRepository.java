package ma.enset.customer.query;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CustomerRepository extends JpaRepository<CustomerEntity,String> { }
