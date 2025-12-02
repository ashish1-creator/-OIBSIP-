package Oasis;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

// ******************************************* ONLINE EXAMINATION ******************************************************

public class Task4 {

    public static void main(String[] args) {
        new App().start();
    }


    static class App {
        private final Scanner scanner = new Scanner(System.in);
        private final UserService userService = new UserService();
        private final QuestionService questionService = new QuestionService();
        private final ExamService examService = new ExamService();

        public void start() {
            System.out.println("==== ONLINE EXAMINATION (Console) ====");

            System.out.print("Username: ");
            String username = scanner.nextLine().trim();

            System.out.print("Password: ");
            String password = scanner.nextLine().trim();

            User user = userService.login(username, password);
            if (user == null) {
                System.out.println("User not found. Creating new account...");
                user = userService.signup(username, password);
            }

            System.out.println("Welcome, " + user.getFullName() + " (" + user.getUsername() + ")");

            boolean running = true;
            while (running) {
                System.out.println("\n--- MENU ---");
                System.out.println("1) Update profile");
                System.out.println("2) Change password");
                System.out.println("3) Start exam");
                System.out.println("4) Logout / Exit");
                System.out.print("Choice: ");
                String c = scanner.nextLine().trim();
                switch (c) {
                    case "1":
                        System.out.print("Full name: ");
                        user.setFullName(scanner.nextLine().trim());
                        System.out.print("Email: ");
                        user.setEmail(scanner.nextLine().trim());
                        userService.updateProfile(user);
                        System.out.println("Profile updated.");
                        break;
                    case "2":
                        System.out.print("New password: ");
                        user.setPassword(scanner.nextLine().trim());
                        userService.updateProfile(user);
                        System.out.println("Password changed.");
                        break;
                    case "3":
                        startExamFlow(user);
                        break;
                    case "4":
                        System.out.println("Thanks For Participating!");
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid choice.");
                }
            }
        }

        private void startExamFlow(User user) {
            List<Question> questions = questionService.getQuestions();
            int durationSeconds = 60;
            System.out.println("\nStarting exam. Duration: " + durationSeconds + " seconds.");
            System.out.println("Press enter to begin...");
            scanner.nextLine();

            ExamSession session = examService.startExam(questions.size());

            long examEndTime = System.currentTimeMillis() + durationSeconds * 1000L;
            ExecutorService executor = Executors.newSingleThreadExecutor();

            try {
                for (int i = 0; i < questions.size(); i++) {
                    long now = System.currentTimeMillis();
                    long remainingMs = examEndTime - now;
                    if (remainingMs <= 0) {
                        System.out.println("\nTime is up! Auto-submitting...");
                        break;
                    }

                    Question q = questions.get(i);
                    System.out.println("\nQ" + (i + 1) + ") " + q.question);
                    for (int j = 0; j < q.options.length; j++) {
                        System.out.println((j + 1) + ") " + q.options[j]);
                    }
                    System.out.println("Remaining time: " + (remainingMs / 1000) + " seconds");


                    Callable<String> inputTask = () -> {
                        System.out.print("Your answer (1-" + q.options.length + ", or 0 to skip): ");
                        return scanner.nextLine().trim();
                    };

                    Future<String> future = executor.submit(inputTask);
                    String answerStr = null;
                    try {
                        answerStr = future.get(remainingMs, TimeUnit.MILLISECONDS);
                    } catch (TimeoutException te) {
                        System.out.println("\nTime expired while answering. Auto-submitting exam...");
                        future.cancel(true);
                        break;
                    } catch (ExecutionException | InterruptedException ex) {
                        System.out.println("\nInput interrupted. Skipping question.");
                        future.cancel(true);
                    }

                    int ans = 0;
                    try {
                        ans = Integer.parseInt(answerStr);
                    } catch (Exception e) {
                        ans = 0; // treat as skip or invalid
                    }
                    if (ans < 0 || ans > q.options.length) ans = 0;
                    session.answers[i] = ans;
                }
            } finally {
                executor.shutdownNow();
            }

            int score = examService.calculateScore(questions, session);
            session.submitted = true;
            System.out.println("\n--- Exam Finished ---");
            System.out.println("Score: " + score + " / " + questions.size());
            System.out.println("Details:");
            for (int i = 0; i < questions.size(); i++) {
                Question q = questions.get(i);
                System.out.print("Q" + (i + 1) + " - Your: ");
                int a = session.answers[i];
                System.out.print((a == 0 ? "No answer" : a + ") " + q.options[a-1]));
                System.out.println(" | Correct: " + q.correct + ") " + q.options[q.correct - 1]);
            }


        }
    }



