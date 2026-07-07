package ui;

import javafx.animation.TranslateTransition;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import model.NotepadModel;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Sliding Navigation Drawer UI component.
 * Displays list of files in Downloads/Notes with dynamic search filter, rename, delete actions.
 */
public class FileDrawer extends VBox {
    private static final double WIDTH = 260.0;
    
    private final NotepadModel model;
    private final ListView<Path> fileListView;
    private final FilteredList<Path> filteredList;
    private final Consumer<Path> onFileSelectedCallback;
    private final Consumer<Path> onDeleteCallback;
    private final BiConsumerWithException<Path, String> onRenameCallback;
    
    private boolean isOpen = false;

    @FunctionalInterface
    public interface BiConsumerWithException<T, U> {
        void accept(T t, U u) throws Exception;
    }

    public FileDrawer(NotepadModel model, 
                      Consumer<Path> onFileSelectedCallback, 
                      Consumer<Path> onDeleteCallback,
                      BiConsumerWithException<Path, String> onRenameCallback) {
        this.model = model;
        this.onFileSelectedCallback = onFileSelectedCallback;
        this.onDeleteCallback = onDeleteCallback;
        this.onRenameCallback = onRenameCallback;

        this.setPrefWidth(WIDTH);
        this.setMinWidth(WIDTH);
        this.setMaxWidth(WIDTH);
        this.getStyleClass().add("file-drawer");
        
        // Drawer Header
        Label headerLabel = new Label("My Notes");
        headerLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -text-color;");
        
        Button btnClose = new Button("✕");
        btnClose.getStyleClass().addAll("cute-btn");
        btnClose.setStyle("-fx-padding: 3px 8px; -fx-font-size: 11px;");
        btnClose.setOnAction(e -> close());
        
        HBox headerBox = new HBox(headerLabel, btnClose);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headerLabel, Priority.ALWAYS);
        
        // List View setup
        filteredList = new FilteredList<>(model.getAllNotes(), p -> true);
        fileListView = new ListView<>(filteredList);
        fileListView.getStyleClass().add("file-list-view");
        VBox.setVgrow(fileListView, Priority.ALWAYS);
        
        // Custom ListCell to only show the file name (not full path)
        fileListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Path item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    String name = item.getFileName().toString();
                    setText("📄 " + name);
                }
            }
        });
        
        // Click and Double Click actions on List
        fileListView.setOnMouseClicked(event -> {
            Path selected = fileListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                if (event.getClickCount() == 2) {
                    onFileSelectedCallback.accept(selected);
                    close(); // Close on open
                }
            }
        });
        
        // Context menu for list items
        ContextMenu contextMenu = new ContextMenu();
        MenuItem renameItem = new MenuItem("✏️ Rename Note");
        renameItem.setOnAction(e -> triggerRename());
        MenuItem deleteItem = new MenuItem("🗑️ Delete Note");
        deleteItem.setOnAction(e -> triggerDelete());
        contextMenu.getItems().addAll(renameItem, deleteItem);
        
        fileListView.setContextMenu(contextMenu);

        // Control Buttons
        Button btnRename = new Button("Rename");
        btnRename.getStyleClass().add("cute-btn");
        btnRename.setMaxWidth(Double.MAX_VALUE);
        btnRename.setOnAction(e -> triggerRename());
        HBox.setHgrow(btnRename, Priority.ALWAYS);

        Button btnDelete = new Button("Delete");
        btnDelete.getStyleClass().add("cute-btn");
        btnDelete.setMaxWidth(Double.MAX_VALUE);
        btnDelete.setOnAction(e -> triggerDelete());
        HBox.setHgrow(btnDelete, Priority.ALWAYS);

        HBox actionsRow = new HBox(8, btnRename, btnDelete);
        actionsRow.setAlignment(Pos.CENTER);

        this.getChildren().addAll(headerBox, fileListView, actionsRow);
        
        // Initial state: hidden off-screen to the left
        this.setTranslateX(-WIDTH);
    }
    
    /**
     * Slides the drawer into view.
     */
    public void open() {
        if (isOpen) return;
        TranslateTransition transition = new TranslateTransition(Duration.millis(250), this);
        transition.setToX(0);
        transition.setOnFinished(e -> {
            isOpen = true;
            fileListView.requestFocus();
        });
        transition.play();
    }
    
    /**
     * Slides the drawer out of view.
     */
    public void close() {
        if (!isOpen) return;
        TranslateTransition transition = new TranslateTransition(Duration.millis(250), this);
        transition.setToX(-WIDTH);
        transition.setOnFinished(e -> isOpen = false);
        transition.play();
    }
    
    public void toggle() {
        if (isOpen) {
            close();
        } else {
            open();
        }
    }
    
    public boolean isOpen() {
        return isOpen;
    }
    
    /**
     * Filters the list view by file name.
     */
    public void filterNotes(String query) {
        if (query == null || query.isBlank()) {
            filteredList.setPredicate(p -> true);
        } else {
            filteredList.setPredicate(p -> p.getFileName().toString().toLowerCase().contains(query.toLowerCase()));
        }
    }
    
    private void triggerRename() {
        Path selected = fileListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Select a note to rename!");
            return;
        }
        
        String oldName = selected.getFileName().toString();
        // Remove .txt extension for display
        if (oldName.toLowerCase().endsWith(".txt")) {
            oldName = oldName.substring(0, oldName.length() - 4);
        }
        
        TextInputDialog dialog = new TextInputDialog(oldName);
        dialog.setTitle("Rename Note");
        dialog.setHeaderText("Enter new name for note:");
        dialog.setContentText("Name:");
        
        // Apply styling to dialog if possible
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.getStylesheets().addAll(this.getScene().getStylesheets());
        dialogPane.getStyleClass().add("overlay-dialog");
        
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            String newName = result.get().trim();
            try {
                onRenameCallback.accept(selected, newName);
            } catch (Exception ex) {
                showError("Error renaming file: " + ex.getMessage());
            }
        }
    }
    
    private void triggerDelete() {
        Path selected = fileListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Select a note to delete!");
            return;
        }
        
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Note");
        alert.setHeaderText("Are you sure you want to delete this note?");
        alert.setContentText("File: " + selected.getFileName().toString() + "\nThis action cannot be undone.");
        
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.getStylesheets().addAll(this.getScene().getStylesheets());
        dialogPane.getStyleClass().add("overlay-dialog");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            onDeleteCallback.accept(selected);
        }
    }
    
    private void showWarning(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        alert.getDialogPane().getStylesheets().addAll(this.getScene().getStylesheets());
        alert.showAndWait();
    }
    
    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.getDialogPane().getStylesheets().addAll(this.getScene().getStylesheets());
        alert.showAndWait();
    }
}
