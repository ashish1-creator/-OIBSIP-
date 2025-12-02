package Oasis;

import java.util.InputMismatchException;
import java.util.Scanner;

// **************************************         ATM INTERFACE        *************************************************

public class Task3 {


    private static final Scanner scanner = new Scanner(System.in);


    static class BankAccount {
        private String userName;
        private String password;
        private int accountNo;
        private int transactions = 0;
        private StringBuilder transactionHistory = new StringBuilder();
        private float balance = 15000f;

        public void register() {
            System.out.print("Enter your userName: ");

            this.userName = scanner.nextLine().trim();
            System.out.print("Enter your password: ");
            this.password = scanner.nextLine().trim();
            System.out.print("Enter your accountNo: ");

            while (true) {
                try {
                    this.accountNo = Integer.parseInt(scanner.nextLine().trim());
                    break;
                } catch (NumberFormatException e) {
                    System.out.print("Invalid account number. Enter numeric accountNo: ");
                }
            }
            System.out.println("\nRegistration Successful. Please Log In to your BankAccount");
        }

        public boolean login() {
            boolean isLogin = false;

            while (!isLogin) {
                System.out.print("Enter your userName: ");
                String Username = scanner.nextLine().trim();
                if (Username.equals(userName)) {
                    while (!isLogin) {
                        System.out.print("Enter your password: ");
                        String Password = scanner.nextLine().trim();
                        if (Password.equals(password)) {
                            System.out.println("\nUser Login Successful");
                            isLogin = true;
                        } else {
                            System.out.println("Incorrect password! Try again.");
                        }
                    }
                } else {
                    System.out.println("Username not found! Try again.");
                }
            }
            return isLogin;
        }

        public void withdraw() {
            System.out.print("Enter Amount to withdraw: ");
            float amount;
            try {
                amount = Float.parseFloat(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount.");
                return;
            }

            if (amount <= 0) {
                System.out.println("Enter an amount greater than 0.");
                return;
            }

            if (balance >= amount) {
                transactions++;
                balance -= amount;
                System.out.println("\nWithdraw Successful");
                transactionHistory.append(amount).append(" Rs Withdrawn\n");
            } else {
                System.out.println("Insufficient balance");
            }
        }

        public void deposit() {
            System.out.print("Enter Amount to deposit: ");
            float amount;
            try {
                amount = Float.parseFloat(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount.");
                return;
            }

            if (amount <= 0) {
                System.out.println("Enter an amount greater than 0.");
                return;
            }

            float depositLimit = 10000f; // corrected limit
            if (amount <= depositLimit) {
                transactions++;
                balance += amount;
                System.out.println("\nDeposit Successful");
                transactionHistory.append(amount).append(" Rs Deposited\n");
            } else {
                System.out.println("The Deposit limit is " + (int) depositLimit + " Rs");
            }
        }

        public void transfer() {
            System.out.print("Enter Recipient's Name: ");
            String recipient = scanner.nextLine().trim();
            System.out.print("Enter amount to transfer: ");
            float amount;
            try {
                amount = Float.parseFloat(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount.");
                return;
            }

            if (amount <= 0) {
                System.out.println("Enter an amount greater than 0.");
                return;
            }

            float transferLimit = 20000f;
            if (balance >= amount) {
                if (amount <= transferLimit) {
                    transactions++;
                    balance -= amount;
                    System.out.println("\nTransfer Successful to " + recipient);
                    transactionHistory.append(amount).append(" Rs transferred to ").append(recipient).append("\n");
                } else {
                    System.out.println("The Transfer limit is " + (int) transferLimit + " Rs");
                }
            } else {
                System.out.println("Insufficient Balance!");
            }
        }

        public void checkBalance() {
            System.out.printf("\nYour Balance: %.2f Rs%n", balance);
        }

        public void transactionHistory() {
            if (transactions == 0) {
                System.out.println("No transactions found!");
            } else {
                System.out.println("\nTransaction History:");
                System.out.println(transactionHistory.toString());
            }
        }
    }


    public static int takeInput(int limit) {
        int input = 0;
        boolean flag = false;

        while (!flag) {
            String line = scanner.nextLine().trim();
            try {
                input = Integer.parseInt(line);
                if (input < 1 || input > limit) {
                    System.out.println("Choose the number between 1 to " + limit);
                } else {
                    flag = true;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter a number between 1 to " + limit);
            }
        }
        return input;
    }


    public static void main(String[] args) {
        System.out.println("\nWELCOME TO ATM INTERFACE");
        System.out.println("Choose One Option:");
        System.out.println("1. Register\n2. Exit");
        int choose = takeInput(2);
        if (choose == 1) {
            BankAccount ba = new BankAccount();
            ba.register();
            while (true) {
                System.out.println("\nChoose One Option:");
                System.out.println("1. Login\n2. Exit");
                int ch = takeInput(2);
                if (ch == 1) {
                    if (ba.login()) {
                        boolean isFinished = false;
                        while (!isFinished) {
                            System.out.println(
                                    "\n1. Withdraw\n2. Deposit\n3. Transfer\n4. Check Balance\n5. Transaction History\n6. Exit");
                            System.out.print("ENTER YOUR CHOICE: ");
                            int c = takeInput(6);
                            switch (c) {
                                case 1:
                                    ba.withdraw();
                                    break;
                                case 2:
                                    ba.deposit();
                                    break;
                                case 3:
                                    ba.transfer();
                                    break;
                                case 4:
                                    ba.checkBalance();
                                    break;
                                case 5:
                                    ba.transactionHistory();
                                    break;
                                case 6:
                                    isFinished = true;
                                    break;
                                default:
                                    System.out.println("Invalid choice.");
                            }
                        }
                    }
                } else {
                    System.out.println("Goodbye!");
                    System.exit(0);
                }
            }
        } else {
            System.out.println("Goodbye!");
            System.exit(0);
        }
    }
}
