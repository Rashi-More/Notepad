package ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import model.NotepadModel;

/**
 * Custom Title Bar UI component.
 * Features: Pastel pink background, window drag handler, minimize, maximize, and close buttons.
 */
public class CustomTitleBar extends HBox {
    private final Stage stage;
    private final NotepadModel model;
    
    private double xOffset = 0;
    private double yOffset = 0;
    
    private final Label titleLabel;
    private final Button btnMin;
    private final Button btnMax;
    private final Button btnClose;

    public CustomTitleBar(Stage stage, NotepadModel model, Runnable onCloseAction) {
        this.stage = stage;
        this.model = model;
        
        this.getStyleClass().add("title-bar");
        
        // App Logo Icon (cute pastel emoji)
        Label logoLabel = new Label("📒");
        logoLabel.getStyleClass().add("app-logo");
        
        // Window Title Label
        titleLabel = new Label();
        titleLabel.getStyleClass().add("title-text");
        updateTitle();
        
        // Bind title label updates to current file and unsaved changes properties
        model.currentFileProperty().addListener((obs, oldVal, newVal) -> updateTitle());
        model.hasUnsavedChangesProperty().addListener((obs, oldVal, newVal) -> updateTitle());
        
        // Spacer to push buttons to the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        // Minimize Button
        btnMin = new Button("─");
        btnMin.getStyleClass().addAll("title-btn", "title-btn-min");
        btnMin.setOnAction(e -> stage.setIconified(true));
        
        // Maximize Button
        btnMax = new Button("▢");
        btnMax.getStyleClass().addAll("title-btn", "title-btn-max");
        btnMax.setOnAction(e -> {
            if (stage.isMaximized()) {
                stage.setMaximized(false);
                btnMax.setText("▢");
            } else {
                stage.setMaximized(true);
                btnMax.setText("⧉");
            }
        });
        
        // Close Button
        btnClose = new Button("✕");
        btnClose.getStyleClass().addAll("title-btn", "title-btn-close");
        btnClose.setOnAction(e -> onCloseAction.run());
        
        // HBox for window controls
        HBox controls = new HBox(5, btnMin, btnMax, btnClose);
        controls.setAlignment(Pos.CENTER_RIGHT);
        
        this.getChildren().addAll(logoLabel, titleLabel, spacer, controls);
        
        // Make window draggable by clicking & dragging the title bar
        this.setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });
        
        this.setOnMouseDragged(event -> {
            // Drag only when not maximized
            if (!stage.isMaximized()) {
                stage.setX(event.getScreenX() - xOffset);
                stage.setY(event.getScreenY() - yOffset);
            }
        });
        
        // Double-click title bar to toggle maximize
        this.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                btnMax.fire();
            }
        });
    }
    
    private void updateTitle() {
        String fileName = model.getCurrentFile() == null 
                ? "Untitled.txt" 
                : model.getCurrentFile().getFileName().toString();
        
        String unsavedIndicator = model.hasUnsavedChanges() ? " •" : "";
        titleLabel.setText(fileName + unsavedIndicator + " - Pastel Notepad");
    }
}
