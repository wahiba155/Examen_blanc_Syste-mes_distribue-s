package ma.enset.inventory.command;

import java.math.BigDecimal;
import ma.enset.contracts.InventoryMessages.*;
import ma.enset.inventory.command.InventoryCommands.*;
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
        create("category-demo-1",new CreateCategory("category-demo-1","Informatique","Matériel informatique"));
        create("category-demo-2",new CreateCategory("category-demo-2","Accessoires","Accessoires de bureau"));
        // Attente bornée de la projection, nécessaire au contrôle de la catégorie.
        for (String id:new String[]{"category-demo-1","category-demo-2"}) {
            boolean ready=false;
            for (int i=0;i<60 && !ready;i++) {
                try { ready=queries.query(new GetCategory(id),CategoryView.class).get(2,java.util.concurrent.TimeUnit.SECONDS)!=null; }
                catch (Exception ignored) { }
                if (!ready) Thread.sleep(1000);
            }
            if (!ready) throw new IllegalStateException("Projection catégorie indisponible après attente : "+id);
        }
        create("product-demo-1",new CreateProduct("product-demo-1","Ordinateur",new BigDecimal("6500.00"),30,ProductStatus.AVAILABLE,"category-demo-1"));
        create("product-demo-2",new CreateProduct("product-demo-2","Clavier",new BigDecimal("250.00"),100,ProductStatus.AVAILABLE,"category-demo-2"));
        create("product-demo-3",new CreateProduct("product-demo-3","Souris",new BigDecimal("120.00"),100,ProductStatus.AVAILABLE,"category-demo-2"));
        System.out.println("DEV Inventory : 2 catégories et 3 produits préparés par commandes Axon.");
    }
    private void create(String id,Object command) { if (!events.readEvents(id).hasNext()) commands.sendAndWait(command); }
}
