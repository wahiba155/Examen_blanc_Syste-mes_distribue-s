package ma.enset.contracts;
import java.util.List;

public final class CustomerMessages {
    private CustomerMessages() { }
    public record CustomerSaved(String id, String name, String address, String email, String phone) { }
    public record CustomerView(String id, String name, String address, String email, String phone) { }
    public record CustomerList(List<CustomerView> customers) { }
    public record GetCustomer(String id) { }
    public record GetCustomers() { }
}
