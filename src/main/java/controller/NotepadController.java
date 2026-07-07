package controller;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.stage.Stage;
import model.NotepadModel;
import service.AutoSaveService;
import service.FileService;
import ui.EditorArea;
import ui.FileDrawer;
import ui.StatusBar;
import ui.CustomTitleBar;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Optional;

/**
 * Controller class managing the interactions between Model, View components, and Services.
 * Implements core action handlers, shortcuts, and application lifecycle events.
 */
public class NotepadController {
    private final Stage stage;
    private final NotepadModel model;
    private final FileService fileService;
    private final AutoSaveService autoSaveService;
    
    private CustomTitleBar titleBar;
    private FileDrawer fileDrawer;
    private EditorArea editorArea;
    private StatusBar statusBar;
    
    private FileTime currentFileLastModified;

    public NotepadController(Stage stage, NotepadModel model) {
        this.stage = stage;
        this.model = model;
        this.fileService = new FileService();
        
        // Initialize AutoSave
        this.autoSaveService = new AutoSaveService(model, fileService, () -> editorArea.getTextArea().getText());
        
        // Load recent files on startup
        model.getRecentFiles().addAll(fileService.loadRecentFiles());
        
        // Refresh note files list
        refreshNotesList();
    }

    public void setViews(CustomTitleBar titleBar, FileDrawer fileDrawer, EditorArea editorArea, StatusBar statusBar) {
        this.titleBar = titleBar;
        this.fileDrawer = fileDrawer;
        this.editorArea = editorArea;
        this.statusBar = statusBar;
        
        // Setup listeners dependent on views
        setupFileDragListener();
        setupFocusListener();
        
        // Start auto save service
        this.autoSaveService.start();
        
        // If there were recent files, open the last one
        if (!model.getRecentFiles().isEmpty()) {
            openNoteFile(model.getRecentFiles().get(0));
        } else {
            // Or create/open Untitled
            handleNewNote();
        }
    }

    public void toggleDrawer() {
        if (fileDrawer != null) {
            fileDrawer.toggle();
        }
    }

    public void openDrawer() {
        if (fileDrawer != null) {
            fileDrawer.open();
        }
    }

    public void filterNotes(String query) {
        if (fileDrawer != null) {
            fileDrawer.filterNotes(query);
        }
    }

    private void setupFileDragListener() {
        // Handled in EditorArea, which fires a callback to controller
    }

