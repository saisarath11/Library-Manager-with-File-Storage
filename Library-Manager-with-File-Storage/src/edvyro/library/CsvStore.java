package edvyro.library;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and writes library-records CSV files. */
public final class CsvStore {
    public static final String HEADER = "book_id,title,author,category,year,status,borrower_id,due_date";
    private static final int EXPECTED_COLUMNS = 8;

    private CsvStore() {
    }

    /**
     * Load books. Never throws for bad data:
     *  - missing file: no books, one warning "File not found: <path>"
     *  - empty file or header only: no books, no warnings
     *  - blank lines: skipped quietly
     *  - a bad row (wrong number of columns, bad year, unknown status, bad date, borrowed without borrower or date):
     *    skipped, with a warning "Line N: <reason>" (N counts from 1, the header is line 1)
     *  - a duplicate book ID: keep the first, warn about the later one
     */
    public static LoadResult load(Path file) {
        List<Book> books = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (file == null || !Files.exists(file)) {
            warnings.add("File not found: " + file);
            return new LoadResult(books, warnings);
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            warnings.add("Could not read file: " + e.getMessage());
            return new LoadResult(books, warnings);
        }

        if (lines.isEmpty()) {
            return new LoadResult(books, warnings);
        }

        Set<String> seenIds = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }

            try {
                String[] columns = splitCsvLine(line);
                Book book = parseRow(columns);
                if (!seenIds.add(book.getId())) {
                    warnings.add("Line " + lineNumber + ": duplicate book ID \"" + book.getId() + "\"");
                    continue;
                }
                books.add(book);
            } catch (DateTimeParseException e) {
                warnings.add("Line " + lineNumber + ": invalid due date \"" + e.getParsedString() + "\"");
            } catch (IllegalArgumentException e) {
                warnings.add("Line " + lineNumber + ": " + e.getMessage());
            }
        }

        return new LoadResult(books, warnings);
    }

    /** Turn 8 columns into a Book or throw IllegalArgumentException / DateTimeParseException with a short reason. */
    static Book parseRow(String[] c) {
        if (c.length != EXPECTED_COLUMNS) {
            throw new IllegalArgumentException("expected " + EXPECTED_COLUMNS + " columns, found " + c.length);
        }

        String id = requireNonBlank(c[0], "book ID");
        String title = requireNonBlank(c[1], "title");
        String author = requireNonBlank(c[2], "author");
        String category = requireNonBlank(c[3], "category");
        String yearText = requireNonBlank(c[4], "year");

        int year;
        try {
            year = Integer.parseInt(yearText);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid year \"" + yearText + "\"");
        }

        String statusText = requireNonBlank(c[5], "status");
        Status status = Status.fromFile(statusText);
        String borrowerText = c[6].trim();
        String dueDateText = c[7].trim();

        String borrowerId = null;
        LocalDate dueDate = null;

        if (status == Status.AVAILABLE) {
            if (!borrowerText.isEmpty() || !dueDateText.isEmpty()) {
                throw new IllegalArgumentException("available book must not have borrower ID or due date");
            }
        } else {
            if (borrowerText.isEmpty()) {
                throw new IllegalArgumentException("borrowed book is missing borrower ID");
            }
            if (!Library.isValidMemberId(borrowerText)) {
                throw new IllegalArgumentException("invalid borrower ID \"" + borrowerText + "\" (expected format like M014)");
            }
            if (dueDateText.isEmpty()) {
                throw new IllegalArgumentException("borrowed book is missing due date");
            }
            borrowerId = borrowerText;
            dueDate = LocalDate.parse(dueDateText);
        }

        return new Book(id, title, author, category, year, status, borrowerId, dueDate);
    }

    /**
     * Write the header and one line per book. Write to a temporary file first, then move it into place,
     * so a failure halfway never corrupts the original file.
     */
    public static void save(Path file, Collection<Book> books) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Book book : books) {
            String borrower = book.getBorrowerId() == null ? "" : book.getBorrowerId();
            String dueDate = book.getDueDate() == null ? "" : book.getDueDate().toString();
            lines.add(String.join(",",
                    escapeCsv(book.getId()),
                    escapeCsv(book.getTitle()),
                    escapeCsv(book.getAuthor()),
                    escapeCsv(book.getCategory()),
                    String.valueOf(book.getYear()),
                    escapeCsv(book.getStatus().toFile()),
                    escapeCsv(borrower),
                    escapeCsv(dueDate)
            ));
        }

        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("missing " + fieldName);
        }
        return trimmed;
    }

    /** Splits a CSV line while preserving empty trailing columns and supporting quoted values. */
    private static String[] splitCsvLine(String line) {
        if (line.indexOf('"') < 0) {
            return line.split(",", -1);
        }

        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }

        if (inQuotes) {
            throw new IllegalArgumentException("unclosed quote in CSV row");
        }

        fields.add(current.toString());
        return fields.toArray(String[]::new);
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
