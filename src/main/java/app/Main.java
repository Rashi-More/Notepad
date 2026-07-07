package app;

import controller.NotepadController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import model.NotepadModel;
import ui.CustomTitleBar;
import ui.EditorArea;
import ui.FileDrawer;
import ui.StatusBar;
import java.io.File;

/**
 * Main application class launching the JavaFX Notepad.
 * Implements undecorated window borders, custom layout structures, and window resizing behavior.
 */
public class Main extends Application {
    private static final double MIN_WIDTH = 600.0;
    private static final double MIN_HEIGHT = 450.0;
    private static final double BORDER_PADDING = 8.0;

    private NotepadModel model;
    private NotepadController controller;

    @Override
    public void start(Stage stage) {
        model = new NotepadModel();
        controller = new NotepadController(stage, model);

        // 1. Root container mimicking a native window frame with rounded corners
        VBox windowPane = new VBox();
        windowPane.getStyleClass().add("window-pane");
        
        // 2. Custom Title Bar
        CustomTitleBar titleBar = new CustomTitleBar(stage, model, () -> {
            if (controller.confirmCloseCurrent()) {
                controller.shutdown();
                stage.close();
                Platform.exit();
            }
        });
        
        // 3. Search and Toolbar Row
        HBox toolbarRow = new HBox(10);
        toolbarRow.getStyleClass().add("toolbar-row");
        
        TextField searchField = new TextField();
        searchField.getStyleClass().add("search-field");
        searchField.setPromptText("🔍 Search notes by name...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        
        // Filter live search on text change
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                // If search is active, open the file list drawer to show results
                if (!newVal.trim().isEmpty()) {
                    controller.openDrawer();
                }
                controller.filterNotes(newVal.trim());
            }
        });
        
        Button btnNew = new Button("New");
        btnNew.getStyleClass().add("cute-btn");
        btnNew.setOnAction(e -> controller.handleNewNote());
        
        Button btnOpen = new Button("Open");
        btnOpen.getStyleClass().add("cute-btn");
        btnOpen.setOnAction(e -> controller.toggleDrawer());
        
        Button btnSave = new Button("Save");
        btnSave.getStyleClass().add("cute-btn");
        btnSave.setOnAction(e -> controller.handleSave());
        
        Button btnTheme = new Button("Theme");
        btnTheme.getStyleClass().add("cute-btn");
        btnTheme.setOnAction(e -> controller.toggleTheme());
        
        Button btnAlwaysOnTop = new Button("Push Pin");
        btnAlwaysOnTop.getStyleClass().add("cute-btn");
        btnAlwaysOnTop.setOnAction(e -> {
            boolean current = stage.isAlwaysOnTop();
            stage.setAlwaysOnTop(!current);
            model.setAlwaysOnTop(!current);
            btnAlwaysOnTop.setText(!current ? "Pinned 📌" : "Push Pin");
        });
        
        toolbarRow.getChildren().addAll(searchField, btnNew, btnOpen, btnSave, btnTheme, btnAlwaysOnTop);

        // 4. Editor Area & File Drawer setup
        // FileDrawer actions call the controller
        FileDrawer fileDrawer = new FileDrawer(
                model,
                file -> controller.openNoteFile(file),
                file -> controller.handleDeleteNote(file),
                (file, newName) -> controller.handleRenameNote(file, newName)
        );
        
        // EditorArea loads dropped text files
        EditorArea editorArea = new EditorArea(model, file -> {
            controller.openNoteFile(file.toPath());
        });
        
        // StackPane allows the File Drawer to overlay the Editor Area smoothly
        StackPane mainContentStack = new StackPane();
        VBox.setVgrow(mainContentStack, Priority.ALWAYS);
        mainContentStack.getChildren().addAll(editorArea, fileDrawer);
        // Align drawer on the left side of the Editor
        StackPane.setAlignment(fileDrawer, Pos.CENTER_LEFT);

        // 5. Bottom Status Bar
        StatusBar statusBar = new StatusBar(model);

        // Add all sub-elements to our primary root window pane
        windowPane.getChildren().addAll(titleBar, toolbarRow, mainContentStack, statusBar);
        
        // Link views into the controller
        controller.setViews(titleBar, fileDrawer, editorArea, statusBar);

        // 6. Setup transparent Stage & Scene
        Scene scene = new Scene(windowPane, 850, 600);
        scene.setFill(Color.TRANSPARENT);
        
        // Load stylesheet
        String css = getClass().getResource("/css/theme.css").toExternalForm();
        scene.getStylesheets().add(css);
        
        // Initialize Stage
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setScene(scene);
        stage.setTitle("Cute Notepad");
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        
        // Set application icon
        try {
            stage.getIcons().add(new javafx.scene.image.Image(getClass().getResourceAsStream("/images/icons/app_icon.png")));
        } catch (Exception e) {
            System.err.println("Could not load application icon: " + e.getMessage());
        }
        
        // Connect resize capabilities
        setupResizer(stage, scene);
        
        // Register keyboard shortcuts
        controller.registerShortcuts(scene);

        stage.show();
    }

    /**
     * Extra method exposed to controller to toggle drawer from the main class context if needed.
     */
    private static void setupPlatformExit(Stage stage, NotepadController controller) {
        stage.setOnCloseRequest(e -> {
            if (!controller.confirmCloseCurrent()) {
                e.consume();
            } else {
                controller.shutdown();
                Platform.exit();
            }
        });
    }

    /**
     * Implements border-detection resizing for undecorated window stage.
     */
    private void setupResizer(Stage stage, Scene scene) {
        scene.setOnMouseMoved(event -> {
            if (stage.isMaximized()) {
                scene.setCursor(Cursor.DEFAULT);
                return;
            }
            double x = event.getSceneX();
            double y = event.getSceneY();
            double w = scene.getWidth();
            double h = scene.getHeight();
            
            Cursor cursor = Cursor.DEFAULT;
            if (x >= w - BORDER_PADDING && y >= h - BORDER_PADDING) {
                cursor = Cursor.SE_RESIZE;
            } else if (x >= w - BORDER_PADDING) {
                cursor = Cursor.E_RESIZE;
            } else if (y >= h - BORDER_PADDING) {
                cursor = Cursor.S_RESIZE;
            }
            
            scene.setCursor(cursor);
        });

        scene.setOnMouseDragged(event -> {
            if (stage.isMaximized()) return;
            
            Cursor cursor = scene.getCursor();
            if (cursor == Cursor.SE_RESIZE) {
                double newW = Math.max(MIN_WIDTH, event.getScreenX() - stage.getX());
                double newH = Math.max(MIN_HEIGHT, event.getScreenY() - stage.getY());
                stage.setWidth(newW);
                stage.setHeight(newH);
            } else if (cursor == Cursor.E_RESIZE) {
                double newW = Math.max(MIN_WIDTH, event.getScreenX() - stage.getX());
                stage.setWidth(newW);
            } else if (cursor == Cursor.S_RESIZE) {
                double newH = Math.max(MIN_HEIGHT, event.getScreenY() - stage.getY());
                stage.setHeight(newH);
            }
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
