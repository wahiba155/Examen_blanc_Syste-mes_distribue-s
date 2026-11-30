package ma.enset.customer.command;

import ma.enset.contracts.CustomerMessages.*;
import ma.enset.customer.command.CustomerCommands.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class CustomerAggregate {
    @AggregateIdentifier private String id;
    protected CustomerAggregate() { }

    @CommandHandler
    public CustomerAggregate(CreateCustomer c) {
        check(c.name(), c.address(), c.email(), c.phone());
        apply(new CustomerSaved(c.id(), c.name(), c.address(), c.email(), c.phone()));
    }
    @CommandHandler
    public void handle(UpdateCustomer c) {
        check(c.name(), c.address(), c.email(), c.phone());
        apply(new CustomerSaved(id, c.name(), c.address(), c.email(), c.phone()));
    }
    private static void check(String name, String address, String email, String phone) {
        if (name == null || name.isBlank() || address == null || address.isBlank() || email == null || !email.contains("@") || phone == null || phone.isBlank())
            throw new IllegalArgumentException("Coordonnées client invalides");
    }
    @EventSourcingHandler
    public void on(CustomerSaved e) { id = e.id(); }
}
