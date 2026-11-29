import java.time.LocalDate;
import javax.persistence.*;

@Entity
@NamedQuery(name = "Rental.active", query = "SELECT r FROM Rental r WHERE r.status = 'ACTIVE'")
public class Rental {
    @Id @GeneratedValue
    private long id;

    @ManyToOne
    private Car car;
    @ManyToOne
    private Customer customer;

    private LocalDate startDate;
    private LocalDate endDate;      // planned end of the rental
    private LocalDate returnDate;   // null while the car is still out
    private double totalPrice;
    private String status;          // ACTIVE or RETURNED

    public Rental() {}
    public Rental(Car car, Customer customer, LocalDate startDate, int days) {
        this.car = car; this.customer = customer;
        this.startDate = startDate; this.endDate = startDate.plusDays(days);
        this.totalPrice = days * car.getDailyPrice();
        this.status = "ACTIVE";
    }

    public long getId() { return id; }
    public Car getCar() { return car; }
    public Customer getCustomer() { return customer; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate d) { this.returnDate = d; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double p) { this.totalPrice = p; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
}
