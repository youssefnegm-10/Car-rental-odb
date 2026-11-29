
/** Self-check of CRUD + rollback on a throw-away database. Run: ./run.sh test */
public class CrudTest {
    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) System.exit(1);
    }

    public static void main(String[] a) {
        new java.io.File("test.odb").delete();
        try (RentalService s = new RentalService("test.odb")) {
            long c = s.addCar("TST 0001", "Test", "Model", 2020, "Economy", 40);
            long u = s.addCustomer("Test Customer", "010", "t@example.com", "LIC-1");
            check(s.findCar(c).getBrand().equals("Test"), "create + read car");

            s.updateCar(c, "TST 0001", "Renamed", "Model", 2021, "Economy", 50);
            check(s.findCar(c).getBrand().equals("Renamed"), "update car");

            long rental = s.rent(c, u, 3);
            check(!s.findCar(c).isAvailable() && s.findRental(rental).getTotalPrice() == 150.0,
                    "rent makes car unavailable and total = days x daily price");

            boolean rolledBack = false;
            try { s.rent(c, u, 3); } catch (IllegalStateException e) { rolledBack = true; }
            check(rolledBack && s.q7_activeRentals().size() == 1, "failed rent is rolled back (no extra rental)");

            boolean blocked = false;
            try { s.deleteCar(c); } catch (IllegalStateException e) { blocked = true; }
            check(blocked && s.findCar(c) != null, "cannot delete a rented car (rollback)");

            s.returnCar(rental);
            check(s.findCar(c).isAvailable() && "RETURNED".equals(s.findRental(rental).getStatus()),
                    "return frees the car and closes the rental");

            s.deleteCar(c);
            check(s.findCar(c) == null, "delete car");
            s.deleteCustomer(u);
            check(s.findCustomer(u) == null, "delete customer");
        }
        new java.io.File("test.odb").delete();
        System.out.println("All checks passed.");
    }
}
