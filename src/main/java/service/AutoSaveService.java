package service;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.util.Duration;
import model.NotepadModel;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Service to automatically save the file every 5 seconds if changes exist.
 * Uses a JavaFX Timeline to poll on the UI thread and writes to disk on a background thread.
 */
public class AutoSaveService {
    private final NotepadModel model;
    private final FileService fileService;
    private final Supplier<String> textSupplier;
    private Timeline timeline;

    public AutoSaveService(NotepadModel model, FileService fileService, Supplier<String> textSupplier) {
        this.model = model;
        this.fileService = fileService;
        this.textSupplier = textSupplier;
        initTimeline();
    }

    private void initTimeline() {
        // Runs every 5 seconds
        timeline = new Timeline(new KeyFrame(Duration.seconds(5), event -> {
            if (model.getCurrentFile() != null && model.hasUnsavedChanges() && model.autoSaveEnabledProperty().get()) {
                performAutoSave();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    /**
     * Starts the auto-save schedule.
     */
    public void start() {
        timeline.play();
    }

    /**
     * Stops the auto-save schedule.
     */
    public void stop() {
        timeline.stop();
    }

    /**
     * Executes the save operation on a background thread using JavaFX Task.
     */
    private void performAutoSave() {
        Path file = model.getCurrentFile();
        String currentContent = textSupplier.get();
        
        model.setAutoSaveStatus("Saving...");
        
        Task<Void> saveTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                fileService.writeFile(file, currentContent);
                return null;
            }
        };

        saveTask.setOnSucceeded(e -> {
            model.setLastSavedContent(currentContent);
            model.setHasUnsavedChanges(false);
            model.setAutoSaveStatus("Saved");
            // Set status back to idle after 2 seconds
            Timeline statusTimeline = new Timeline(new KeyFrame(Duration.seconds(2), ev -> model.setAutoSaveStatus("Idle")));
            statusTimeline.play();
        });

        saveTask.setOnFailed(e -> {
            model.setAutoSaveStatus("Failed");
            System.err.println("Auto-save failed: " + saveTask.getException().getMessage());
        });

        // Run the task on a background thread
        Thread thread = new Thread(saveTask);
        thread.setDaemon(true);
        thread.start();
    }
}
