package ma.enset.order.command;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import ma.enset.contracts.CustomerMessages.*;
import ma.enset.contracts.InventoryMessages.*;
import ma.enset.contracts.OrderMessages.*;
import ma.enset.order.command.OrderCommands.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component @Profile("dev")
public class DevData implements CommandLineRunner {
    private final CommandGateway commands;
    private final QueryGateway queries;
    private final EventStore events;
    public DevData(CommandGateway commands,QueryGateway queries,EventStore events) { this.commands=commands; this.queries=queries; this.events=events; }
    @Override public void run(String... args) throws Exception {
        boolean ready=false;
        for (int i=0;i<90 && !ready;i++) {
            try { ready=queries.query(new GetCustomer("customer-demo-1"),CustomerView.class).get(2,TimeUnit.SECONDS)!=null && queries.query(new GetProduct("product-demo-2"),ProductView.class).get(2,TimeUnit.SECONDS)!=null; }
            catch (Exception ignored) { }
            if (!ready) Thread.sleep(1000);
        }
        if (!ready) throw new IllegalStateException("Données Customer/Inventory indisponibles après attente");
        for (int n=1;n<=2;n++) {
            String id="order-demo-"+n;
            if (!events.readEvents(id).hasNext()) commands.sendAndWait(new CreateOrder(id,"customer-demo-"+n,LocalDate.now().plusDays(7),"ENSET Mohammedia"));
            // Les identifiants stables rendent l'ajout des lignes idempotent même après un démarrage interrompu.
            var state=events.readEvents(id).asStream().map(e -> e.getPayload()).toList();
            boolean activated=state.stream().anyMatch(e -> e instanceof OrderActivated);
            if (!activated) {
                commands.sendAndWait(new AddOrderItem(id,id+"-item-1","product-demo-2",2,new BigDecimal("0.10")));
                commands.sendAndWait(new AddOrderItem(id,id+"-item-2","product-demo-3",1,BigDecimal.ZERO));
                commands.sendAndWait(new ChangeOrderStatus(id,OrderStatus.ACTIVATED));
            }
        }
        System.out.println("DEV Order : 2 commandes activées, 2 lignes chacune, total attendu 570.00 par commande.");
    }
}
