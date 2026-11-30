package ma.enset.customer.query;

import java.util.List;
import ma.enset.contracts.CustomerMessages.*;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @ProcessingGroup("customer-projection")
public class CustomerProjection {
    private final CustomerRepository repository;
    public CustomerProjection(CustomerRepository repository) { this.repository = repository; }
    @EventHandler @Transactional
    public void on(CustomerSaved e) {
        var row = new CustomerEntity();
        row.id=e.id(); row.name=e.name(); row.address=e.address(); row.email=e.email(); row.phone=e.phone();
        repository.save(row);
    }
    @QueryHandler public CustomerList handle(GetCustomers q) { return new CustomerList(repository.findAll().stream().map(this::view).toList()); }
    @QueryHandler public CustomerView handle(GetCustomer q) { return repository.findById(q.id()).map(this::view).orElse(null); }
    private CustomerView view(CustomerEntity e) { return new CustomerView(e.id,e.name,e.address,e.email,e.phone); }
}
