# Library Manager with File Storage

## 1. Project Overview

A console-based **Library Management System** built in Java that loads book records from CSV files, manages borrowing and returning with 14-day due dates, supports case-insensitive searching and sorted overdue reporting, and persists changes safely using temporary-file replacement.

## 2. Internship and Technology Details

- **Program:** Edvyro Java Development Internship – Task 3
- **Language:** Java 17 or newer (tested on OpenJDK 25.0.3)
- **Storage:** CSV files via `java.nio.file`
- **Collections:** `ArrayList`, `LinkedHashMap`, `HashSet`
- **Date Handling:** `java.time.LocalDate`
- **Dependencies:** None (standard library only)

## 3. Features

- Display all library books in a formatted table.
- Search books by title or author (case-insensitive, partial matching).
- Borrow an available book with member ID validation (`M014` format) and a 14-day due date.
- Return a borrowed book and clear its borrower ID and due date.
- View overdue books (borrowed books due before today), sorted by earliest due date first.
- Display a library summary (total, available, borrowed, overdue, and unsaved changes status).
- Save records safely to CSV without corrupting the original file.
- Prompt before exiting when unsaved changes exist.
- Resilient CSV loading that skips blank lines quietly, skips malformed rows with line-numbered warnings, and keeps valid records.

## 4. Project Structure

```text
edvyro-java-development-task-2/
├── src/
│   └── edvyro/
│       └── library/
│           ├── Book.java
│           ├── Status.java
│           ├── LoadResult.java
│           ├── LibraryException.java
│           ├── Library.java
│           ├── CsvStore.java
│           ├── LibraryApp.java
│           ├── Main.java
│           └── SelfCheck.java
├── data/
│   ├── library-records-sample.csv
│   ├── library-records-test.csv
│   └── README.md
├── .gitignore
├── README.md
├── README_template.md
├── rules.md
└── START-HERE.html
```

## 5. Requirements

- Java 17 or newer (`java -version` and `javac -version`)
- No external libraries or build tools required

## 6. Installation and Setup

1. Extract or clone the project folder.
2. Open a terminal inside the project root directory.
3. Verify your Java version:
   ```bash
   java -version
   javac -version
   ```

## 7. Compilation Instructions

```bash
javac -d out src/edvyro/library/*.java
```

## 8. How to Run

Run with the default sample dataset (`data/library-records-sample.csv`):

```bash
java -cp out edvyro.library.Main data/library-records-sample.csv
```

Or omit the argument to use the default path:

```bash
java -cp out edvyro.library.Main
```

Run with the malformed-row test dataset:

```bash
java -cp out edvyro.library.Main data/library-records-test.csv
```

## 9. How to Run SelfCheck

```bash
java -cp out edvyro.library.SelfCheck
```

## 10. CSV File Format

Expected header and column order:

```csv
book_id,title,author,category,year,status,borrower_id,due_date
```

- **Available book example:** `B001,The Pragmatic Programmer,Andrew Hunt and David Thomas,Software,1999,available,,`
- **Borrowed book example:** `B002,Clean Code,Robert C Martin,Software,2008,borrowed,M014,2026-09-05`

## 11. Data Validation and Error Handling

During CSV loading (`CsvStore.load`):
- If the file does not exist, returns an empty book list with warning `File not found: <path>`.
- Blank lines are skipped quietly without warnings.
- Every non-blank data row must have exactly 8 columns (empty trailing fields preserved).
- `book_id`, `title`, `author`, and `category` must not be blank.
- `year` must be a valid integer.
- `status` must be `available` or `borrowed` (case-insensitive).
- Available books must have empty `borrower_id` and `due_date`.
- Borrowed books must have a valid `borrower_id` (`M` followed by 3 digits) and a valid ISO date (`YYYY-MM-DD`).
- Duplicate `book_id` entries keep the first valid occurrence and emit a warning with the line number.
- Invalid rows never stop valid rows from loading; each issue is reported as `Line N: <reason>`.

During console interaction (`LibraryApp`):
- Invalid menu choices, empty inputs, missing books, invalid member IDs, and invalid state transitions display clear error messages without crashing or printing stack traces.

## 12. Borrowing and Returning Rules

- **Borrowing:** The book must exist and have status `available`; the member ID must match `M` followed by 3 digits (e.g., `M014`); the due date is set to `today + 14 days`.
- **Returning:** The book must exist and have status `borrowed`; status becomes `available` and both `borrowerId` and `dueDate` are cleared to `null`.
- All date-sensitive business methods in `Library` accept `LocalDate today` as a parameter instead of hardcoding `LocalDate.now()`.

## 13. File Storage and Safe Saving

`CsvStore.save` writes records using the exact original header and column order, escaping fields that contain commas, quotes, or newlines:
1. Writes all lines to a sibling temporary file (`<filename>.tmp`).
2. Moves the temporary file into place using `ATOMIC_MOVE` with `REPLACE_EXISTING` (falling back to `REPLACE_EXISTING` if atomic move is unsupported).
3. Deletes the temporary file if an error occurs before replacement, protecting the existing file from partial writes.

## 14. Sample Console Output

### Loading `data/library-records-test.csv`

```text
Warning: Line 10: invalid due date "2026-13-40"
Warning: Line 12: duplicate book ID "B003"
Warning: Line 18: expected 8 columns, found 3
Warning: Line 21: unknown status "lost"
Warning: Line 23: borrowed book is missing borrower ID
Warning: Line 25: invalid year "abcd"
Loaded 19 books from data\library-records-test.csv
```

