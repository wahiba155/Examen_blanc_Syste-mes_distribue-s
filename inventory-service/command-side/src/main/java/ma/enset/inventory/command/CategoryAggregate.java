package ma.enset.inventory.command;

import ma.enset.contracts.InventoryMessages.*;
import ma.enset.inventory.command.InventoryCommands.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class CategoryAggregate {
    @AggregateIdentifier private String id;
    protected CategoryAggregate() { }
    @CommandHandler public CategoryAggregate(CreateCategory c) {
        if (c.name()==null || c.name().isBlank() || c.description()==null || c.description().isBlank()) throw new IllegalArgumentException("Catégorie invalide");
        apply(new CategoryCreated(c.id(),c.name(),c.description()));
    }
    @EventSourcingHandler public void on(CategoryCreated e) { id=e.id(); }
}
