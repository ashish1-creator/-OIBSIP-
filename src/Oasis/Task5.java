package Oasis;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// *************************************     DIGITAL LIBRARY SYSTEM      ***********************************************
public class Task5 {


    private static final String DB_URL = "jdbc:mysql://localhost:3307/digital_library?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "password";


    private static final double FINE_PER_DAY = 5.0;


    private final Scanner scanner = new Scanner(System.in);


    private UserSession currentSession = null;

    public static void main(String[] args) {
        Task5 app = new Task5();
        System.out.println("*************  Starting Digital Library Management   ****************");
        app.runMainMenu();
    }


    private void runMainMenu() {
        while (true) {
            System.out.println("\n--- DIGITAL LIBRARY ---");
            if (currentSession == null) {
                System.out.println("1) Signup");
                System.out.println("2) Login");
                System.out.println("0) Exit");
                System.out.print("Choose: ");
                String c = scanner.nextLine().trim();
                if (c.equals("1")) signup();
                else if (c.equals("2")) login();
                else if (c.equals("0")) { System.out.println("Bye."); break; }
            } else {
                if (currentSession.isAdmin()) adminMenu();
                else userMenu();
            }
        }
        close();
    }

    private void signup() {
        System.out.println("\n--- SIGNUP ---");
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();

        try (Connection conn = getConnection()) {
            String sql = "INSERT INTO users (username,password,email,role) VALUES (?,?,?,'USER')";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, password);
                ps.setString(3, email);
                ps.executeUpdate();
                System.out.println("Signup successful. You may login now.");
            }
        } catch (SQLException ex) {
            System.out.println("Signup failed: " + ex.getMessage());
        }
    }

    private void login() {
        System.out.println("\n--- LOGIN ---");
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();

        try (Connection conn = getConnection()) {
            String sql = "SELECT id,username,email,role FROM users WHERE username=? AND password=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, password);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int id = rs.getInt("id");
                        String role = rs.getString("role");
                        String email = rs.getString("email");
                        currentSession = new UserSession(id, username, email, role);
                        System.out.println("Login successful. Role: " + role);
                    } else {
                        System.out.println("Invalid credentials.");
                    }
                }
            }
        } catch (SQLException ex) {
            System.out.println("Login error: " + ex.getMessage());
        }
    }

    private void adminMenu() {
        System.out.println("\n--- ADMIN MENU (logged in as " + currentSession.username + ") ---");
        System.out.println("1) Add Book");
        System.out.println("2) Update Book");
        System.out.println("3) Delete Book");
        System.out.println("4) View All Books");
        System.out.println("5) View Reports");
        System.out.println("6) Manage Users (view)");
        System.out.println("7) Logout");
        System.out.print("Choose: ");
        String c = scanner.nextLine().trim();
        switch (c) {
            case "1": addBook(); break;
            case "2": updateBook(); break;
            case "3": deleteBook(); break;
            case "4": viewAllBooks(); break;
            case "5": generateReports(); break;
            case "6": viewUsers(); break;
            case "7": logout(); break;
            default: System.out.println("Invalid choice.");
        }
    }


    private void userMenu() {
        System.out.println("\n--- USER MENU (logged in as " + currentSession.username + ") ---");
        System.out.println("1) Browse Books");
        System.out.println("2) Search Book by Title");
        System.out.println("3) Issue Book");
        System.out.println("4) Return Book");
        System.out.println("5) Reserve (Advance Booking)");
        System.out.println("6) My Issues");
        System.out.println("7) Logout");
        System.out.print("Choose: ");
        String c = scanner.nextLine().trim();
        switch (c) {
            case "1": viewAllBooks(); break;
            case "2": searchBook(); break;
            case "3": issueBook(); break;
            case "4": returnBook(); break;
            case "5": reserveBook(); break;
            case "6": viewMyIssues(); break;
            case "7": logout(); break;
            default: System.out.println("Invalid choice.");
        }
    }

    private void logout() {
        currentSession = null;
        System.out.println("Logged out.");
    }

    private void addBook() {
        System.out.println("\n--- ADD BOOK ---");
        System.out.print("Title: "); String title = scanner.nextLine().trim();
        System.out.print("Author: "); String author = scanner.nextLine().trim();
        System.out.print("ISBN: "); String isbn = scanner.nextLine().trim();
        System.out.print("Total copies: "); int total = Integer.parseInt(scanner.nextLine().trim());

        try (Connection conn = getConnection()) {
            String sql = "INSERT INTO books (title,author,total_copies,available_copies,isbn) VALUES (?,?,?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, title);
                ps.setString(2, author);
                ps.setInt(3, total);
                ps.setInt(4, total);
                ps.setString(5, isbn);
                ps.executeUpdate();
                System.out.println("Book added.");
            }
        } catch (SQLException ex) {
            System.out.println("Add book error: " + ex.getMessage());
        }
    }

    private void updateBook() {
        System.out.println("\n--- UPDATE BOOK ---");
        viewAllBooks();
        System.out.print("Enter book id to update: ");
        int id = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("New title (leave blank to keep): ");
        String title = scanner.nextLine();
        System.out.print("New author (leave blank to keep): ");
        String author = scanner.nextLine();
        System.out.print("New total copies (leave blank to keep): ");
        String totalStr = scanner.nextLine();

        try (Connection conn = getConnection()) {
            String fetch = "SELECT total_copies, available_copies FROM books WHERE id=?";
            int currentTotal = 0, currentAvail = 0;
            try (PreparedStatement fps = conn.prepareStatement(fetch)) {
                fps.setInt(1, id);
                try (ResultSet rs = fps.executeQuery()) {
                    if (rs.next()) {
                        currentTotal = rs.getInt("total_copies");
                        currentAvail = rs.getInt("available_copies");
                    } else {
                        System.out.println("Book not found."); return;
                    }
                }
            }

            StringBuilder sb = new StringBuilder("UPDATE books SET ");
            List<Object> params = new ArrayList<>();
            if (!title.isBlank()) { sb.append("title=?,"); params.add(title); }
            if (!author.isBlank()) { sb.append("author=?,"); params.add(author); }
            if (!totalStr.isBlank()) {
                int newTotal = Integer.parseInt(totalStr);
                int delta = newTotal - currentTotal;
                int newAvail = currentAvail + delta;
                if (newAvail < 0) newAvail = 0;
                sb.append("total_copies=?,available_copies=?,");
                params.add(newTotal);
                params.add(newAvail);
            }
            if (params.isEmpty()) {
                System.out.println("No changes made."); return;
            }
            String sql = sb.substring(0, sb.length()-1) + " WHERE id=?";
            params.add(id);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i=0;i<params.size();i++){
                    ps.setObject(i+1, params.get(i));
                }
                ps.executeUpdate();
                System.out.println("Book updated.");
            }
        } catch (SQLException ex) {
            System.out.println("Update error: " + ex.getMessage());
        }
    }

    private void deleteBook() {
        System.out.println("\n--- DELETE BOOK ---");
        viewAllBooks();
        System.out.print("Enter book id to delete: ");
        int id = Integer.parseInt(scanner.nextLine().trim());
        try (Connection conn = getConnection()) {
            String sql = "DELETE FROM books WHERE id=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                int affected = ps.executeUpdate();
                System.out.println((affected>0) ? "Book deleted." : "Book not found.");
            }
        } catch (SQLException ex) {
            System.out.println("Delete error: " + ex.getMessage());
        }
    }

    private void viewAllBooks() {
        System.out.println("\n--- BOOK LIST ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT id,title,author,total_copies,available_copies,isbn FROM books ORDER BY title";
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                System.out.printf("%-4s %-30s %-20s %-6s %-6s %-12s%n","ID","Title","Author","Total","Avail","ISBN");
                while (rs.next()) {
                    System.out.printf("%-4d %-30s %-20s %-6d %-6d %-12s%n",
                            rs.getInt("id"),
                            truncate(rs.getString("title"),30),
                            truncate(rs.getString("author"),20),
                            rs.getInt("total_copies"),
                            rs.getInt("available_copies"),
                            rs.getString("isbn"));
                }
            }
        } catch (SQLException ex) {
            System.out.println("View books error: " + ex.getMessage());
        }
    }

    private void searchBook() {
        System.out.print("Search title keyword: ");
        String kw = scanner.nextLine().trim();
        try (Connection conn = getConnection()) {
            String sql = "SELECT id,title,author,available_copies FROM books WHERE title LIKE ? ORDER BY title";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, "%" + kw + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    System.out.printf("%-4s %-30s %-20s %-6s%n","ID","Title","Author","Avail");
                    while (rs.next()) {
                        System.out.printf("%-4d %-30s %-20s %-6d%n",
                                rs.getInt("id"),
                                truncate(rs.getString("title"),30),
                                truncate(rs.getString("author"),20),
                                rs.getInt("available_copies"));
                    }
                }
            }
        } catch (SQLException ex) {
            System.out.println("Search error: " + ex.getMessage());
        }
    }


    private void issueBook() {
        System.out.println("\n--- ISSUE BOOK ---");
        viewAllBooks();
        System.out.print("Enter book id to issue: ");
        int bookId = Integer.parseInt(scanner.nextLine().trim());

        try (Connection conn = getConnection()) {

            String chk = "SELECT available_copies FROM books WHERE id=?";
            int avail = 0;
            try (PreparedStatement ps = conn.prepareStatement(chk)) {
                ps.setInt(1, bookId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) avail = rs.getInt("available_copies");
                    else { System.out.println("Book not found."); return;}
                }
            }
            if (avail <= 0) {

                System.out.println("No copies available. Consider reserving.");
                return;
            }

            LocalDate issueDate = LocalDate.now();
            LocalDate dueDate = issueDate.plusDays(14); // 2 weeks loan period
            String insert = "INSERT INTO issues (user_id,book_id,issue_date,due_date) VALUES (?,?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, currentSession.userId);
                ps.setInt(2, bookId);
                ps.setDate(3, Date.valueOf(issueDate));
                ps.setDate(4, Date.valueOf(dueDate));
                ps.executeUpdate();
            }

            try (PreparedStatement ps2 = conn.prepareStatement("UPDATE books SET available_copies=available_copies-1 WHERE id=?")) {
                ps2.setInt(1, bookId);
                ps2.executeUpdate();
            }
            System.out.println("Book issued. Due date: " + dueDate);
        } catch (SQLException ex) {
            System.out.println("Issue error: " + ex.getMessage());
        }
    }

    private void returnBook() {
        System.out.println("\n--- RETURN BOOK ---");
        viewMyIssues();
        System.out.print("Enter issue id to return: ");
        int issueId = Integer.parseInt(scanner.nextLine().trim());

        try (Connection conn = getConnection()) {
            String fetch = "SELECT id,book_id,issue_date,due_date,return_date FROM issues WHERE id=? AND user_id=?";
            try (PreparedStatement ps = conn.prepareStatement(fetch)) {
                ps.setInt(1, issueId);
                ps.setInt(2, currentSession.userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Issue record not found.");
                        return;
                    }
                    if (rs.getDate("return_date") != null) {
                        System.out.println("Already returned.");
                        return;
                    }
                    Date due = rs.getDate("due_date");
                    int bookId = rs.getInt("book_id");
                    LocalDate today = LocalDate.now();
                    long daysOverdue = 0;
                    if (today.isAfter(due.toLocalDate())) {
                        daysOverdue = today.toEpochDay() - due.toLocalDate().toEpochDay();
                    }
                    double fine = daysOverdue * FINE_PER_DAY;

                    String upd = "UPDATE issues SET return_date=?, fine_collected=? WHERE id=?";
                    try (PreparedStatement ps2 = conn.prepareStatement(upd)) {
                        ps2.setDate(1, Date.valueOf(today));
                        ps2.setDouble(2, fine);
                        ps2.setInt(3, issueId);
                        ps2.executeUpdate();
                    }

                    try (PreparedStatement ps3 = conn.prepareStatement("UPDATE books SET available_copies=available_copies+1 WHERE id=?")) {
                        ps3.setInt(1, bookId);
                        ps3.executeUpdate();
                    }
                    if (fine > 0) {
                        String fineInsert = "INSERT INTO fines (issue_id,amount) VALUES (?,?)";
                        try (PreparedStatement fps = conn.prepareStatement(fineInsert)) {
                            fps.setInt(1, issueId);
                            fps.setDouble(2, fine);
                            fps.executeUpdate();
                        }
                        System.out.printf("Book returned. Fine due: %.2f%n", fine);
                    } else {
                        System.out.println("Book returned. No fine.");
                    }


                    fulfillReservations(conn, bookId);
                }
            }
        } catch (SQLException ex) {
            System.out.println("Return error: " + ex.getMessage());
        }
    }


    private void fulfillReservations(Connection conn, int bookId) throws SQLException {
        String q = "SELECT id, user_id FROM reservations WHERE book_id=? AND fulfilled=false ORDER BY reservation_date LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(q)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int resId = rs.getInt("id");
                    int userId = rs.getInt("user_id");

                    try (PreparedStatement ups = conn.prepareStatement("UPDATE reservations SET fulfilled=true WHERE id=?")) {
                        ups.setInt(1, resId);
                        ups.executeUpdate();
                    }

                    System.out.println("Reservation fulfilled for user_id=" + userId + " for book_id=" + bookId + ". Admin may notify via email.");

                }
            }
        }
    }

    private void reserveBook() {
        System.out.println("\n--- RESERVE (Advance Booking) ---");
        viewAllBooks();
        System.out.print("Enter book id to reserve: ");
        int bookId = Integer.parseInt(scanner.nextLine().trim());
        try (Connection conn = getConnection()) {
            String insert = "INSERT INTO reservations (user_id,book_id) VALUES (?,?)";
            try (PreparedStatement ps = conn.prepareStatement(insert)) {
                ps.setInt(1, currentSession.userId);
                ps.setInt(2, bookId);
                ps.executeUpdate();
                System.out.println("Reservation placed. You will be notified when it becomes available.");
            }
        } catch (SQLException ex) {
            System.out.println("Reserve error: " + ex.getMessage());
        }
    }


    private void generateReports() {
        System.out.println("\n--- REPORTS ---");
        System.out.println("1) Currently Issued Books");
        System.out.println("2) Overdue Books");
        System.out.println("3) Fines Collected");
        System.out.print("Choose: ");
        String c = scanner.nextLine().trim();
        switch (c) {
            case "1": reportIssuedBooks(); break;
            case "2": reportOverdueBooks(); break;
            case "3": reportFinesCollected(); break;
            default: System.out.println("Invalid choice.");
        }
    }

    private void reportIssuedBooks() {
        System.out.println("\n--- ISSUED BOOKS ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT i.id,u.username,b.title,i.issue_date,i.due_date,i.return_date FROM issues i JOIN users u ON u.id=i.user_id JOIN books b ON b.id=i.book_id WHERE i.return_date IS NULL";
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                System.out.printf("%-4s %-15s %-25s %-12s %-12s%n","ID","User","Book","Issue","Due");
                while (rs.next()) {
                    System.out.printf("%-4d %-15s %-25s %-12s %-12s%n",
                            rs.getInt(1),
                            truncate(rs.getString(2),15),
                            truncate(rs.getString(3),25),
                            rs.getDate(4),
                            rs.getDate(5));
                }
            }
        } catch (SQLException ex) {
            System.out.println("Report error: " + ex.getMessage());
        }
    }

    private void reportOverdueBooks() {
        System.out.println("\n--- OVERDUE BOOKS ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT i.id,u.username,b.title,i.issue_date,i.due_date, DATEDIFF(CURDATE(), i.due_date) as overdue_days FROM issues i JOIN users u ON u.id=i.user_id JOIN books b ON b.id=i.book_id WHERE i.return_date IS NULL AND i.due_date < CURDATE()";
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                System.out.printf("%-4s %-15s %-25s %-12s %-12s %-8s%n","ID","User","Book","Issue","Due","DaysOV");
                while (rs.next()) {
                    System.out.printf("%-4d %-15s %-25s %-12s %-12s %-8d%n",
                            rs.getInt(1),
                            truncate(rs.getString(2),15),
                            truncate(rs.getString(3),25),
                            rs.getDate(4),
                            rs.getDate(5),
                            rs.getInt(6));
                }
            }
        } catch (SQLException ex) {
            System.out.println("Overdue report error: " + ex.getMessage());
        }
    }

    private void reportFinesCollected() {
        System.out.println("\n--- FINES COLLECTED (recent) ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT f.id, f.issue_id, f.amount, f.collected_on FROM fines f ORDER BY f.collected_on DESC LIMIT 50";
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                System.out.printf("%-4s %-8s %-8s %-20s%n","ID","IssueID","Amount","CollectedOn");
                while (rs.next()) {
                    System.out.printf("%-4d %-8d %-8.2f %-20s%n",
                            rs.getInt(1),
                            rs.getInt(2),
                            rs.getDouble(3),
                            rs.getTimestamp(4));
                }
            }
        } catch (SQLException ex) {
            System.out.println("Fines report error: " + ex.getMessage());
        }
    }

    private void viewUsers() {
        System.out.println("\n--- USERS ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT id,username,email,role,created_at FROM users ORDER BY id";
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                System.out.printf("%-4s %-15s %-25s %-8s %-20s%n","ID","Username","Email","Role","CreatedAt");
                while (rs.next()) {
                    System.out.printf("%-4d %-15s %-25s %-8s %-20s%n",
                            rs.getInt(1),
                            rs.getString(2),
                            truncate(rs.getString(3),25),
                            rs.getString(4),
                            rs.getTimestamp(5));
                }
            }
        } catch (SQLException ex) {
            System.out.println("Users view error: " + ex.getMessage());
        }
    }

    private void viewMyIssues() {
        System.out.println("\n--- MY ISSUES ---");
        try (Connection conn = getConnection()) {
            String sql = "SELECT i.id,b.title,i.issue_date,i.due_date,i.return_date,i.fine_collected FROM issues i JOIN books b ON b.id=i.book_id WHERE i.user_id=? ORDER BY i.issue_date DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, currentSession.userId);
                try (ResultSet rs = ps.executeQuery()) {
                    System.out.printf("%-4s %-30s %-12s %-12s %-12s %-8s%n","ID","Book","Issue","Due","Return","Fine");
                    while (rs.next()) {
                        System.out.printf("%-4d %-30s %-12s %-12s %-12s %-8.2f%n",
                                rs.getInt(1),
                                truncate(rs.getString(2),30),
                                rs.getDate(3),
                                rs.getDate(4),
                                (rs.getDate(5)==null ? "-" : rs.getDate(5)),
                                rs.getDouble(6));
                    }
                }
            }
        } catch (SQLException ex) {
            System.out.println("My issues error: " + ex.getMessage());
        }
    }


    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private void close() {
        scanner.close();
    }

    private static String truncate(String s, int len) {
        if (s == null) return "";
        return s.length() <= len ? s : s.substring(0, len-3) + "...";
    }


    static class UserSession {
        int userId;
        String username;
        String email;
        String role;

        UserSession(int userId, String username, String email, String role) {
            this.userId = userId;
            this.username = username;
            this.email = email;
            this.role = role;
        }

        boolean isAdmin() { return "ADMIN".equalsIgnoreCase(role); }
    }

}
