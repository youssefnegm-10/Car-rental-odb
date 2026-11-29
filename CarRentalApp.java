import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Swing GUI (bonus): tabs for Cars, Customers, Rentals, Queries. */
public class CarRentalApp extends JFrame {
    private final RentalService svc;
    private final DefaultTableModel carModel = new DefaultTableModel(
            new String[]{"ID", "Plate", "Brand", "Model", "Year", "Category", "Daily price", "Available"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; } };
    private final DefaultTableModel customerModel = new DefaultTableModel(
            new String[]{"ID", "Name", "Phone", "Email", "License"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; } };
    private final DefaultTableModel rentalModel = new DefaultTableModel(
            new String[]{"ID", "Car", "Customer", "Start", "End", "Returned", "Total", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; } };
    private final JTable carTable = new JTable(carModel);
    private final JTable customerTable = new JTable(customerModel);
    private final JTable rentalTable = new JTable(rentalModel);
    private final JTextArea output = new JTextArea();

    public CarRentalApp(RentalService svc) {
        super("Car Rental System (ObjectDB)");
        this.svc = svc;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 560);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Cars", carsPanel());
        tabs.add("Customers", customersPanel());
        tabs.add("Rentals", rentalsPanel());
        tabs.add("Queries", queriesPanel());
        add(tabs);
        refreshAll();
    }

    // ---------- panels ----------
    private JPanel carsPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(carTable), BorderLayout.CENTER);
        JPanel bar = new JPanel();
        bar.add(button("Add", e -> addCar()));
        bar.add(button("Edit", e -> editCar()));
        bar.add(button("Delete", e -> deleteCar()));
        p.add(bar, BorderLayout.SOUTH);
        return p;
    }

    private JPanel customersPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(customerTable), BorderLayout.CENTER);
        JPanel bar = new JPanel();
        bar.add(button("Add", e -> addCustomer()));
        bar.add(button("Edit", e -> editCustomer()));
        bar.add(button("Delete", e -> deleteCustomer()));
        p.add(bar, BorderLayout.SOUTH);
        return p;
    }

    private JPanel rentalsPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(rentalTable), BorderLayout.CENTER);
        JPanel bar = new JPanel();
        bar.add(button("Rent (selected car + customer)", e -> rent()));
        bar.add(button("Return selected rental", e -> returnCar()));
        p.add(bar, BorderLayout.SOUTH);
        return p;
    }

    private JPanel queriesPanel() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel bar = new JPanel(new GridLayout(2, 4, 4, 4));
        bar.add(button("Plate + brand + model", e -> run(() -> {
            StringBuilder sb = new StringBuilder();
            for (Object[] r : svc.q1_plateBrandModel())
                sb.append(r[0]).append(" - ").append(r[1]).append(' ').append(r[2]).append('\n');
            return sb.toString(); })));
        bar.add(button("Cheaper than...", e -> {
            String v = JOptionPane.showInputDialog(this, "Max daily price:", "60");
            if (v != null) run(() -> join(svc.q2_carsCheaperThan(Double.parseDouble(v.trim())))); }));
        bar.add(button("By category...", e -> {
            String g = JOptionPane.showInputDialog(this, "Category:", "SUV");
            if (g != null) run(() -> join(svc.q3_carsByCategory(g.trim()))); }));
        bar.add(button("Available cars", e -> run(() -> join(svc.q4_availableCars()))));
        bar.add(button("Search brand/model...", e -> {
            String t = JOptionPane.showInputDialog(this, "Brand or model contains:");
            if (t != null) run(() -> join(svc.q5_searchCars(t.trim()))); }));
        bar.add(button("Active rentals", e -> run(() -> {
            StringBuilder sb = new StringBuilder();
            for (Rental r : svc.q7_activeRentals())
                sb.append(r.getCustomer().getName()).append(" -> ").append(r.getCar().getBrand()).append(' ')
                  .append(r.getCar().getModel()).append(" (until ").append(r.getEndDate()).append(")\n");
            return sb.length() == 0 ? "(no active rentals)" : sb.toString(); })));
        bar.add(button("Statistics (aggregates)", e -> run(() -> {
            double[] mm = svc.agg_minMaxPrice();
            StringBuilder sb = new StringBuilder();
            sb.append("COUNT cars: ").append(svc.agg_countCars()).append('\n');
            sb.append("SUM revenue: ").append(svc.agg_totalRevenue()).append('\n');
            sb.append(String.format("AVG daily price: %.2f%n", svc.agg_avgDailyPrice()));
            sb.append("MIN/MAX price: ").append(mm[0]).append(" / ").append(mm[1]).append('\n');
            for (Object[] r : svc.agg_carsPerCategory()) sb.append("Category ").append(r[0]).append(": ").append(r[1]).append('\n');
            for (Object[] r : svc.agg_rentalsPerCustomer())
                sb.append("Customer ").append(r[0]).append(": ").append(r[1]).append(" rental(s), ").append(r[2]).append('\n');
            return sb.toString(); })));
        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(output), BorderLayout.CENTER);
        return p;
    }

    // ---------- actions ----------
    private void addCar() {
        JTextField plate = new JTextField(), brand = new JTextField(), model = new JTextField(),
                year = new JTextField("2023"), category = new JTextField("Economy"), price = new JTextField("50");
        if (form("New car", "Plate", plate, "Brand", brand, "Model", model, "Year", year,
                "Category", category, "Daily price", price))
            act(() -> svc.addCar(plate.getText().trim(), brand.getText().trim(), model.getText().trim(),
                    Integer.parseInt(year.getText().trim()), category.getText().trim(),
                    Double.parseDouble(price.getText().trim())));
    }

    private void editCar() {
        int r = carTable.getSelectedRow();
        if (r < 0) { msg("Select a car."); return; }
        long id = (Long) carModel.getValueAt(r, 0);
        JTextField plate = new JTextField((String) carModel.getValueAt(r, 1));
        JTextField brand = new JTextField((String) carModel.getValueAt(r, 2));
        JTextField model = new JTextField((String) carModel.getValueAt(r, 3));
        JTextField year = new JTextField(String.valueOf(carModel.getValueAt(r, 4)));
        JTextField category = new JTextField((String) carModel.getValueAt(r, 5));
        JTextField price = new JTextField(String.valueOf(carModel.getValueAt(r, 6)));
        if (form("Edit car", "Plate", plate, "Brand", brand, "Model", model, "Year", year,
                "Category", category, "Daily price", price))
            act(() -> svc.updateCar(id, plate.getText().trim(), brand.getText().trim(), model.getText().trim(),
                    Integer.parseInt(year.getText().trim()), category.getText().trim(),
                    Double.parseDouble(price.getText().trim())));
    }

    private void deleteCar() {
        int r = carTable.getSelectedRow();
        if (r < 0) { msg("Select a car."); return; }
        long id = (Long) carModel.getValueAt(r, 0);
        if (confirm("Delete this car?")) act(() -> svc.deleteCar(id));
    }

    private void addCustomer() {
        JTextField name = new JTextField(), phone = new JTextField(), email = new JTextField(), lic = new JTextField();
        if (form("New customer", "Name", name, "Phone", phone, "Email", email, "License no.", lic))
            act(() -> svc.addCustomer(name.getText().trim(), phone.getText().trim(), email.getText().trim(),
                    lic.getText().trim()));
    }

    private void editCustomer() {
        int r = customerTable.getSelectedRow();
        if (r < 0) { msg("Select a customer."); return; }
        long id = (Long) customerModel.getValueAt(r, 0);
        JTextField name = new JTextField((String) customerModel.getValueAt(r, 1));
        JTextField phone = new JTextField((String) customerModel.getValueAt(r, 2));
        JTextField email = new JTextField((String) customerModel.getValueAt(r, 3));
        JTextField lic = new JTextField((String) customerModel.getValueAt(r, 4));
        if (form("Edit customer", "Name", name, "Phone", phone, "Email", email, "License no.", lic))
            act(() -> svc.updateCustomer(id, name.getText().trim(), phone.getText().trim(),
                    email.getText().trim(), lic.getText().trim()));
    }

    private void deleteCustomer() {
        int r = customerTable.getSelectedRow();
        if (r < 0) { msg("Select a customer."); return; }
        long id = (Long) customerModel.getValueAt(r, 0);
        if (confirm("Delete this customer?")) act(() -> svc.deleteCustomer(id));
    }

    private void rent() {
        int c = carTable.getSelectedRow(), u = customerTable.getSelectedRow();
        if (c < 0 || u < 0) { msg("Select a car in the Cars tab and a customer in the Customers tab first."); return; }
        long carId = (Long) carModel.getValueAt(c, 0), customerId = (Long) customerModel.getValueAt(u, 0);
        String d = JOptionPane.showInputDialog(this, "Number of days:", "3");
        if (d == null) return;
        act(() -> svc.rent(carId, customerId, Integer.parseInt(d.trim())));
    }

    private void returnCar() {
        int r = rentalTable.getSelectedRow();
        if (r < 0) { msg("Select a rental."); return; }
        long id = (Long) rentalModel.getValueAt(r, 0);
        act(() -> svc.returnCar(id));
    }

    // ---------- helpers ----------
    private void act(Runnable r) {
        try { r.run(); refreshAll(); }
        catch (RuntimeException ex) { msg("Error: " + ex.getMessage()); }
    }

    private void run(java.util.function.Supplier<String> q) {
        try { output.setText(q.get()); } catch (RuntimeException ex) { msg("Error: " + ex.getMessage()); }
    }

    private static String join(List<?> l) {
        StringBuilder sb = new StringBuilder();
        for (Object o : l) sb.append(o).append('\n');
        return sb.length() == 0 ? "(no results)" : sb.toString();
    }

    private void refreshAll() {
        carModel.setRowCount(0);
        for (Car c : svc.allCars())
            carModel.addRow(new Object[]{c.getId(), c.getPlate(), c.getBrand(), c.getModel(), c.getYear(),
                    c.getCategory(), c.getDailyPrice(), c.isAvailable() ? "Yes" : "Rented"});
        customerModel.setRowCount(0);
        for (Customer u : svc.allCustomers())
            customerModel.addRow(new Object[]{u.getId(), u.getName(), u.getPhone(), u.getEmail(), u.getLicenseNumber()});
        rentalModel.setRowCount(0);
        for (Rental r : svc.allRentals())
            rentalModel.addRow(new Object[]{r.getId(), r.getCar().getBrand() + " " + r.getCar().getModel(),
                    r.getCustomer().getName(), r.getStartDate(), r.getEndDate(),
                    r.getReturnDate() == null ? "-" : r.getReturnDate(), r.getTotalPrice(), r.getStatus()});
    }

    private JButton button(String text, java.awt.event.ActionListener a) {
        JButton b = new JButton(text); b.addActionListener(a); return b;
    }

    private boolean form(String title, Object... fields) {
        JPanel p = new JPanel(new GridLayout(0, 2, 4, 4));
        for (int i = 0; i < fields.length; i += 2) {
            p.add(new JLabel((String) fields[i]));
            p.add((Component) fields[i + 1]);
        }
        return JOptionPane.showConfirmDialog(this, p, title, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    private boolean confirm(String m) {
        return JOptionPane.showConfirmDialog(this, m, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void msg(String m) { JOptionPane.showMessageDialog(this, m); }

    public static void main(String[] args) {
        RentalService svc = new RentalService("carrental.odb");
        Runtime.getRuntime().addShutdownHook(new Thread(svc::close));
        SwingUtilities.invokeLater(() -> new CarRentalApp(svc).setVisible(true));
    }
}
