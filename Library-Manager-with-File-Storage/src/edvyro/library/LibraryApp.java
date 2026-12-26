package edvyro.library;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/** Console screens for the library. Run: java -cp out edvyro.library.Main data/library-records-sample.csv */
public class LibraryApp {
    private static final String LINE = "========================================";
    private final Path file;
    private final Library library;
    private final Scanner in = new Scanner(System.in);
    private boolean dirty;

    public LibraryApp(Path file) {
        this.file = file;
        LoadResult result = CsvStore.load(file);
        for (String warning : result.warnings()) {
            System.out.println("Warning: " + warning);
        }
        this.library = new Library(result.books());
        System.out.println("Loaded " + result.books().size() + " books from " + file);
    }

    public void run() {
        while (true) {
            printMenu();
            String choice = ask("Choose an option (1-8): ");
            if (choice == null) {
                System.out.println("\nInput closed. Exiting without discarding saved data.");
                return;
            }

            try {
                switch (choice) {
                    case "1" -> displayAllBooks();
                    case "2" -> searchBooks();
                    case "3" -> borrowBook();
                    case "4" -> returnBook();
                    case "5" -> viewOverdueBooks();
                    case "6" -> displaySummary();
                    case "7" -> saveRecords();
                    case "8" -> {
                        if (confirmExit()) {
                            return;
                        }
                    }
                    default -> System.out.println("Invalid choice. Please enter a number from 1 to 8.");
                }
            } catch (LibraryException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Could not save file: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println(LINE);
        System.out.println("       LIBRARY MANAGEMENT SYSTEM");
        System.out.println(LINE);
        System.out.println();
        System.out.println("1. Display All Books");
        System.out.println("2. Search Books by Title or Author");
        System.out.println("3. Borrow a Book");
        System.out.println("4. Return a Book");
        System.out.println("5. View Overdue Books");
        System.out.println("6. Display Library Summary");
        System.out.println("7. Save Library Records");
        System.out.println("8. Exit");
        System.out.println();
        System.out.println(LINE);
    }

    private void displayAllBooks() {
        List<Book> books = library.all();
        if (books.isEmpty()) {
            System.out.println("No books in the library.");
            return;
        }
        printBookTable(books);
    }

    private void searchBooks() {
        String query = ask("Enter title or author to search: ");
        if (query == null) {
            return;
        }
        if (query.isEmpty()) {
            System.out.println("Search text cannot be empty.");
            return;
        }

        List<Book> matches = library.search(query);
        if (matches.isEmpty()) {
            System.out.println("No books matched \"" + query + "\".");
            return;
        }
        System.out.println("Found " + matches.size() + " matching book(s):");
        printBookTable(matches);
    }

    private void borrowBook() {
        String bookId = ask("Enter Book ID: ");
        if (bookId == null) {
            return;
        }
        String memberId = ask("Enter Member ID (e.g., M014): ");
        if (memberId == null) {
            return;
        }

        Book borrowed = library.borrow(bookId.toUpperCase(Locale.ROOT), memberId.toUpperCase(Locale.ROOT), LocalDate.now());
        dirty = true;
        System.out.println("Success: Borrowed \"" + borrowed.getTitle() + "\" to " + borrowed.getBorrowerId()
                + ". Due date: " + borrowed.getDueDate());
    }

    private void returnBook() {
        String bookId = ask("Enter Book ID: ");
        if (bookId == null) {
            return;
        }

        Book returned = library.giveBack(bookId.toUpperCase(Locale.ROOT));
        dirty = true;
        System.out.println("Success: Returned \"" + returned.getTitle() + "\". It is now available.");
    }

    private void viewOverdueBooks() {
        LocalDate today = LocalDate.now();
        List<Book> overdue = library.overdue(today);
        if (overdue.isEmpty()) {
            System.out.println("No overdue books as of " + today + ".");
            return;
        }
        System.out.println("Overdue books as of " + today + " (earliest due date first):");
        printBookTable(overdue);
    }

    private void displaySummary() {
        List<Book> books = library.all();
        LocalDate today = LocalDate.now();
        long total = books.size();
        long available = books.stream().filter(Book::isAvailable).count();
        long borrowed = total - available;
        long overdue = library.overdue(today).size();

        System.out.println("Library Summary (as of " + today + "):");
        System.out.println("- Total books     : " + total);
        System.out.println("- Available books : " + available);
        System.out.println("- Borrowed books  : " + borrowed);
        System.out.println("- Overdue books   : " + overdue);
        if (dirty) {
            System.out.println("- Unsaved changes : Yes");
        }
    }

    private void saveRecords() throws IOException {
        CsvStore.save(file, library.all());
        dirty = false;
        System.out.println("Saved " + library.all().size() + " books to " + file);
    }

    private boolean confirmExit() throws IOException {
        if (!dirty) {
            System.out.println("Goodbye!");
            return true;
        }

        while (true) {
            String answer = ask("You have unsaved changes. Save before exiting? (y/n/c to cancel): ");
            if (answer == null) {
                return true;
            }
            String normalized = answer.toLowerCase(Locale.ROOT);
            if (normalized.equals("y") || normalized.equals("yes")) {
                saveRecords();
                System.out.println("Goodbye!");
                return true;
            }
            if (normalized.equals("n") || normalized.equals("no")) {
                System.out.println("Exiting without saving changes. Goodbye!");
                return true;
            }
            if (normalized.equals("c") || normalized.equals("cancel")) {
                System.out.println("Exit cancelled.");
                return false;
            }
            System.out.println("Please enter y (yes), n (no), or c (cancel).");
        }
    }

    private void printBookTable(List<Book> books) {
        String format = "%-6s %-32s %-30s %-17s %-5s %-10s %-9s %-10s%n";
        System.out.printf(format, "ID", "Title", "Author", "Category", "Year", "Status", "Borrower", "Due Date");
        System.out.println("-".repeat(126));
        for (Book b : books) {
            String borrower = b.getBorrowerId() == null ? "-" : b.getBorrowerId();
            String dueDate = b.getDueDate() == null ? "-" : b.getDueDate().toString();
            System.out.printf(format,
                    b.getId(),
                    truncate(b.getTitle(), 31),
                    truncate(b.getAuthor(), 29),
                    truncate(b.getCategory(), 16),
                    b.getYear(),
                    b.getStatus().toFile(),
                    borrower,
                    dueDate);
        }
    }

    private String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }

    private String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }
}
