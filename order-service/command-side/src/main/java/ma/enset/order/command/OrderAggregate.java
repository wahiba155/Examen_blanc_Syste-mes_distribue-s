package ma.enset.order.command;

import java.math.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.CustomerMessages.*;
import ma.enset.contracts.InventoryMessages.*;
import ma.enset.contracts.OrderMessages.*;
import ma.enset.order.command.OrderCommands.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class OrderAggregate {
    @AggregateIdentifier private String id;
    private OrderStatus status;
    private final List<ItemView> items=new ArrayList<>();
    protected OrderAggregate() { }

    @CommandHandler public OrderAggregate(CreateOrder c, QueryGateway queries) {
        if (c.deliveryDate()==null || c.deliveryDate().isBefore(LocalDate.now()) || c.deliveryAddress()==null || c.deliveryAddress().isBlank()) throw new IllegalArgumentException("Livraison invalide");
        if (queries.query(new GetCustomer(c.customerId()),CustomerView.class).orTimeout(10,TimeUnit.SECONDS).join()==null) throw new IllegalArgumentException("Client inexistant");
        apply(new OrderCreated(c.id(),c.customerId(),Instant.now(),c.deliveryDate(),c.deliveryAddress()));
    }
    @CommandHandler public void handle(AddOrderItem c, QueryGateway queries) {
        if (status!=OrderStatus.CREATED) throw new IllegalStateException("Seule une commande créée peut être modifiée");
        if (c.quantity()<=0 || c.discount()==null || c.discount().signum()<0 || c.discount().compareTo(BigDecimal.ONE)>0) throw new IllegalArgumentException("Quantité ou remise invalide (remise entre 0 et 1)");
        if (c.discount().stripTrailingZeros().scale()>6) throw new IllegalArgumentException("Remise limitée à six décimales");
        if (items.stream().anyMatch(i -> i.id().equals(c.itemId()))) return;
        ProductView product=queries.query(new GetProduct(c.productId()),ProductView.class).orTimeout(10,TimeUnit.SECONDS).join();
        if (product==null) throw new IllegalArgumentException("Produit inexistant");
        apply(new OrderItemAdded(id,c.itemId(),c.productId(),c.quantity(),product.price(),c.discount()));
    }
    @CommandHandler public void handle(ChangeOrderStatus c, CommandGateway commands) {
        if (c.status()==status) return; // répétition HTTP : pas de nouvel événement.
        boolean allowed=switch (status) {
            case CREATED -> c.status()==OrderStatus.ACTIVATED || c.status()==OrderStatus.ABANDONED;
            case ACTIVATED -> c.status()==OrderStatus.PREPARING;
            case PREPARING -> c.status()==OrderStatus.SHIPPED;
            case SHIPPED -> c.status()==OrderStatus.DELIVERED;
            default -> false;
        };
        if (!allowed) throw new IllegalStateException("Transition de statut interdite : "+status+" → "+c.status());
        if (c.status()==OrderStatus.ACTIVATED) {
            if (items.isEmpty()) throw new IllegalStateException("Une commande vide ne peut pas être activée");
            Map<String,Integer> quantities=new LinkedHashMap<>();
            items.forEach(i -> quantities.merge(i.productId(),i.quantity(),Math::addExact));
            // L'agrégat produit contrôle le stock sous verrou Axon, pas la projection éventuellement en retard.
            try {
                for (var line:quantities.entrySet()) commands.sendAndWait(new ReserveStock(line.getKey(),id,line.getValue()));
            } catch (RuntimeException failure) {
                for (String product:quantities.keySet()) {
                    try { commands.sendAndWait(new ReleaseStock(product,id)); }
                    catch (RuntimeException compensation) { failure.addSuppressed(compensation); }
                }
                throw failure;
            }
            apply(new OrderActivated(id,total(),Instant.now()));
        } else apply(new OrderStatusChanged(id,c.status()));
    }
    private BigDecimal total() {
        return items.stream().map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())).multiply(BigDecimal.ONE.subtract(i.discount())))
            .reduce(BigDecimal.ZERO,BigDecimal::add).setScale(2,RoundingMode.HALF_UP);
    }
    @EventSourcingHandler public void on(OrderCreated e) { id=e.id(); status=OrderStatus.CREATED; }
    @EventSourcingHandler public void on(OrderItemAdded e) { items.add(new ItemView(e.itemId(),e.productId(),e.quantity(),e.unitPrice(),e.discount())); }
    @EventSourcingHandler public void on(OrderActivated e) { status=OrderStatus.ACTIVATED; }
    @EventSourcingHandler public void on(OrderStatusChanged e) { status=e.status(); }
}
