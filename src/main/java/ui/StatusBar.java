package ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import model.NotepadModel;
import java.nio.file.Path;

/**
 * StatusBar UI component.
 * Displays file path, autosave status, word count, character count, total lines, and caret position.
 */
public class StatusBar extends HBox {
    private final NotepadModel model;
    
    private final Label lblFileName;
    private final Label lblAutoSave;
    private final Label lblStats;
    private final Label lblCursorPos;

    public StatusBar(NotepadModel model) {
        this.model = model;
        
        this.getStyleClass().add("status-bar");
        this.setAlignment(Pos.CENTER_LEFT);
        
        lblFileName = new Label();
        lblFileName.getStyleClass().add("status-text");
        
        lblAutoSave = new Label();
        lblAutoSave.getStyleClass().add("status-text");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        lblStats = new Label();
        lblStats.getStyleClass().add("status-text");
        
        lblCursorPos = new Label();
        lblCursorPos.getStyleClass().add("status-text");
        
        this.getChildren().addAll(lblFileName, lblAutoSave, spacer, lblStats, lblCursorPos);
        
        // Listen and bind values
        setupBindings();
        updateAll();
    }
    
    private void setupBindings() {
        // Listeners
        model.currentFileProperty().addListener((obs, oldVal, newVal) -> updateFileLabel(newVal));
        model.autoSaveStatusProperty().addListener((obs, oldVal, newVal) -> updateAutoSaveLabel(newVal));
        
        model.wordCountProperty().addListener((obs, oldVal, newVal) -> updateStatsLabel());
        model.charCountProperty().addListener((obs, oldVal, newVal) -> updateStatsLabel());
        model.lineCountProperty().addListener((obs, oldVal, newVal) -> updateStatsLabel());
        
        model.cursorLineProperty().addListener((obs, oldVal, newVal) -> updateCursorLabel());
        model.cursorColumnProperty().addListener((obs, oldVal, newVal) -> updateCursorLabel());
    }
    
    private void updateAll() {
        updateFileLabel(model.getCurrentFile());
        updateAutoSaveLabel(model.autoSaveStatusProperty().get());
        updateStatsLabel();
        updateCursorLabel();
    }
    
    private void updateFileLabel(Path file) {
        if (file == null) {
            lblFileName.setText("📁 Untitled.txt");
        } else {
            lblFileName.setText("📁 " + file.getFileName().toString());
        }
    }
    
    private void updateAutoSaveLabel(String status) {
        lblAutoSave.setText(" |  Auto-Save: " + status);
    }
    
    private void updateStatsLabel() {
        int words = model.wordCountProperty().get();
        int chars = model.charCountProperty().get();
        int lines = model.lineCountProperty().get();
        
        lblStats.setText(String.format("Words: %d   Chars: %d   Lines: %d", words, chars, lines));
    }
    
    private void updateCursorLabel() {
        int ln = model.cursorLineProperty().get();
        int col = model.cursorColumnProperty().get();
        
        lblCursorPos.setText(String.format("Ln %d, Col %d", ln, col));
    }
}
