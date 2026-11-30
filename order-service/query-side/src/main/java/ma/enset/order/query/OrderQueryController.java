package ma.enset.order.query;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.OrderMessages.*;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/orders")
public class OrderQueryController {
    private final QueryGateway queries;
    public OrderQueryController(QueryGateway queries) { this.queries=queries; }
    @GetMapping public List<OrderView> all() { return queries.query(new GetOrders(),OrderList.class).orTimeout(10,TimeUnit.SECONDS).join().orders(); }
    @GetMapping("/{id}") public ResponseEntity<OrderView> one(@PathVariable String id) { return ResponseEntity.ofNullable(queries.query(new GetOrder(id),OrderView.class).orTimeout(10,TimeUnit.SECONDS).join()); }
}
