import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.persistence.*;

/** All database access: CRUD with EntityManager (begin/commit/rollback) and JPQL queries. */
public class RentalService implements AutoCloseable {
    private final EntityManagerFactory emf;

    public RentalService(String odbFile) {
        emf = Persistence.createEntityManagerFactory(odbFile);
        registerTypes();
    }

    /**
     * ObjectDB only knows an entity type after the first persist, so on a brand new
     * .odb file JPQL like "SELECT ... FROM Car" fails with "Type not found". Touching
     * each entity class once (and rolling back) registers the types without adding data.
     */
    private void registerTypes() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            Car c = new Car("tmp", "tmp", "tmp", 0, "tmp", 0);
            Customer u = new Customer("tmp", "tmp", "tmp", "tmp");
            em.persist(c); em.persist(u);
            em.persist(new Rental(c, u, LocalDate.now(), 1));
            em.getTransaction().rollback();
        } finally {
            em.close();
        }
    }

    // ---------- transaction helpers ----------
    private void inTx(Consumer<EntityManager> work) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            work.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    private <T> T read(Function<EntityManager, T> work) {
        EntityManager em = emf.createEntityManager();
        try { return work.apply(em); } finally { em.close(); }
    }

    // ---------- CREATE ----------
    public long addCar(String plate, String brand, String model, int year, String category, double dailyPrice) {
        Car c = new Car(plate, brand, model, year, category, dailyPrice);
        inTx(em -> em.persist(c));
        return c.getId();
    }

    public long addCustomer(String name, String phone, String email, String licenseNumber) {
        Customer u = new Customer(name, phone, email, licenseNumber);
        inTx(em -> em.persist(u));
        return u.getId();
    }

    /** Rent a car: creates a Rental, computes the total price and marks the car unavailable, in one transaction. */
    public long rent(long carId, long customerId, int days) {
        if (days <= 0) throw new IllegalArgumentException("Days must be at least 1");
        Rental[] holder = new Rental[1];
        inTx(em -> {
            Car c = em.find(Car.class, carId);
            Customer u = em.find(Customer.class, customerId);
            if (c == null || u == null) throw new IllegalArgumentException("Car or customer not found");
            if (!c.isAvailable()) throw new IllegalStateException("Car not available: " + c.getPlate());
            c.setAvailable(false);
            Rental r = new Rental(c, u, LocalDate.now(), days);
            c.getRentals().add(r);
            u.getRentals().add(r);
            em.persist(r);
            holder[0] = r;
        });
        return holder[0].getId();
    }

    // ---------- READ ----------
    public Car findCar(long id) { return read(em -> em.find(Car.class, id)); }
    public Customer findCustomer(long id) { return read(em -> em.find(Customer.class, id)); }
    public Rental findRental(long id) { return read(em -> em.find(Rental.class, id)); }

    public List<Car> allCars() {
        return read(em -> em.createQuery("SELECT c FROM Car c ORDER BY c.brand, c.model", Car.class).getResultList());
    }
    public List<Customer> allCustomers() {
        return read(em -> em.createQuery("SELECT u FROM Customer u ORDER BY u.name", Customer.class).getResultList());
    }
    public List<Rental> allRentals() {
        return read(em -> em.createQuery("SELECT r FROM Rental r ORDER BY r.startDate DESC", Rental.class).getResultList());
    }

    // ---------- UPDATE ----------
    public void updateCar(long id, String plate, String brand, String model, int year, String category, double dailyPrice) {
        inTx(em -> {
            Car c = em.find(Car.class, id);
            if (c == null) throw new IllegalArgumentException("Car not found: " + id);
            c.setPlate(plate); c.setBrand(brand); c.setModel(model); c.setYear(year);
            c.setCategory(category); c.setDailyPrice(dailyPrice);
        });
    }

    public void updateCustomer(long id, String name, String phone, String email, String licenseNumber) {
        inTx(em -> {
            Customer u = em.find(Customer.class, id);
            if (u == null) throw new IllegalArgumentException("Customer not found: " + id);
            u.setName(name); u.setPhone(phone); u.setEmail(email); u.setLicenseNumber(licenseNumber);
        });
    }

    /** Return a car: closes the rental (status RETURNED), recalculates the price for the real days, frees the car. */
    public void returnCar(long rentalId) {
        inTx(em -> {
            Rental r = em.find(Rental.class, rentalId);
            if (r == null) throw new IllegalArgumentException("Rental not found: " + rentalId);
            if (!"ACTIVE".equals(r.getStatus())) throw new IllegalStateException("Already returned");
            LocalDate today = LocalDate.now();
            r.setReturnDate(today);
            r.setStatus("RETURNED");
            long days = Math.max(1, ChronoUnit.DAYS.between(r.getStartDate(), today));
            if (today.isAfter(r.getEndDate()))   // late return: charge the real number of days
                r.setTotalPrice(days * r.getCar().getDailyPrice());
            r.getCar().setAvailable(true);
        });
    }

    // ---------- DELETE ----------
    public void deleteCar(long id) {
        inTx(em -> {
            Car c = em.find(Car.class, id);
            if (c == null) throw new IllegalArgumentException("Car not found: " + id);
            long active = em.createQuery(
                "SELECT COUNT(r) FROM Rental r WHERE r.car = :c AND r.status = 'ACTIVE'", Long.class)
                .setParameter("c", c).getSingleResult();
            if (active > 0) throw new IllegalStateException("Car is currently rented");
            for (Rental r : c.getRentals()) em.remove(r);
            em.remove(c);
        });
    }

    public void deleteCustomer(long id) {
        inTx(em -> {
            Customer u = em.find(Customer.class, id);
            if (u == null) throw new IllegalArgumentException("Customer not found: " + id);
            for (Rental r : u.getRentals())
                if ("ACTIVE".equals(r.getStatus())) throw new IllegalStateException("Customer has an active rental");
            for (Rental r : u.getRentals()) em.remove(r);
            em.remove(u);
        });
    }

    // ---------- JPQL QUERIES ----------

    /** 1. Plain (untyped) Query: plate, brand and model of every car. */
    @SuppressWarnings("unchecked")
    public List<Object[]> q1_plateBrandModel() {
        return read(em -> {
            Query q = em.createQuery("SELECT c.plate, c.brand, c.model FROM Car c ORDER BY c.brand, c.model");
            return (List<Object[]>) q.getResultList();
        });
    }

    /** 2. TypedQuery: cars cheaper than a given daily price. */
    public List<Car> q2_carsCheaperThan(double maxPrice) {
        return read(em -> {
            TypedQuery<Car> q = em.createQuery(
                "SELECT c FROM Car c WHERE c.dailyPrice < :max ORDER BY c.dailyPrice", Car.class);
            q.setParameter("max", maxPrice);
            return q.getResultList();
        });
    }

    /** 3. Named query with a parameter (see @NamedQuery on Car). */
    public List<Car> q3_carsByCategory(String category) {
        return read(em -> em.createNamedQuery("Car.byCategory", Car.class)
                .setParameter("category", category).getResultList());
    }

    /** 4. Named query without parameters (see @NamedQuery on Car). */
    public List<Car> q4_availableCars() {
        return read(em -> em.createNamedQuery("Car.available", Car.class).getResultList());
    }

    /** 5. Parameterized query with LIKE (search by brand or model). */
    public List<Car> q5_searchCars(String text) {
        return read(em -> em.createQuery(
                "SELECT c FROM Car c WHERE LOWER(c.brand) LIKE :t OR LOWER(c.model) LIKE :t ORDER BY c.brand",
                Car.class)
                .setParameter("t", "%" + text.toLowerCase() + "%").getResultList());
    }

    /** 6. Join / path expression: active rentals of one customer. */
    public List<Rental> q6_activeRentalsOfCustomer(long customerId) {
        return read(em -> em.createQuery(
                "SELECT r FROM Rental r WHERE r.customer.id = :id AND r.status = 'ACTIVE'", Rental.class)
                .setParameter("id", customerId).getResultList());
    }

    /** 7. Named query: all rentals still active (see @NamedQuery on Rental). */
    public List<Rental> q7_activeRentals() {
        return read(em -> em.createNamedQuery("Rental.active", Rental.class).getResultList());
    }

    /** 8. Aggregate COUNT: number of cars. */
    public long agg_countCars() {
        return read(em -> em.createQuery("SELECT COUNT(c) FROM Car c", Long.class).getSingleResult());
    }

    /** 9. Aggregate SUM: total revenue of all rentals. */
    public double agg_totalRevenue() {
        return read(em -> {
            Double v = em.createQuery("SELECT SUM(r.totalPrice) FROM Rental r", Double.class).getSingleResult();
            return v == null ? 0.0 : v;
        });
    }

    /** 10. Aggregate AVG: average daily price of the fleet. */
    public double agg_avgDailyPrice() {
        return read(em -> {
            Double v = em.createQuery("SELECT AVG(c.dailyPrice) FROM Car c", Double.class).getSingleResult();
            return v == null ? 0.0 : v;
        });
    }

    /** 11. Aggregate MIN / MAX: cheapest and most expensive daily price. */
    public double[] agg_minMaxPrice() {
        return read(em -> {
            Object[] r = em.createQuery("SELECT MIN(c.dailyPrice), MAX(c.dailyPrice) FROM Car c", Object[].class)
                    .getSingleResult();
            return new double[]{((Number) r[0]).doubleValue(), ((Number) r[1]).doubleValue()};
        });
    }

    /** 12. GROUP BY + COUNT: cars per category. */
    public List<Object[]> agg_carsPerCategory() {
        return read(em -> em.createQuery(
                "SELECT c.category, COUNT(c) FROM Car c GROUP BY c.category ORDER BY c.category", Object[].class)
                .getResultList());
    }

    /** 13. GROUP BY + COUNT + SUM: rentals and money spent per customer (most active first). */
    public List<Object[]> agg_rentalsPerCustomer() {
        return read(em -> em.createQuery(
                "SELECT r.customer.name, COUNT(r), SUM(r.totalPrice) FROM Rental r "
                + "GROUP BY r.customer.name ORDER BY COUNT(r) DESC", Object[].class).getResultList());
    }

    @Override public void close() { emf.close(); }
}
