package ma.enset.inventory.query;

import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.InventoryMessages.*;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class InventoryQueryController {
    private final QueryGateway queries;
    public InventoryQueryController(QueryGateway queries) { this.queries=queries; }
    @GetMapping("/categories") public List<CategoryView> categories() { return queries.query(new GetCategories(),CategoryList.class).orTimeout(10,TimeUnit.SECONDS).join().categories(); }
    @GetMapping("/products") public List<ProductView> products() { return queries.query(new GetProducts(),ProductList.class).orTimeout(10,TimeUnit.SECONDS).join().products(); }
    @GetMapping("/products/{id}") public ResponseEntity<ProductView> product(@PathVariable String id) { return ResponseEntity.ofNullable(queries.query(new GetProduct(id),ProductView.class).orTimeout(10,TimeUnit.SECONDS).join()); }
}
