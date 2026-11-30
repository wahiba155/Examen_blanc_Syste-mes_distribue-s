package ma.enset.customer.command;

import ma.enset.customer.command.CustomerCommands.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component @Profile("dev")
public class DevData implements CommandLineRunner {
    private final CommandGateway commands;
    private final EventStore events;
    public DevData(CommandGateway commands, EventStore events) { this.commands=commands; this.events=events; }
    @Override public void run(String... args) {
        String[][] rows={{"customer-demo-1","Wahiba Moussaoui","Mohammedia","wahiba@example.test","0600000001"},{"customer-demo-2","Sara Alami","Casablanca","sara@example.test","0600000002"},{"customer-demo-3","Amine Idrissi","Rabat","amine@example.test","0600000003"}};
        for (String[] r:rows) if (!events.readEvents(r[0]).hasNext()) commands.sendAndWait(new CreateCustomer(r[0],r[1],r[2],r[3],r[4]));
        System.out.println("DEV Customer : 3 clients préparés par commandes Axon, identifiants stables.");
    }
}
