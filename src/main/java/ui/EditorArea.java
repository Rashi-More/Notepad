package ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Dragboard;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import model.NotepadModel;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * EditorArea UI component.
 * Wraps the TextArea, line-number gutter (with scroll sync and active line highlight),
 * Zoom capability, Find & Replace overlay panel, and Drag-and-Drop file loading.
 */
public class EditorArea extends StackPane {
    private final NotepadModel model;
    private final TextArea textArea;
    private final VBox lineGutter;
    private final ScrollPane gutterScrollPane;
    
    // Find & Replace Overlay Panel
    private final VBox findReplacePanel;
    private final TextField txtFind;
    private final TextField txtReplace;
    
    private int lastLineCount = 0;
    private int activeLine = -1;
    private Consumer<File> onFileDroppedCallback;

    public EditorArea(NotepadModel model, Consumer<File> onFileDroppedCallback) {
        this.model = model;
        this.onFileDroppedCallback = onFileDroppedCallback;
        
        this.getStyleClass().add("editor-container");
        
        // Text Area setup
        textArea = new TextArea();
        textArea.getStyleClass().add("text-area");
        textArea.setFocusTraversable(true);
        
        // Bind model preferences
        textArea.wrapTextProperty().bind(model.wordWrapProperty());
        
        // Setup Line Gutter ScrollPane
        lineGutter = new VBox();
        lineGutter.getStyleClass().add("line-gutter");
        lineGutter.setAlignment(Pos.TOP_RIGHT);
        
        gutterScrollPane = new ScrollPane(lineGutter);
        gutterScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        gutterScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        gutterScrollPane.getStyleClass().add("scroll-pane");
        gutterScrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        
        // Sync font family and size from model
        model.fontSizeProperty().addListener((obs, oldVal, newVal) -> updateFont());
        model.fontFamilyProperty().addListener((obs, oldVal, newVal) -> updateFont());
        updateFont();
        
        // Layout: Gutter on the left, TextArea in the center/right
        GridPane gridPane = new GridPane();
        gridPane.getColumnConstraints().add(new ColumnConstraints(Region.USE_COMPUTED_SIZE));
        
        ColumnConstraints txtConstraints = new ColumnConstraints();
        txtConstraints.setHgrow(Priority.ALWAYS);
        gridPane.getColumnConstraints().add(txtConstraints);
        
        RowConstraints rowConstraints = new RowConstraints();
        rowConstraints.setVgrow(Priority.ALWAYS);
        gridPane.getRowConstraints().add(rowConstraints);
        
        gridPane.add(gutterScrollPane, 0, 0);
        gridPane.add(textArea, 1, 0);
        
        this.getChildren().add(gridPane);
        
        // Find & Replace Panel (floating overlay, initially invisible)
        findReplacePanel = createFindReplacePanel();
        findReplacePanel.setVisible(false);
        StackPane.setAlignment(findReplacePanel, Pos.TOP_RIGHT);
        StackPane.setMargin(findReplacePanel, new Insets(10, 20, 0, 0));
        
        txtFind = (TextField) findReplacePanel.lookup("#txtFind");
        txtReplace = (TextField) findReplacePanel.lookup("#txtReplace");
        
        this.getChildren().add(findReplacePanel);

        // Listeners for caret position, text changes, scroll sync
        setupListeners();
        setupDragAndDrop();
    }
    
    public TextArea getTextArea() {
        return textArea;
    }
    
    private void updateFont() {
        Font font = Font.font(model.getFontFamily(), model.getFontSize());
        textArea.setFont(font);
        // Force rebuild gutter to match the font size and styling
        lastLineCount = -1;
        updateGutter();
    }
    
