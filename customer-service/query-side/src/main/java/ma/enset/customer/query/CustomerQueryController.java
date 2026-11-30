package ma.enset.customer.query;

import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.CustomerMessages.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/customers")
public class CustomerQueryController {
    private final QueryGateway queries;
    public CustomerQueryController(QueryGateway queries) { this.queries=queries; }
    @GetMapping public List<CustomerView> all() { return queries.query(new GetCustomers(), ResponseTypes.multipleInstancesOf(CustomerView.class)).orTimeout(10,TimeUnit.SECONDS).join(); }
    @GetMapping("/{id}") public ResponseEntity<CustomerView> one(@PathVariable String id) {
        return ResponseEntity.ofNullable(queries.query(new GetCustomer(id), CustomerView.class).orTimeout(10,TimeUnit.SECONDS).join());
    }
}
