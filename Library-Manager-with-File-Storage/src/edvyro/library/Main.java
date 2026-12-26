package edvyro.library;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class Main {
    private static final String DEFAULT_DATA_FILE = "data/library-records-sample.csv";

    public static void main(String[] args) {
        String rawPath = args.length > 0 ? args[0] : DEFAULT_DATA_FILE;
        try {
            Path file = Path.of(rawPath);
            new LibraryApp(file).run();
        } catch (InvalidPathException e) {
            System.out.println("Invalid file path \"" + rawPath + "\": " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("Unable to start the Library Management System: " + e.getMessage());
        }
    }
}
