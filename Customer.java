import java.util.ArrayList;
import java.util.List;
import javax.persistence.*;

@Entity
public class Customer {
    @Id @GeneratedValue
    private long id;
    private String name;
    private String phone;
    private String email;
    private String licenseNumber;

    @OneToMany(mappedBy = "customer")
    private List<Rental> rentals = new ArrayList<>();

    public Customer() {}
    public Customer(String name, String phone, String email, String licenseNumber) {
        this.name = name; this.phone = phone; this.email = email; this.licenseNumber = licenseNumber;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String l) { this.licenseNumber = l; }
    public List<Rental> getRentals() { return rentals; }

    @Override public String toString() { return name + " (" + phone + ")"; }
}
