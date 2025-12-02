package Oasis;

import java.util.Random;
import java.util.Scanner;

public class Task2 {
    public static void main(String[] args) {

        Random random = new Random();
        Scanner scanner = new Scanner(System.in);

        int randomNumber = random.nextInt(1, 11);
        int guess;
        int attempts = 0;
        int maxAttempts = 5;
        int score = 0;

        System.out.println(" NUMBER GUESSING GAME ");
        System.out.println("Guess a number between 1 and 10");
        System.out.println("You have only " + maxAttempts + " attempts!\n");

        while (attempts < maxAttempts) {
            System.out.print("Enter your guess: ");
            guess = scanner.nextInt();
            attempts++;

            if (guess < randomNumber) {
                System.out.println("TOO LOW! Try again.\n");
            }
            else if (guess > randomNumber) {
                System.out.println("TOO HIGH! Try again.\n");
            }
            else {
                System.out.println("\nCORRECT! The number was " + randomNumber);
                System.out.println("Attempts taken: " + attempts);


                score = (maxAttempts + 1 - attempts) * 10;
                System.out.println("Your Score: " + score);

                System.out.println("You have won!");
                scanner.close();
                return;
            }
        }


        System.out.println("\nGame Over! You used all attempts.");
        System.out.println("The correct number was: " + randomNumber);
        System.out.println("Your Score: 0");

        scanner.close();
    }
}

