import java.sql.*;
import java.util.Scanner;

public class CollegeEventSystem {

    static final String URL =
        "jdbc:mysql://localhost:3306/college_event_db";
    static final String USER = "root";
    static final String PASSWORD = "root";

    static Connection con;
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            con = DriverManager.getConnection(
                URL, USER, PASSWORD
            );

            System.out.println("Database connected successfully!");

            int choice;

            do {
                System.out.println("\n===== COLLEGE EVENT REGISTRATION SYSTEM =====");
                System.out.println("1. Add Event");
                System.out.println("2. View Events");
                System.out.println("3. Register Student");
                System.out.println("4. View Registrations");
                System.out.println("5. Search Registration");
                System.out.println("6. Update Registration");
                System.out.println("7. Delete Registration");
                System.out.println("8. Exit");
                System.out.print("Enter choice: ");

                choice = readInt();

                switch (choice) {
                    case 1: addEvent(); break;
                    case 2: viewEvents(); break;
                    case 3: registerStudent(); break;
                    case 4: viewRegistrations(); break;
                    case 5: searchRegistration(); break;
                    case 6: updateRegistration(); break;
                    case 7: deleteRegistration(); break;
                    case 8: System.out.println("Thank you!"); break;
                    default: System.out.println("Invalid choice!");
                }

            } while (choice != 8);

        } catch (ClassNotFoundException e) {
            System.out.println("JDBC driver not found!");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        } finally {
            try {
                if (con != null) con.close();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
            sc.close();
        }
    }

    static int readInt() {
        while (!sc.hasNextInt()) {
            System.out.print("Enter a valid number: ");
            sc.next();
        }
        int n = sc.nextInt();
        sc.nextLine();
        return n;
    }

    // CREATE EVENT
    static void addEvent() {
        try {
            System.out.print("Event name: ");
            String name = sc.nextLine();

            System.out.print("Date (YYYY-MM-DD): ");
            String date = sc.nextLine();

            System.out.print("Venue: ");
            String venue = sc.nextLine();

            System.out.print("Maximum seats: ");
            int seats = readInt();

            if (seats <= 0) {
                System.out.println("Seats must be positive.");
                return;
            }

            String sql = "INSERT INTO events " +
                "(event_name,event_date,venue,max_seats) VALUES(?,?,?,?)";

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setDate(2, Date.valueOf(date));
                ps.setString(3, venue);
                ps.setInt(4, seats);
                ps.executeUpdate();
                System.out.println("Event added successfully!");
            }
        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // READ EVENTS
    static void viewEvents() {
        String sql = "SELECT e.event_id, e.event_name, e.event_date, " +
            "e.venue, e.max_seats, " +
            "(e.max_seats-COUNT(r.registration_id)) AS available " +
            "FROM events e LEFT JOIN registrations r " +
            "ON e.event_id=r.event_id " +
            "GROUP BY e.event_id,e.event_name,e.event_date," +
            "e.venue,e.max_seats ORDER BY e.event_id";

        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            System.out.println("\n--- EVENTS ---");
            while (rs.next()) {
                System.out.println(
                    rs.getInt("event_id") + ". " +
                    rs.getString("event_name") +
                    " | Date: " + rs.getDate("event_date") +
                    " | Venue: " + rs.getString("venue") +
                    " | Available seats: " + rs.getInt("available") +
                    "/" + rs.getInt("max_seats")
                );
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // REGISTER STUDENT
    static void registerStudent() {
        viewEvents();

        try {
            System.out.print("Student name: ");
            String name = sc.nextLine();

            System.out.print("Department: ");
            String dept = sc.nextLine();

            System.out.print("Email: ");
            String email = sc.nextLine();

            System.out.print("Event ID: ");
            int eventId = readInt();

            con.setAutoCommit(false);

            try {
                int capacity;

                String check = "SELECT max_seats FROM events " +
                    "WHERE event_id=? FOR UPDATE";

                try (PreparedStatement ps = con.prepareStatement(check)) {
                    ps.setInt(1, eventId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Event not found.");
                        }
                        capacity = rs.getInt("max_seats");
                    }
                }

                int count;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT COUNT(*) FROM registrations WHERE event_id=?")) {
                    ps.setInt(1, eventId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        count = rs.getInt(1);
                    }
                }

                if (count >= capacity) {
                    throw new SQLException("Event is full.");
                }

                String sql = "INSERT INTO registrations " +
                    "(student_name,department,email,event_id) VALUES(?,?,?,?)";

                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, name);
                    ps.setString(2, dept);
                    ps.setString(3, email);
                    ps.setInt(4, eventId);
                    ps.executeUpdate();
                }

                con.commit();
                System.out.println("Student registered successfully!");

            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    // READ REGISTRATIONS
    static void viewRegistrations() {
        String sql = "SELECT r.registration_id,r.student_name," +
            "r.department,r.email,e.event_name " +
            "FROM registrations r JOIN events e " +
            "ON r.event_id=e.event_id ORDER BY r.registration_id";

        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            System.out.println("\n--- REGISTRATIONS ---");
            while (rs.next()) {
                System.out.println(
                    "ID: " + rs.getInt("registration_id") +
                    " | Student: " + rs.getString("student_name") +
                    " | Department: " + rs.getString("department") +
                    " | Email: " + rs.getString("email") +
                    " | Event: " + rs.getString("event_name")
                );
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // SEARCH REGISTRATION
    static void searchRegistration() {
        System.out.print("Registration ID: ");
        int id = readInt();

        String sql = "SELECT r.*,e.event_name FROM registrations r " +
            "JOIN events e ON r.event_id=e.event_id " +
            "WHERE r.registration_id=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println(
                        "Student: " + rs.getString("student_name") +
                        " | Department: " + rs.getString("department") +
                        " | Email: " + rs.getString("email") +
                        " | Event: " + rs.getString("event_name")
                    );
                } else {
                    System.out.println("Registration not found.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UPDATE REGISTRATION
    static void updateRegistration() {
        System.out.print("Registration ID: ");
        int id = readInt();

        System.out.print("New student name: ");
        String name = sc.nextLine();

        System.out.print("New department: ");
        String dept = sc.nextLine();

        System.out.print("New email: ");
        String email = sc.nextLine();

        String sql = "UPDATE registrations SET student_name=?," +
            "department=?,email=? WHERE registration_id=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, dept);
            ps.setString(3, email);
            ps.setInt(4, id);

            if (ps.executeUpdate() > 0) {
                System.out.println("Registration updated!");
            } else {
                System.out.println("Registration not found.");
            }
        } catch (SQLException e) {
            System.out.println("Update failed: " + e.getMessage());
        }
    }

    // DELETE REGISTRATION
    static void deleteRegistration() {
        System.out.print("Registration ID: ");
        int id = readInt();

        String sql = "DELETE FROM registrations WHERE registration_id=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                System.out.println("Registration deleted!");
            } else {
                System.out.println("Registration not found.");
            }
        } catch (SQLException e) {
            System.out.println("Delete failed: " + e.getMessage());
        }
    }
}
