package Oasis;

import java.util.*;
import java.sql.*;

// ********************************     ONLINE RESERVATION SYSTEM       ************************************************
public class Task1 {
    private static final int MIN = 100;
    private static final int MAX = 1000;


    private static final String DB_HOST = "localhost";
    private static final int DB_PORT = 3307;
    private static final String DB_NAME = "reservations";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "password";


    public static class PnrRecord {
        private int pnrNumber;
        private String passengerName;
        private String trainNumber;
        private String classType;
        private String journeyDate;
        private String from;
        private String to;

        private final Scanner scanner;

        public PnrRecord(Scanner scanner) {
            this.scanner = scanner;
        }

        public int getPnrNumber() {
            Random random = new Random();
            pnrNumber = random.nextInt(MAX - MIN + 1) + MIN;
            return pnrNumber;
        }

        public String getPassengerName() {
            System.out.print("Enter the passenger name: ");
            passengerName = scanner.nextLine().trim();
            return passengerName;
        }

        public String getTrainNumber() {
            System.out.print("Enter the Train number : ");
            trainNumber = scanner.nextLine().trim();
            return trainNumber;
        }

        public String getClassType() {
            System.out.print("Enter the class type: ");
            classType = scanner.nextLine().trim();
            return classType;
        }

        public String getJourneyDate() {
            System.out.print("Enter the journey date as 'YYYY-MM-DD' format: ");
            journeyDate = scanner.nextLine().trim();
            return journeyDate;
        }

        public String getFrom() {
            System.out.print("Enter the starting place : ");
            from = scanner.nextLine().trim();
            return from;
        }

        public String getTo() {
            System.out.print("Enter the destination place : ");
            to = scanner.nextLine().trim();
            return to;
        }
    }


    private static void ensureUsersTableExists(Connection connection) throws SQLException {
        String createSql = "CREATE TABLE IF NOT EXISTS users ("
                + "user_id INT AUTO_INCREMENT PRIMARY KEY,"
                + "username VARCHAR(100) NOT NULL UNIQUE,"
                + "password VARCHAR(255) NOT NULL"
                + ")";
        try (Statement st = connection.createStatement()) {
            st.execute(createSql);
        }
    }


