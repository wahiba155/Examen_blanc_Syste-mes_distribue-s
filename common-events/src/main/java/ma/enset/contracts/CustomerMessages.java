package ma.enset.contracts;

import jakarta.validation.constraints.*;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class CustomerMessages {
    private CustomerMessages() { }
    public record CreateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) { }
    public record UpdateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) { }
    public record CustomerSaved(String id, String name, String address, String email, String phone) { }
    public record CustomerView(String id, String name, String address, String email, String phone) { }
    public record GetCustomer(String id) { }
    public record GetCustomers() { }
    public record CustomerInput(@NotBlank String name, @NotBlank String address, @NotBlank @Email String email, @NotBlank String phone) { }
}
