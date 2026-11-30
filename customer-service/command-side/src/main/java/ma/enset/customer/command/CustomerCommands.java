package ma.enset.customer.command;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public final class CustomerCommands {
    private CustomerCommands() { }
    public record CreateCustomer(@TargetAggregateIdentifier String id,String name,String address,String email,String phone) { }
    public record UpdateCustomer(@TargetAggregateIdentifier String id,String name,String address,String email,String phone) { }
}