### Interactive Session (`data/library-records-sample.csv`)

```text
Loaded 6 books from data\library-records-sample.csv

========================================
       LIBRARY MANAGEMENT SYSTEM
========================================

1. Display All Books
2. Search Books by Title or Author
3. Borrow a Book
4. Return a Book
5. View Overdue Books
6. Display Library Summary
7. Save Library Records
8. Exit

========================================
Choose an option (1-8): 1
ID     Title                            Author                         Category          Year  Status     Borrower  Due Date
------------------------------------------------------------------------------------------------------------------------------
B001   The Pragmatic Programmer         Andrew Hunt and David Thomas   Software          1999  available  -         -
B002   Clean Code                       Robert C Martin                Software          2008  borrowed   M014      2026-09-05
B003   Introduction to Algorithms       Thomas H Cormen et al          Computer Science  2022  available  -         -
B004   The Design of Everyday Things    Don Norman                     Design            2013  borrowed   M022      2026-08-29
B005   Deep Work                        Cal Newport                    Productivity      2016  available  -         -
B006   Computer Networks                Andrew S Tanenbaum and Dav...  Networking        2021  available  -         -

Choose an option (1-8): 2
Enter title or author to search: clean
Found 1 matching book(s):
ID     Title                            Author                         Category          Year  Status     Borrower  Due Date
------------------------------------------------------------------------------------------------------------------------------
B002   Clean Code                       Robert C Martin                Software          2008  borrowed   M014      2026-09-05

Choose an option (1-8): 3
Enter Book ID: B001
Enter Member ID (e.g., M014): M101
Success: Borrowed "The Pragmatic Programmer" to M101. Due date: 2027-01-09

Choose an option (1-8): 3
Enter Book ID: B001
Enter Member ID (e.g., M014): M102
Error: Book B001 is already borrowed by M101.

Choose an option (1-8): 3
Enter Book ID: B003
Enter Member ID (e.g., M014): 99
Error: Invalid member ID "99". Use format M followed by 3 digits (e.g., M014).

Choose an option (1-8): 4
Enter Book ID: B002
Success: Returned "Clean Code". It is now available.

Choose an option (1-8): 4
Enter Book ID: B002
Error: Book B002 is not currently borrowed.

Choose an option (1-8): 5
Overdue books as of 2026-12-26 (earliest due date first):
ID     Title                            Author                         Category          Year  Status     Borrower  Due Date
------------------------------------------------------------------------------------------------------------------------------
B004   The Design of Everyday Things    Don Norman                     Design            2013  borrowed   M022      2026-08-29

Choose an option (1-8): 6
Library Summary (as of 2026-12-26):
- Total books     : 6
- Available books : 4
- Borrowed books  : 2
- Overdue books   : 1
- Unsaved changes : Yes

Choose an option (1-8): 8
You have unsaved changes. Save before exiting? (y/n/c to cancel): n
Exiting without saving changes. Goodbye!
```

## 15. Design Explanation

- `Book.java` – Represents a single book record with availability helpers and package-private state-transition methods.
- `Status.java` – Enum defining `AVAILABLE` and `BORROWED` with CSV conversion and validation.
- `LoadResult.java` – Java record holding successfully loaded books alongside warning messages.
- `LibraryException.java` – Unchecked custom exception for business-rule violations with user-friendly messages.
- `Library.java` – Core library business logic for borrowing, returning, searching, member ID validation, and overdue reporting.
- `CsvStore.java` – CSV loading with row-level validation and safe temporary-file saving with atomic move fallback.
- `LibraryApp.java` – Interactive console menu, formatted tables, input handling, and unsaved-changes tracking.
- `Main.java` – Application entry point that reads the optional file path argument and starts the console app safely.
- `SelfCheck.java` – Provided 14-check verification suite testing loading, borrowing, returning, searching, overdue filtering, and save/reload round-tripping.

## 16. Testing Results

### `SelfCheck` Output

```text
PASS  sample file: 6 books, no warnings
PASS  B002 is borrowed by M014, due 2026-09-05
PASS  test file: 19 good books and 6 warnings
PASS  duplicate B003 keeps the first title
PASS  missing file: no books, one warning
PASS  borrow B001 today: due 2026-12-21
PASS  borrowing B001 again is refused
PASS  bad member ID is refused
PASS  unknown book is refused
PASS  returning an available book is refused
PASS  returning B002 makes it available
PASS  search ignores case
PASS  overdue on 2026-12-07 is B004 only (B002 was returned)
PASS  save then load gives the same books

14 passed, 0 failed
```

### Additional Verified Scenarios

- `data/library-records-test.csv` loads 19 valid books, skips the blank line on line 15 quietly, and reports all 6 bad rows on lines 10, 12, 18, 21, 23, and 25.
- Missing file startup (`data/does-not-exist.csv`) prints a warning and starts cleanly with 0 books.
- Overdue report sorts `B004` (`2026-08-29`) before `B002` (`2026-09-05`).
- Save-and-restart persistence verified on a temporary copy of `data/library-records-sample.csv` (borrowing `B005` for `M205`, saving, restarting, and confirming `B005` remains borrowed with due date `2027-01-09`).
- Unsaved-changes exit prompt verified when exiting after modifying records.

## 17. Future Improvements

- Add interactive commands to add or remove books and register members.
- Store loan history and return timestamps in a separate CSV log.
- Add configurable loan durations and late-fee calculations.
- Add unit tests with JUnit for CI automation.

## 18. Author

Built by Sarath G for Edvyro Java Development Internship – Task 3 submission.
