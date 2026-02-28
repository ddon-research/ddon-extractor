package org.sehkah.ddon.tools.extractor.desktop.model;

import javafx.beans.property.*;
import javafx.concurrent.Task;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Central application state model using JavaFX observable properties.
 * <p>
 * All UI-bound state is expressed as JavaFX properties so controllers and views
 * can bind to them directly. Background work is executed via {@link #executeTask(Task)},
 * which runs JavaFX {@link Task} instances on a daemon worker thread. Task properties
 * ({@code progress}, {@code message}, {@code state}) are automatically observable on
 * the FX thread and can be bound to UI controls.
 */
@Slf4j
public class ApplicationModel {
    private final ObjectProperty<Path> clientRootFolder = new SimpleObjectProperty<>();
    private final ObjectProperty<FileTreeEntry> fileTreeRoot = new SimpleObjectProperty<>();
    private final StringProperty statusMessage = new SimpleStringProperty("Ready");
    private final ExecutorService executorService;

    public ApplicationModel() {
        this.executorService = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "app-model-worker");
            t.setDaemon(true);
            return t;
        });
    }

    // --- clientRootFolder ---

    public Path getClientRootFolder() {
        return clientRootFolder.get();
    }

    public void setClientRootFolder(Path path) {
        clientRootFolder.set(path);
    }

    public ReadOnlyObjectProperty<Path> clientRootFolderProperty() {
        return clientRootFolder;
    }

    // --- fileTreeRoot ---

    public FileTreeEntry getFileTreeRoot() {
        return fileTreeRoot.get();
    }

    public void setFileTreeRoot(FileTreeEntry root) {
        fileTreeRoot.set(root);
    }

    public ReadOnlyObjectProperty<FileTreeEntry> fileTreeRootProperty() {
        return fileTreeRoot;
    }

    // --- statusMessage ---

    public String getStatusMessage() {
        return statusMessage.get();
    }

    public void setStatusMessage(String message) {
        statusMessage.set(message);
    }

    public StringProperty statusMessageProperty() {
        return statusMessage;
    }

    // --- task execution ---

    /**
     * Submits a JavaFX {@link Task} to the background worker thread.
     * <p>
     * The task's observable properties ({@code progressProperty()}, {@code messageProperty()},
     * {@code stateProperty()}, {@code valueProperty()}) are automatically updated on the
     * FX application thread and can be bound to UI controls.
     *
     * @param task the task to execute
     */
    public void executeTask(Task<?> task) {
        log.debug("Submitting task: {}", task.getClass().getSimpleName());
        executorService.submit(task);
    }

    // --- lifecycle ---

    public void shutdown() {
        log.debug("Shutting down application model");
        try {
            executorService.shutdownNow();
            if (!executorService.awaitTermination(1, TimeUnit.SECONDS)) {
                log.warn("Application model worker did not terminate in time");
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while shutting down application model");
        }
    }
}