    private static boolean authenticateUser(Connection connection, Scanner scanner) {
        final String findUser = "SELECT password FROM users WHERE username = ?";
        final String insertUser = "INSERT INTO users (username, password) VALUES (?, ?)";

        while (true) {
            System.out.print("Login - Enter username: ");
            String username = scanner.nextLine().trim();

            System.out.print("Login - Enter password: ");
            String password = scanner.nextLine().trim();

            if (username.isEmpty() || password.isEmpty()) {
                System.out.println("Username and password cannot be empty. Try again.\n");
                continue;
            }

            try (PreparedStatement psFind = connection.prepareStatement(findUser)) {
                psFind.setString(1, username);
                try (ResultSet rs = psFind.executeQuery()) {
                    if (rs.next()) {
                        // user exists -> verify password
                        String stored = rs.getString("password");
                        if (password.equals(stored)) {
                            System.out.println("Login successful. Welcome back, " + username + "!");
                            return true;
                        } else {
                            System.out.println("Invalid password. Try again.\n");
                            continue; // loop again
                        }
                    } else {
                        // user not found -> create new user and log in
                        try (PreparedStatement psInsert = connection.prepareStatement(insertUser)) {
                            psInsert.setString(1, username);
                            psInsert.setString(2, password);
                            psInsert.executeUpdate();
                            System.out.println("No existing account found. Created new account and logged in as: " + username);
                            return true;
                        } catch (SQLException insertEx) {
                            // race condition or constraint error - loop and try again
                            System.out.println("Error creating user: " + insertEx.getMessage());
                            continue;
                        }
                    }
                }
            } catch (SQLException e) {
                System.out.println("Login error: " + e.getMessage());
                return false; // fail on DB error
            }
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, "UTF-8");


        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=UTC", DB_HOST, DB_PORT, DB_NAME);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC driver not found. Make sure connector is on the classpath.");
            scanner.close();
            return;
        }


        try (Connection connection = DriverManager.getConnection(url, DB_USER, DB_PASS)) {
            System.out.println("Connected to database: " + DB_NAME + "@" + DB_HOST + ":" + DB_PORT + "\n");


            try {
                ensureUsersTableExists(connection);
            } catch (SQLException e) {
                System.out.println("Error ensuring users table exists: " + e.getMessage());
                scanner.close();
                return;
            }


            boolean loggedIn = authenticateUser(connection, scanner);
            if (!loggedIn) {
                System.out.println("Login failed due to an error. Program will exit.");
                scanner.close();
                return;
            }

            final String InsertQuery = "INSERT INTO reservations (pnr_number, passenger_name, train_number, class_type, journey_date, from_place, to_place) VALUES (?,?,?,?,?,?,?)";
            final String DeleteQuery = "DELETE FROM reservations WHERE pnr_number = ?";
            final String ShowQuery = "SELECT * FROM reservations ORDER BY journey_date, pnr_number";

            boolean running = true;
            while (running) {
                System.out.println("\nEnter the choice : ");
                System.out.println("1. Insert Record");
                System.out.println("2. Delete Record");
                System.out.println("3. Show All Records");
                System.out.println("4. Exit");
                System.out.print("Choice: ");

                String raw = scanner.nextLine().trim();
                int choice;
                try {
                    choice = Integer.parseInt(raw);
                } catch (NumberFormatException nfe) {
                    System.out.println("Invalid choice. Try again.");
                    continue;
                }

                if (choice == 1) {
                    PnrRecord p1 = new PnrRecord(scanner);
                    int pnr_number = p1.getPnrNumber();
                    String passengerName = p1.getPassengerName();
                    String trainNumber = p1.getTrainNumber();
                    String classType = p1.getClassType();
                    String journeyDate = p1.getJourneyDate();
                    String getFrom = p1.getFrom();
                    String getTo = p1.getTo();

                    try (PreparedStatement ps = connection.prepareStatement(InsertQuery)) {
                        ps.setInt(1, pnr_number);
                        ps.setString(2, passengerName);
                        ps.setString(3, trainNumber);
                        ps.setString(4, classType);
                        ps.setString(5, journeyDate);
                        ps.setString(6, getFrom);
                        ps.setString(7, getTo);

                        int rowsAffected = ps.executeUpdate();
                        if (rowsAffected > 0) {
                            System.out.println("Record Added Successfully. PNR: " + pnr_number);
                        } else {
                            System.out.println("No records were added.");
                        }
                    } catch (SQLException e) {
                        System.out.println("Insert error: " + e.getMessage());
                    }

                } else if (choice == 2) {
                    System.out.print("Enter PNR number to delete: ");
                    String pnrStr = scanner.nextLine().trim();
                    try {
                        int pnrToDelete = Integer.parseInt(pnrStr);
                        try (PreparedStatement ps = connection.prepareStatement(DeleteQuery)) {
                            ps.setInt(1, pnrToDelete);
                            int deleted = ps.executeUpdate();
                            if (deleted > 0) System.out.println("Deleted PNR " + pnrToDelete);
                            else System.out.println("No record found with PNR " + pnrToDelete);
                        }
                    } catch (NumberFormatException nfe) {
                        System.out.println("Invalid PNR number.");
                    } catch (SQLException e) {
                        System.out.println("Delete error: " + e.getMessage());
                    }

                } else if (choice == 3) {
                    try (Statement st = connection.createStatement();
                         ResultSet rs = st.executeQuery(ShowQuery)) {
                        System.out.println("\nAll reservations:");
                        System.out.printf("%-8s %-20s %-12s %-10s %-12s %-12s %-12s\n", "PNR", "Passenger", "TrainNo", "Class", "JourneyDate", "From", "To");
                        System.out.println("--------------------------------------------------------------------------------");
                        boolean found = false;
                        while (rs.next()) {
                            found = true;
                            java.sql.Date sqlDate = rs.getDate("journey_date");
                            String journeyDateStr = (sqlDate != null) ? sqlDate.toLocalDate().toString() : "";

                            System.out.printf("%-8d %-20s %-12s %-10s %-12s %-12s %-12s\n",
                                    rs.getInt("pnr_number"),
                                    rs.getString("passenger_name"),
                                    rs.getString("train_number"),
                                    rs.getString("class_type"),
                                    journeyDateStr,
                                    rs.getString("from_place"),
                                    rs.getString("to_place")
                            );
                        }
                        if (!found) {
                            System.out.println("No reservations found.");
                        }
                    } catch (SQLException e) {
                        System.out.println("Show error: " + e.getMessage());
                    }

                } else if (choice == 4) {
                    running = false;
                    System.out.println("Exiting...");

                } else {
                    System.out.println("Unknown option.");
                }
            }

        } catch (SQLException e) {
            System.err.println("Connection failed: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }
}

