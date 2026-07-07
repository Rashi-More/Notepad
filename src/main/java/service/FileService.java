package service;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Service class handling all file operations using Java NIO.
 */
public class FileService {
    private final Path notesDir;
    private static final String RECENT_FILES_TXT = "recent_history.txt";

    public FileService() {
        String userHome = System.getProperty("user.home");
        this.notesDir = Paths.get(userHome, "Downloads", "Notes");
        ensureNotesDirectoryExists();
    }

    /**
     * Ensures the Downloads/Notes directory exists.
     */
    public final void ensureNotesDirectoryExists() {
        try {
            if (!Files.exists(notesDir)) {
                Files.createDirectories(notesDir);
            }
        } catch (IOException e) {
            System.err.println("Failed to create notes directory: " + e.getMessage());
        }
    }

    public Path getNotesDir() {
        return notesDir;
    }

    /**
     * Lists all .txt files inside Downloads/Notes/, excluding settings/utility files.
     */
    public List<Path> listNotes() throws IOException {
        ensureNotesDirectoryExists();
        try (Stream<Path> stream = Files.list(notesDir)) {
            return stream
                    .filter(path -> !Files.isDirectory(path))
                    .filter(path -> path.toString().toLowerCase().endsWith(".txt"))
                    .filter(path -> !path.getFileName().toString().equals(RECENT_FILES_TXT))
                    .sorted((p1, p2) -> {
                        try {
                            return Files.getLastModifiedTime(p2).compareTo(Files.getLastModifiedTime(p1));
                        } catch (IOException e) {
                            return p2.getFileName().compareTo(p1.getFileName());
                        }
                    })
                    .collect(Collectors.toList());
        }
    }

    /**
     * Reads the content of a text file using NIO.
     */
    public String readFile(Path path) throws IOException {
        return Files.readString(path);
    }

    /**
     * Writes content to a text file using NIO.
     */
    public void writeFile(Path path, String content) throws IOException {
        Files.writeString(path, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    /**
     * Creates a new 'Untitled.txt' or 'Untitled (N).txt' note.
     */
    public Path createUntitledNote() throws IOException {
        ensureNotesDirectoryExists();
        Path file = notesDir.resolve("Untitled.txt");
        int counter = 1;
        while (Files.exists(file)) {
            counter++;
            file = notesDir.resolve("Untitled (" + counter + ").txt");
        }
        Files.writeString(file, "", StandardOpenOption.CREATE_NEW);
        return file;
    }

    /**
     * Renames a file inside the notes directory.
     */
    public Path renameNote(Path source, String newName) throws IOException {
        if (!newName.toLowerCase().endsWith(".txt")) {
            newName += ".txt";
        }
        Path target = notesDir.resolve(newName);
        if (Files.exists(target)) {
            throw new FileAlreadyExistsException("A note named '" + newName + "' already exists!");
        }
        return Files.move(source, target);
    }

    /**
     * Deletes a note.
     */
    public void deleteNote(Path path) throws IOException {
        Files.deleteIfExists(path);
    }

    /**
     * Persists recent files path string list to recent_history.txt.
     */
    public void saveRecentFiles(List<Path> files) {
        try {
            Path recentFile = notesDir.resolve(RECENT_FILES_TXT);
            List<String> paths = files.stream()
                    .map(Path::toAbsolutePath)
                    .map(Path::toString)
                    .collect(Collectors.toList());
            Files.write(recentFile, paths, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not save recent files list: " + e.getMessage());
        }
    }

    /**
     * Loads recent files list from recent_history.txt.
     */
    public List<Path> loadRecentFiles() {
        List<Path> recent = new ArrayList<>();
        Path recentFile = notesDir.resolve(RECENT_FILES_TXT);
        if (Files.exists(recentFile)) {
            try {
                List<String> lines = Files.readAllLines(recentFile);
                for (String line : lines) {
                    Path p = Paths.get(line);
                    if (Files.exists(p)) {
                        recent.add(p);
                    }
                }
            } catch (IOException e) {
                System.err.println("Could not load recent files list: " + e.getMessage());
            }
        }
        return recent;
    }
}