    private void setupFocusListener() {
        stage.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused) {
                checkForExternalChanges();
            }
        });
    }

    /**
     * Refreshes the notes list in the model by reading the Downloads/Notes directory.
     */
    public void refreshNotesList() {
        try {
            model.getAllNotes().setAll(fileService.listNotes());
        } catch (IOException e) {
            System.err.println("Could not refresh notes list: " + e.getMessage());
        }
    }

    /**
     * Creates a new Untitled.txt note, registers it in model, and opens it.
     */
    public void handleNewNote() {
        if (!confirmCloseCurrent()) return;
        
        try {
            Path newNote = fileService.createUntitledNote();
            refreshNotesList();
            openNoteFile(newNote);
        } catch (IOException e) {
            showError("Could not create new note: " + e.getMessage());
        }
    }

    /**
     * Opens a selected file into the editor.
     */
    public void openNoteFile(Path file) {
        if (file == null || !Files.exists(file)) return;
        if (file.equals(model.getCurrentFile())) return;
        
        if (!confirmCloseCurrent()) return;
        
        try {
            String content = fileService.readFile(file);
            editorArea.getTextArea().setText(content);
            
            model.setCurrentFile(file);
            model.setLastSavedContent(content);
            model.setHasUnsavedChanges(false);
            
            // Record last modified time
            currentFileLastModified = Files.getLastModifiedTime(file);
            
            // Add to recent files and save history
            model.addRecentFile(file);
            fileService.saveRecentFiles(model.getRecentFiles());
            
            // Focus editor
            Platform.runLater(() -> editorArea.getTextArea().requestFocus());
        } catch (IOException e) {
            showError("Could not read note: " + e.getMessage());
        }
    }

    /**
     * Checks if the active file has been changed externally on disk.
     */
    private void checkForExternalChanges() {
        Path file = model.getCurrentFile();
        if (file == null || !Files.exists(file) || currentFileLastModified == null) return;
        
        try {
            FileTime lastMod = Files.getLastModifiedTime(file);
            if (lastMod.compareTo(currentFileLastModified) > 0) {
                // Disk file is newer
                currentFileLastModified = lastMod;
                
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("File Changed Externally");
                alert.setHeaderText("The file has been modified on disk.");
                alert.setContentText("Do you want to reload it? Unsaved edits in the editor will be lost.");
                
                alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
                
                Optional<ButtonType> res = alert.showAndWait();
                if (res.isPresent() && res.get() == ButtonType.OK) {
                    String content = fileService.readFile(file);
                    editorArea.getTextArea().setText(content);
                    model.setLastSavedContent(content);
                    model.setHasUnsavedChanges(false);
                } else {
                    // Update our timestamp to match disk so we don't prompt repeatedly
                    currentFileLastModified = lastMod;
                    model.setHasUnsavedChanges(true); // mark as dirty relative to new disk state
                }
            }
        } catch (IOException e) {
            System.err.println("Could not check external file change: " + e.getMessage());
        }
    }

    /**
     * Performs a standard Save (Ctrl + S) operation.
     */
    public boolean handleSave() {
        Path file = model.getCurrentFile();
        if (file == null) {
            return handleSaveAs();
        }
        
        try {
            String content = editorArea.getTextArea().getText();
            fileService.writeFile(file, content);
            model.setLastSavedContent(content);
            model.setHasUnsavedChanges(false);
            currentFileLastModified = Files.getLastModifiedTime(file);
            model.setAutoSaveStatus("Saved");
            refreshNotesList();
            return true;
        } catch (IOException e) {
            showError("Could not save note: " + e.getMessage());
            return false;
        }
    }

    /**
     * Performs a Save As (Ctrl + Shift + S) operation.
     */
    public boolean handleSaveAs() {
        TextInputDialog dialog = new TextInputDialog(
                model.getCurrentFile() == null ? "Untitled.txt" : model.getCurrentFile().getFileName().toString()
        );
        dialog.setTitle("Save As");
        dialog.setHeaderText("Save note inside Downloads/Notes:");
        dialog.setContentText("Filename:");
        
        dialog.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
        dialog.getDialogPane().getStyleClass().add("overlay-dialog");
        
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            String fileName = result.get().trim();
            if (!fileName.toLowerCase().endsWith(".txt")) {
                fileName += ".txt";
            }
            
            Path target = fileService.getNotesDir().resolve(fileName);
            if (Files.exists(target)) {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Confirm Overwrite");
                alert.setHeaderText("File already exists!");
                alert.setContentText("Do you want to overwrite " + fileName + "?");
                alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
                
                Optional<ButtonType> overwrite = alert.showAndWait();
                if (overwrite.isEmpty() || overwrite.get() != ButtonType.OK) {
                    return false;
                }
            }
            
            try {
                String content = editorArea.getTextArea().getText();
                fileService.writeFile(target, content);
                
                model.setCurrentFile(target);
                model.setLastSavedContent(content);
                model.setHasUnsavedChanges(false);
                currentFileLastModified = Files.getLastModifiedTime(target);
                model.addRecentFile(target);
                fileService.saveRecentFiles(model.getRecentFiles());
                refreshNotesList();
                return true;
            } catch (IOException e) {
                showError("Could not save note: " + e.getMessage());
            }
        }
        return false;
    }

    /**
     * Deletes a note from disk.
     */
    public void handleDeleteNote(Path file) {
        try {
            fileService.deleteNote(file);
            model.getAllNotes().remove(file);
            model.getRecentFiles().remove(file);
            fileService.saveRecentFiles(model.getRecentFiles());
            
            // If deleted file is currently open
            if (file.equals(model.getCurrentFile())) {
                editorArea.getTextArea().clear();
                model.setCurrentFile(null);
                model.setLastSavedContent("");
                model.setHasUnsavedChanges(false);
                currentFileLastModified = null;
            }
            refreshNotesList();
        } catch (IOException e) {
            showError("Could not delete file: " + e.getMessage());
        }
    }

    /**
     * Renames a note file.
     */
    public void handleRenameNote(Path file, String newName) {
        try {
            Path target = fileService.renameNote(file, newName);
            refreshNotesList();
            
            // If renamed file is currently open, update references
            if (file.equals(model.getCurrentFile())) {
                model.setCurrentFile(target);
                currentFileLastModified = Files.getLastModifiedTime(target);
            }
            
            // Update recent history
            int index = model.getRecentFiles().indexOf(file);
            if (index != -1) {
                model.getRecentFiles().set(index, target);
                fileService.saveRecentFiles(model.getRecentFiles());
            }
        } catch (IOException e) {
            showError("Could not rename note: " + e.getMessage());
        }
    }

    /**
     * Confirms whether to save unsaved changes before performing closing actions.
     * Returns true if operation can proceed, false if cancelled.
     */
    public boolean confirmCloseCurrent() {
        if (!model.hasUnsavedChanges()) {
            return true;
        }
        
        String fileName = model.getCurrentFile() == null ? "Untitled.txt" : model.getCurrentFile().getFileName().toString();
        
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Unsaved Changes");
        alert.setHeaderText("Do you want to save changes to " + fileName + "?");
        alert.setContentText("Your unsaved progress will be lost.");
        
        ButtonType btnSave = new ButtonType("Save");
        ButtonType btnDiscard = new ButtonType("Don't Save");
        ButtonType btnCancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        
        alert.getButtonTypes().setAll(btnSave, btnDiscard, btnCancel);
        alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
        alert.getDialogPane().getStyleClass().add("overlay-dialog");
        
        Optional<ButtonType> choice = alert.showAndWait();
        if (choice.isPresent()) {
            if (choice.get() == btnSave) {
                return handleSave();
            } else return choice.get() == btnDiscard;
        }
        return false;
    }

    /**
     * Shut down auto-save thread pools on close.
     */
    public void shutdown() {
        autoSaveService.stop();
    }

    /**
     * Toggles between light and dark themes.
     */
    public void toggleTheme() {
        Scene scene = stage.getScene();
        if (scene == null) return;
        
        // Find main pane
        Parent root = scene.getRoot();
        if (root != null) {
            if (model.getThemeMode().equals("light")) {
                model.setThemeMode("dark");
                root.getStyleClass().add("dark-theme");
            } else {
                model.setThemeMode("light");
                root.getStyleClass().remove("dark-theme");
            }
        }
    }

    /**
     * Registers all keyboard shortcuts for the application.
     */
    public void registerShortcuts(Scene scene) {
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN), this::handleNewNote);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN), () -> fileDrawer.toggle());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), () -> handleSave());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN), () -> handleSaveAs());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.CONTROL_DOWN), () -> editorArea.showFindReplaceDialog());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.H, KeyCombination.CONTROL_DOWN), () -> editorArea.showFindReplaceDialog());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.D, KeyCombination.CONTROL_DOWN), this::duplicateLine);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.SLASH, KeyCombination.CONTROL_DOWN), this::toggleComment);
        
        // Font size zooms
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.EQUALS, KeyCombination.CONTROL_DOWN), () -> editorArea.zoomIn());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.MINUS, KeyCombination.CONTROL_DOWN), () -> editorArea.zoomOut());
        
        // Fullscreen toggle
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F11), () -> stage.setFullScreen(!stage.isFullScreen()));
        
        // Go to line
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.G, KeyCombination.CONTROL_DOWN), this::goToFileLine);
    }

    /**
     * Duplicates the current line under the cursor.
     */
    public void duplicateLine() {
        TextArea ta = editorArea.getTextArea();
        String text = ta.getText();
        int caret = ta.getCaretPosition();
        if (text == null || text.isEmpty()) return;
        
        int start = caret;
        while (start > 0 && text.charAt(start - 1) != '\n') {
            start--;
        }
        
        int end = caret;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        
        String line = text.substring(start, end);
        ta.insertText(end, "\n" + line);
        ta.positionCaret(end + 1 + line.length());
    }

    /**
     * Comments or uncomments the current line.
     */
    public void toggleComment() {
        TextArea ta = editorArea.getTextArea();
        String text = ta.getText();
        int caret = ta.getCaretPosition();
        if (text == null) text = "";
        
        int start = caret;
        while (start > 0 && text.charAt(start - 1) != '\n') {
            start--;
        }
        
        int end = caret;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        
        String line = text.substring(start, end);
        String newLine;
        if (line.trim().startsWith("//")) {
            int commentIndex = line.indexOf("//");
            if (commentIndex != -1) {
                if (commentIndex + 2 < line.length() && line.charAt(commentIndex + 2) == ' ') {
                    newLine = line.substring(0, commentIndex) + line.substring(commentIndex + 3);
                } else {
                    newLine = line.substring(0, commentIndex) + line.substring(commentIndex + 2);
                }
            } else {
                newLine = line;
            }
        } else {
            newLine = "// " + line;
        }
        
        ta.replaceText(start, end, newLine);
        ta.positionCaret(start + newLine.length());
    }

    /**
     * Dialog prompting user to jump to a specific line number.
     */
    public void goToFileLine() {
        TextInputDialog dialog = new TextInputDialog("1");
        dialog.setTitle("Go To Line");
        dialog.setHeaderText("Go To Line");
        dialog.setContentText("Line number (1 - " + model.lineCountProperty().get() + "):");
        if (stage.getScene() != null) {
            dialog.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
            dialog.getDialogPane().getStyleClass().add("overlay-dialog");
        }
        
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            try {
                int targetLine = Integer.parseInt(result.get().trim());
                goToLine(targetLine);
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
        }
    }

    private void goToLine(int lineNum) {
        if (lineNum < 1) lineNum = 1;
        TextArea ta = editorArea.getTextArea();
        String text = ta.getText();
        if (text == null) text = "";
        
        int currentLine = 1;
        int index = 0;
        while (currentLine < lineNum && index < text.length()) {
            if (text.charAt(index) == '\n') {
                currentLine++;
            }
            index++;
        }
        
        ta.selectRange(index, index);
        ta.requestFocus();
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        if (stage.getScene() != null) {
            alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
        }
        alert.showAndWait();
    }
}