    static class User {
        private String username;
        private String password;
        private String fullName;
        private String email;

        public User(String username, String password, String fullName, String email) {
            this.username = username;
            this.password = password;
            this.fullName = fullName;
            this.email = email;
        }

        public String getUsername() { return username; }
        public String getPassword() { return password; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }

        public void setPassword(String password) { this.password = password; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public void setEmail(String email) { this.email = email; }

        @Override
        public String toString() {

            return username + "," + password + "," + escapeComma(fullName) + "," + escapeComma(email);
        }

        private String escapeComma(String s) {
            return s == null ? "" : s.replace(",", ";");
        }

        public static User fromCsv(String line) {
            if (line == null || line.trim().isEmpty()) return null;
            String[] parts = line.split(",", 4);
            if (parts.length < 4) return null;
            return new User(parts[0], parts[1], parts[2].replace(";", ","), parts[3].replace(";", ","));
        }
    }

    static class Question {
        String question;
        String[] options;
        int correct; // 1-based index

        public Question(String question, String[] options, int correct) {
            this.question = question;
            this.options = options;
            this.correct = correct;
        }
    }

    static class ExamSession {
        int[] answers; // 0 = not answered; else 1..n
        boolean submitted = false;
    }


    static class UserService {
        private final Path storageFile;

        public UserService() {
            try {
                Files.createDirectories(Paths.get("storage"));
            } catch (IOException ignored) {}
            storageFile = Paths.get("storage", "users.txt");
            try {
                if (!Files.exists(storageFile)) Files.createFile(storageFile);
            } catch (IOException ignored) {}
        }

        public User login(String username, String password) {
            List<User> users = loadAll();
            for (User u : users) {
                if (u.getUsername().equals(username) && u.getPassword().equals(password)) {
                    return u;
                }
            }
            return null;
        }

        public User signup(String username, String password) {
            User u = new User(username, password, "Unnamed", "noemail@example.com");
            append(u);
            return u;
        }

        public void updateProfile(User user) {
            List<User> users = loadAll();
            try (BufferedWriter bw = Files.newBufferedWriter(storageFile, StandardOpenOption.TRUNCATE_EXISTING)) {
                for (User u : users) {
                    if (u.getUsername().equals(user.getUsername())) {
                        bw.write(user.toString());
                    } else {
                        bw.write(u.toString());
                    }
                    bw.newLine();
                }
            } catch (IOException ex) {
                System.out.println("Failed to update profile: " + ex.getMessage());
            }
        }

        private List<User> loadAll() {
            List<User> list = new ArrayList<>();
            try (BufferedReader br = Files.newBufferedReader(storageFile)) {
                String line;
                while ((line = br.readLine()) != null) {
                    User u = User.fromCsv(line);
                    if (u != null) list.add(u);
                }
            } catch (IOException ignored) {}
            return list;
        }

        private void append(User user) {
            try (BufferedWriter bw = Files.newBufferedWriter(storageFile, StandardOpenOption.APPEND)) {
                bw.write(user.toString());
                bw.newLine();
            } catch (IOException ex) {
                System.out.println("Failed to save user: " + ex.getMessage());
            }
        }
    }

    static class QuestionService {
        public List<Question> getQuestions() {

            List<Question> list = new ArrayList<>();
            list.add(new Question("What is the capital of India?",
                    new String[]{"Mumbai", "New Delhi", "Kolkata", "Chennai"}, 2));
            list.add(new Question("Who invented Java?",
                    new String[]{"James Gosling", "Dennis Ritchie", "Bjarne Stroustrup", "Guido van Rossum"}, 1));
            list.add(new Question("Which data type holds true/false?",
                    new String[]{"int", "String", "boolean", "char"}, 3));
            list.add(new Question("Which loop runs until a condition is false?",
                    new String[]{"for", "while", "if", "switch"}, 2));
            return list;
        }
    }

    static class ExamService {
        public ExamSession startExam(int totalQuestions) {
            ExamSession s = new ExamSession();
            s.answers = new int[totalQuestions];
            Arrays.fill(s.answers, 0);
            s.submitted = false;
            return s;
        }

        public int calculateScore(List<Question> questions, ExamSession session) {
            int score = 0;
            for (int i = 0; i < questions.size() && i < session.answers.length; i++) {
                int ans = session.answers[i];
                if (ans != 0 && ans == questions.get(i).correct) score++;
            }
            return score;
        }
    }
}


