
/** Console demo: seeds data, runs CRUD and every kind of query. Run with: ./run.sh demo */
public class Main {
    public static void main(String[] args) {
        try (RentalService s = new RentalService("carrental.odb")) {
            if (s.agg_countCars() == 0) seed(s);

            System.out.println("== Cars (Query: plate + brand + model) ==");
            for (Object[] r : s.q1_plateBrandModel()) System.out.println(r[0] + " - " + r[1] + " " + r[2]);

            System.out.println("\n== Cars cheaper than 60/day (TypedQuery) ==");
            s.q2_carsCheaperThan(60).forEach(System.out::println);

            System.out.println("\n== Category = SUV (NamedQuery with parameter) ==");
            s.q3_carsByCategory("SUV").forEach(System.out::println);

            System.out.println("\n== Available cars (NamedQuery) ==");
            s.q4_availableCars().forEach(System.out::println);

            System.out.println("\n== Search 'ni' (parameterized LIKE) ==");
            s.q5_searchCars("ni").forEach(System.out::println);

            System.out.println("\n== Active rentals (NamedQuery) ==");
            for (Rental r : s.q7_activeRentals())
                System.out.println(r.getCustomer().getName() + " rents " + r.getCar().getBrand() + " "
                        + r.getCar().getModel() + " until " + r.getEndDate() + " (total " + r.getTotalPrice() + ")");

            System.out.println("\n== Aggregates ==");
            System.out.println("COUNT cars       = " + s.agg_countCars());
            System.out.println("SUM revenue      = " + s.agg_totalRevenue());
            System.out.printf("AVG daily price  = %.2f%n", s.agg_avgDailyPrice());
            double[] mm = s.agg_minMaxPrice();
            System.out.println("MIN/MAX price    = " + mm[0] + " / " + mm[1]);
            for (Object[] r : s.agg_carsPerCategory()) System.out.println("Category " + r[0] + ": " + r[1]);
            for (Object[] r : s.agg_rentalsPerCustomer())
                System.out.println("Customer " + r[0] + ": " + r[1] + " rental(s), " + r[2]);
        }
    }

    static void seed(RentalService s) {
        long c1 = s.addCar("ABC 1234", "Toyota", "Corolla", 2022, "Economy", 45);
        s.addCar("DEF 5678", "Hyundai", "Elantra", 2023, "Economy", 50);
        s.addCar("GHI 9012", "Nissan", "Qashqai", 2022, "SUV", 75);
        long c4 = s.addCar("JKL 3456", "Kia", "Sportage", 2024, "SUV", 85);
        s.addCar("MNO 7890", "Mercedes", "E-Class", 2023, "Luxury", 180);
        s.addCar("PQR 1122", "Toyota", "Hiace", 2021, "Van", 95);
        long u1 = s.addCustomer("Ahmed Hassan", "01012345678", "ahmed@example.com", "LIC-100234");
        long u2 = s.addCustomer("Sara Ali", "01123456789", "sara@example.com", "LIC-200567");
        s.addCustomer("Omar Khaled", "01234567890", "omar@example.com", "LIC-300890");
        s.rent(c1, u1, 3);
        s.rent(c4, u2, 7);
    }
}
