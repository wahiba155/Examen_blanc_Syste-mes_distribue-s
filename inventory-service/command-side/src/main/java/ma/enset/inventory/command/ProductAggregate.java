package ma.enset.inventory.command;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.InventoryMessages.*;
import ma.enset.inventory.command.InventoryCommands.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class ProductAggregate {
    @AggregateIdentifier private String id;
    private int stock;
    private ProductStatus status;
    private final Map<String,Integer> reservations=new HashMap<>();
    protected ProductAggregate() { }
    @CommandHandler public ProductAggregate(CreateProduct c, QueryGateway queries) {
        check(c.name(),c.price(),c.stockQuantity(),c.status(),c.categoryId(),queries);
        apply(new ProductSaved(c.id(),c.name(),c.price(),c.stockQuantity(),normalize(c.status(),c.stockQuantity()),c.categoryId()));
    }
    @CommandHandler public void handle(UpdateProduct c, QueryGateway queries) {
        check(c.name(),c.price(),stock,c.status(),c.categoryId(),queries);
        apply(new ProductSaved(id,c.name(),c.price(),stock,normalize(c.status(),stock),c.categoryId()));
    }
    @CommandHandler public void handle(SetStock c) {
        if (c.quantity()<0) throw new IllegalArgumentException("Stock négatif interdit");
        apply(new StockSet(id,c.quantity(),normalize(status,c.quantity())));
    }
    @CommandHandler public void handle(ReserveStock c) {
        if (reservations.containsKey(c.orderId())) {
            if (reservations.get(c.orderId())!=c.quantity()) throw new IllegalStateException("Réservation existante différente");
            return;
        }
        if (c.quantity()<=0 || status!=ProductStatus.AVAILABLE || stock<c.quantity()) throw new IllegalStateException("Stock insuffisant ou produit indisponible : "+id);
        apply(new StockReserved(id,c.orderId(),c.quantity()));
    }
    @CommandHandler public void handle(ReleaseStock c) {
        Integer quantity=reservations.get(c.orderId());
        if (quantity!=null) apply(new StockReleased(id,c.orderId(),quantity));
    }
    private static void check(String name, BigDecimal price, int stock, ProductStatus status, String category, QueryGateway queries) {
        if (name==null || name.isBlank() || price==null || price.signum()<=0 || stock<0 || status==null) throw new IllegalArgumentException("Nom, prix, stock ou état invalide");
        if (price.stripTrailingZeros().scale()>2 || price.precision()-price.scale()>17) throw new IllegalArgumentException("Prix limité à 17 chiffres entiers et deux décimales");
        var found=queries.query(new GetCategory(category),CategoryView.class).orTimeout(10,TimeUnit.SECONDS).join();
        if (found==null) throw new IllegalArgumentException("Catégorie inexistante");
    }
    private static ProductStatus normalize(ProductStatus status, int stock) {
        if (status==ProductStatus.AVAILABLE && stock==0) return ProductStatus.OUT_OF_STOCK;
        if (status==ProductStatus.OUT_OF_STOCK && stock>0) return ProductStatus.AVAILABLE;
        return status;
    }
    @EventSourcingHandler public void on(ProductSaved e) { id=e.id(); stock=e.stockQuantity(); status=e.status(); }
    @EventSourcingHandler public void on(StockSet e) { stock=e.quantity(); status=e.status(); }
    @EventSourcingHandler public void on(StockReserved e) { reservations.put(e.orderId(),e.quantity()); stock-=e.quantity(); status=normalize(status,stock); }
    @EventSourcingHandler public void on(StockReleased e) { reservations.remove(e.orderId()); stock+=e.quantity(); status=normalize(status,stock); }
}