    private void setupListeners() {
        // Track character count, word count, line count
        textArea.textProperty().addListener((obs, oldText, newText) -> {
            model.setHasUnsavedChanges(true);
            updateMetrics(newText);
            updateGutter();
        });
        
        // Track caret position (Line and Column)
        textArea.caretPositionProperty().addListener((obs, oldPos, newPos) -> {
            updateCaretPosition();
        });
        
        // Scrollbar synchronization
        textArea.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                Platform.runLater(() -> {
                    ScrollPane mainScrollPane = (ScrollPane) textArea.lookup(".scroll-pane");
                    if (mainScrollPane != null) {
                        mainScrollPane.vvalueProperty().addListener((o, ov, nv) -> {
                            gutterScrollPane.setVvalue(nv.doubleValue());
                        });
                    }
                });
            }
        });
        
        // Ctrl + Mouse Wheel Zoom Listener
        textArea.addEventFilter(ScrollEvent.SCROLL, event -> {
            if (event.isControlDown()) {
                if (event.getDeltaY() > 0) {
                    zoomIn();
                } else if (event.getDeltaY() < 0) {
                    zoomOut();
                }
                event.consume();
            }
        });
    }
    
    private void updateMetrics(String text) {
        if (text == null || text.isEmpty()) {
            model.setCharCount(0);
            model.setWordCount(0);
            model.setLineCount(1);
            return;
        }
        
        model.setCharCount(text.length());
        
        // Split by whitespace to count words
        String[] words = text.split("\\s+");
        int count = 0;
        for (String w : words) {
            if (!w.trim().isEmpty()) {
                count++;
            }
        }
        model.setWordCount(count);
        
        // Count lines
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
            }
        }
        model.setLineCount(lines);
    }
    
    private void updateCaretPosition() {
        int caretPos = textArea.getCaretPosition();
        String text = textArea.getText();
        
        int line = 1;
        int col = 1;
        
        if (caretPos > 0 && text != null && !text.isEmpty()) {
            int subLength = Math.min(caretPos, text.length());
            String sub = text.substring(0, subLength);
            
            int lastNewLine = -1;
            for (int i = 0; i < sub.length(); i++) {
                if (sub.charAt(i) == '\n') {
                    line++;
                    lastNewLine = i;
                }
            }
            col = subLength - lastNewLine;
        }
        
        model.setCursorLine(line);
        model.setCursorColumn(col);
        
        // Highlight active line
        highlightLineInGutter(line);
    }
    
    /**
     * Updates the gutter node count to match lines in the TextArea.
     */
    private synchronized void updateGutter() {
        int lines = model.lineCountProperty().get();
        if (lines == lastLineCount) return;
        
        lineGutter.getChildren().clear();
        for (int i = 1; i <= lines; i++) {
            Text numText = new Text(String.valueOf(i));
            numText.setFont(Font.font(model.getFontFamily(), model.getFontSize()));
            numText.getStyleClass().add("line-gutter-text");
            // Add vertical spacing margin matching the TextArea line heights
            VBox.setMargin(numText, new Insets(0, 0, 1.3, 0));
            lineGutter.getChildren().add(numText);
        }
        
        lastLineCount = lines;
        highlightLineInGutter(model.cursorLineProperty().get());
    }
    
    private void highlightLineInGutter(int lineIndex) {
        int childrenSize = lineGutter.getChildren().size();
        if (childrenSize == 0) return;
        
        // Reset old active line
        if (activeLine >= 1 && activeLine <= childrenSize) {
            Text oldNode = (Text) lineGutter.getChildren().get(activeLine - 1);
            oldNode.setStyle("-fx-fill: -outline-color; -fx-font-weight: normal;");
        }
        
        // Apply styling to new active line
        if (lineIndex >= 1 && lineIndex <= childrenSize) {
            Text newNode = (Text) lineGutter.getChildren().get(lineIndex - 1);
            newNode.setStyle("-fx-fill: #F46AB8; -fx-font-weight: bold;");
            activeLine = lineIndex;
        }
    }
    
    /**
     * Zoom In: increases font size.
     */
    public void zoomIn() {
        double currentSize = model.getFontSize();
        if (currentSize < 72.0) {
            model.setFontSize(currentSize + 2.0);
        }
    }
    
    /**
     * Zoom Out: decreases font size.
     */
    public void zoomOut() {
        double currentSize = model.getFontSize();
        if (currentSize > 8.0) {
            model.setFontSize(currentSize - 2.0);
        }
    }
    
    /**
     * Find overlay display toggle.
     */
    public void showFindReplaceDialog() {
        findReplacePanel.setVisible(true);
        txtFind.requestFocus();
    }
    
    public void hideFindReplaceDialog() {
        findReplacePanel.setVisible(false);
        textArea.requestFocus();
    }
    
    private VBox createFindReplacePanel() {
        VBox panel = new VBox(8);
        panel.getStyleClass().add("overlay-dialog");
        panel.setPrefWidth(280);
        panel.setMaxWidth(280);
        
        Label lblHeader = new Label("🔍 Find and Replace");
        lblHeader.getStyleClass().add("dialog-header");
        
        TextField findField = new TextField();
        findField.setId("txtFind");
        findField.setPromptText("Find text...");
        findField.getStyleClass().add("search-field");
        
        TextField replaceField = new TextField();
        replaceField.setId("txtReplace");
        replaceField.setPromptText("Replace with...");
        replaceField.getStyleClass().add("search-field");
        
        Button btnFindNext = new Button("Find Next");
        btnFindNext.getStyleClass().add("cute-btn");
        btnFindNext.setOnAction(e -> findNextText(findField.getText()));
        
        Button btnReplace = new Button("Replace");
        btnReplace.getStyleClass().add("cute-btn");
        btnReplace.setOnAction(e -> replaceText(findField.getText(), replaceField.getText()));
        
        Button btnReplaceAll = new Button("Replace All");
        btnReplaceAll.getStyleClass().add("cute-btn");
        btnReplaceAll.setOnAction(e -> replaceAllText(findField.getText(), replaceField.getText()));
        
        Button btnClose = new Button("Close");
        btnClose.getStyleClass().add("cute-btn");
        btnClose.setOnAction(e -> hideFindReplaceDialog());
        
        HBox row1 = new HBox(5, btnFindNext, btnReplace);
        row1.setAlignment(Pos.CENTER_LEFT);
        
        HBox row2 = new HBox(5, btnReplaceAll, btnClose);
        row2.setAlignment(Pos.CENTER_RIGHT);
        
        panel.getChildren().addAll(lblHeader, findField, replaceField, row1, row2);
        return panel;
    }
    
    private int lastFoundIndex = -1;
    
    private void findNextText(String query) {
        if (query == null || query.isEmpty()) return;
        
        String text = textArea.getText();
        int searchFrom = lastFoundIndex == -1 ? textArea.getCaretPosition() : lastFoundIndex + query.length();
        
        if (searchFrom >= text.length()) {
            searchFrom = 0; // Wrap around to top
        }
        
        int found = text.indexOf(query, searchFrom);
        if (found == -1 && searchFrom > 0) {
            // Check from top if not found
            found = text.indexOf(query, 0);
        }
        
        if (found != -1) {
            lastFoundIndex = found;
            textArea.selectRange(found, found + query.length());
        } else {
            lastFoundIndex = -1;
            Alert alert = new Alert(Alert.AlertType.INFORMATION, "No matches found for \"" + query + "\"", ButtonType.OK);
            alert.getDialogPane().getStylesheets().addAll(this.getScene().getStylesheets());
            alert.showAndWait();
        }
    }
    
    private void replaceText(String findText, String replaceText) {
        if (findText == null || findText.isEmpty()) return;
        
        String selected = textArea.getSelectedText();
        if (selected != null && selected.equals(findText)) {
            int start = textArea.getSelection().getStart();
            textArea.replaceSelection(replaceText);
            // Select next instance
            lastFoundIndex = start;
            findNextText(findText);
        } else {
            // Find first
            findNextText(findText);
        }
    }
    
    private void replaceAllText(String findText, String replaceText) {
        if (findText == null || findText.isEmpty()) return;
        
        String text = textArea.getText();
        String newText = text.replace(findText, replaceText);
        textArea.setText(newText);
        lastFoundIndex = -1;
    }
    
    private void setupDragAndDrop() {
        // Drag over event handler
        this.setOnDragOver(event -> {
            if (event.getGestureSource() != this && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            }
            event.consume();
        });
        
        // Drag dropped event handler
        this.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                List<File> files = db.getFiles();
                if (!files.isEmpty()) {
                    File file = files.get(0);
                    if (file.getName().toLowerCase().endsWith(".txt")) {
                        onFileDroppedCallback.accept(file);
                        success = true;
                    }
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }
}
