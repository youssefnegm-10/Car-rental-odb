import java.util.ArrayList;
import java.util.List;
import javax.persistence.*;

@Entity
@NamedQueries({
    @NamedQuery(name = "Car.available",
                query = "SELECT c FROM Car c WHERE c.available = true ORDER BY c.brand, c.model"),
    @NamedQuery(name = "Car.byCategory",
                query = "SELECT c FROM Car c WHERE c.category = :category ORDER BY c.dailyPrice")
})
public class Car {
    @Id @GeneratedValue
    private long id;
    private String plate;
    private String brand;
    private String model;
    private int year;
    private String category;      // Economy, SUV, Luxury, Van ...
    private double dailyPrice;
    private boolean available = true;

    @OneToMany(mappedBy = "car")
    private List<Rental> rentals = new ArrayList<>();

    public Car() {}
    public Car(String plate, String brand, String model, int year, String category, double dailyPrice) {
        this.plate = plate; this.brand = brand; this.model = model; this.year = year;
        this.category = category; this.dailyPrice = dailyPrice;
    }

    public long getId() { return id; }
    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getDailyPrice() { return dailyPrice; }
    public void setDailyPrice(double dailyPrice) { this.dailyPrice = dailyPrice; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public List<Rental> getRentals() { return rentals; }

    @Override public String toString() {
        return brand + " " + model + " " + year + " [" + plate + "] " + category + " " + dailyPrice + "/day";
    }
}
