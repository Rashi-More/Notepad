package model;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class representing the state of the Notepad Application.
 * Follows MVC principles to store properties that views can bind to.
 */
public class NotepadModel {
    private final ObjectProperty<Path> currentFile = new SimpleObjectProperty<>(null);
    private final BooleanProperty hasUnsavedChanges = new SimpleBooleanProperty(false);
    
    // Status metrics
    private final IntegerProperty wordCount = new SimpleIntegerProperty(0);
    private final IntegerProperty charCount = new SimpleIntegerProperty(0);
    private final IntegerProperty lineCount = new SimpleIntegerProperty(1);
    private final IntegerProperty cursorLine = new SimpleIntegerProperty(1);
    private final IntegerProperty cursorColumn = new SimpleIntegerProperty(1);
    
    // Settings and preferences
    private final StringProperty fontFamily = new SimpleStringProperty("JetBrains Mono");
    private final DoubleProperty fontSize = new SimpleDoubleProperty(14.0);
    private final BooleanProperty wordWrap = new SimpleBooleanProperty(true);
    private final BooleanProperty alwaysOnTop = new SimpleBooleanProperty(false);
    private final StringProperty themeMode = new SimpleStringProperty("light"); // "light" or "dark"
    private final BooleanProperty autoSaveEnabled = new SimpleBooleanProperty(true);
    private final StringProperty autoSaveStatus = new SimpleStringProperty("Idle");
    
    // Document list and history
    private final ObservableList<Path> allNotes = FXCollections.observableArrayList();
    private final ObservableList<Path> recentFiles = FXCollections.observableArrayList();
    
    private String lastSavedContent = "";

    public NotepadModel() {
        // Constructor
    }

    // Getters and Setters for Properties

    public ObjectProperty<Path> currentFileProperty() {
        return currentFile;
    }

    public Path getCurrentFile() {
        return currentFile.get();
    }

    public void setCurrentFile(Path file) {
        this.currentFile.set(file);
    }

    public BooleanProperty hasUnsavedChangesProperty() {
        return hasUnsavedChanges;
    }

    public boolean hasUnsavedChanges() {
        return hasUnsavedChanges.get();
    }

    public void setHasUnsavedChanges(boolean unsaved) {
        this.hasUnsavedChanges.set(unsaved);
    }

    public IntegerProperty wordCountProperty() {
        return wordCount;
    }

    public void setWordCount(int count) {
        this.wordCount.set(count);
    }

    public IntegerProperty charCountProperty() {
        return charCount;
    }

    public void setCharCount(int count) {
        this.charCount.set(count);
    }

    public IntegerProperty lineCountProperty() {
        return lineCount;
    }

    public void setLineCount(int count) {
        this.lineCount.set(count);
    }

    public IntegerProperty cursorLineProperty() {
        return cursorLine;
    }

    public void setCursorLine(int line) {
        this.cursorLine.set(line);
    }

    public IntegerProperty cursorColumnProperty() {
        return cursorColumn;
    }

    public void setCursorColumn(int col) {
        this.cursorColumn.set(col);
    }

    public StringProperty fontFamilyProperty() {
        return fontFamily;
    }

    public String getFontFamily() {
        return fontFamily.get();
    }

    public void setFontFamily(String family) {
        this.fontFamily.set(family);
    }

    public DoubleProperty fontSizeProperty() {
        return fontSize;
    }

    public double getFontSize() {
        return fontSize.get();
    }

    public void setFontSize(double size) {
        this.fontSize.set(size);
    }

    public BooleanProperty wordWrapProperty() {
        return wordWrap;
    }

    public boolean isWordWrap() {
        return wordWrap.get();
    }

    public void setWordWrap(boolean wrap) {
        this.wordWrap.set(wrap);
    }

    public BooleanProperty alwaysOnTopProperty() {
        return alwaysOnTop;
    }

    public boolean isAlwaysOnTop() {
        return alwaysOnTop.get();
    }

    public void setAlwaysOnTop(boolean top) {
        this.alwaysOnTop.set(top);
    }

    public StringProperty themeModeProperty() {
        return themeMode;
    }

    public String getThemeMode() {
        return themeMode.get();
    }

    public void setThemeMode(String theme) {
        this.themeMode.set(theme);
    }

    public BooleanProperty autoSaveEnabledProperty() {
        return autoSaveEnabled;
    }

    public StringProperty autoSaveStatusProperty() {
        return autoSaveStatus;
    }

    public void setAutoSaveStatus(String status) {
        this.autoSaveStatus.set(status);
    }

    public ObservableList<Path> getAllNotes() {
        return allNotes;
    }

    public ObservableList<Path> getRecentFiles() {
        return recentFiles;
    }

    public String getLastSavedContent() {
        return lastSavedContent;
    }

    public void setLastSavedContent(String content) {
        this.lastSavedContent = content;
    }

    /**
     * Adds a file to the recent files list (maintains a max limit of 10).
     */
    public void addRecentFile(Path file) {
        if (file == null) return;
        recentFiles.remove(file); // remove if exists to push to front
        recentFiles.add(0, file);
        if (recentFiles.size() > 10) {
            recentFiles.remove(10);
        }
    }
}
