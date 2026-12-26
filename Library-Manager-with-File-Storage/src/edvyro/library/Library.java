package edvyro.library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** The library rules. LinkedHashMap gives fast lookup by book ID while keeping file order. */
public class Library {
    public static final int LOAN_DAYS = 14;
    private static final Pattern MEMBER_ID_PATTERN = Pattern.compile("M\\d{3}");

    private final Map<String, Book> books = new LinkedHashMap<>();

    public Library(Collection<Book> initial) {
        for (Book b : initial) {
            books.put(b.getId(), b);
        }
    }

    public static boolean isValidMemberId(String memberId) {
        return memberId != null && MEMBER_ID_PATTERN.matcher(memberId.trim()).matches();
    }

    public List<Book> all() {
        return new ArrayList<>(books.values());
    }

    public Optional<Book> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(books.get(id.trim()));
    }

    /**
     * Rules: the book must exist; it must be available; memberId must look like M014 (M and three digits).
     * The loan lasts LOAN_DAYS from today. Return the updated book.
     */
    public Book borrow(String bookId, String memberId, LocalDate today) {
        if (today == null) {
            throw new LibraryException("Borrow date is required.");
        }
        String cleanBookId = bookId == null ? "" : bookId.trim();
        if (cleanBookId.isEmpty()) {
            throw new LibraryException("Book ID cannot be empty.");
        }

        Book book = find(cleanBookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + cleanBookId));

        if (!book.isAvailable()) {
            throw new LibraryException("Book " + cleanBookId + " is already borrowed by " + book.getBorrowerId() + ".");
        }

        String cleanMemberId = memberId == null ? "" : memberId.trim();
        if (!isValidMemberId(cleanMemberId)) {
            throw new LibraryException("Invalid member ID \"" + cleanMemberId + "\". Use format M followed by 3 digits (e.g., M014).");
        }

        LocalDate dueDate = today.plusDays(LOAN_DAYS);
        book.markBorrowed(cleanMemberId, dueDate);
        return book;
    }

    /** Rules: the book must exist and must be borrowed. */
    public Book giveBack(String bookId) {
        String cleanBookId = bookId == null ? "" : bookId.trim();
        if (cleanBookId.isEmpty()) {
            throw new LibraryException("Book ID cannot be empty.");
        }

        Book book = find(cleanBookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + cleanBookId));

        if (book.isAvailable()) {
            throw new LibraryException("Book " + cleanBookId + " is not currently borrowed.");
        }

        book.markReturned();
        return book;
    }

    /** Books whose title or author contains the text, ignoring upper and lower case. */
    public List<Book> search(String text) {
        if (text == null || text.trim().isEmpty()) {
            return List.of();
        }

        String query = text.trim().toLowerCase(Locale.ROOT);
        List<Book> matches = new ArrayList<>();
        for (Book book : books.values()) {
            String title = book.getTitle().toLowerCase(Locale.ROOT);
            String author = book.getAuthor().toLowerCase(Locale.ROOT);
            if (title.contains(query) || author.contains(query)) {
                matches.add(book);
            }
        }
        return matches;
    }

    /** Borrowed books with a due date before today, sorted by earliest due date first. */
    public List<Book> overdue(LocalDate today) {
        List<Book> overdueBooks = new ArrayList<>();
        if (today == null) {
            return overdueBooks;
        }

        for (Book book : books.values()) {
            if (!book.isAvailable() && book.getDueDate() != null && book.getDueDate().isBefore(today)) {
                overdueBooks.add(book);
            }
        }
        overdueBooks.sort(Comparator.comparing(Book::getDueDate));
        return overdueBooks;
    }
}
