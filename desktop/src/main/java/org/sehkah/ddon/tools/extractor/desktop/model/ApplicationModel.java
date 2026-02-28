package org.sehkah.ddon.tools.extractor.desktop.model;

import javafx.beans.property.*;
import javafx.concurrent.Task;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService.FileSearchIndex;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Central application state model using JavaFX observable properties.
 * <p>
 * All UI-bound state is expressed as JavaFX properties so controllers and views
 * can bind to them directly. Background work is executed via {@link #executeTask(Task)}
 * for heavy I/O work (tree scans) and {@link #executeSearchTask(Task)} for search
 * operations. Each uses a dedicated daemon worker thread so search and scan never
 * block each other.
 */
@Slf4j
public class ApplicationModel {
    private final ObjectProperty<Path> clientRootFolder = new SimpleObjectProperty<>();
    private final ObjectProperty<FileTreeEntry> fileTreeRoot = new SimpleObjectProperty<>();
    private final StringProperty statusMessage = new SimpleStringProperty("Ready");
    private final ExecutorService executorService;
    private final ExecutorService searchExecutor;
    private FileSearchIndex searchIndex;

    public ApplicationModel() {
        this.executorService = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "app-model-worker");
            t.setDaemon(true);
            return t;
        });
        this.searchExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "app-search-worker");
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

    // --- searchIndex ---

    /**
     * Returns the pre-built search index, or null if no tree has been loaded yet.
     */
    public FileSearchIndex getSearchIndex() {
        return searchIndex;
    }

    /**
     * Stores the pre-built search index after a tree scan completes.
     */
    public void setSearchIndex(FileSearchIndex index) {
        this.searchIndex = index;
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
     * Use for heavy I/O operations like tree scanning.
     *
     * @param task the task to execute
     */
    public void executeTask(Task<?> task) {
        log.debug("Submitting task: {}", task.getClass().getSimpleName());
        executorService.submit(task);
    }

    /**
     * Submits a JavaFX {@link Task} to the dedicated search worker thread.
     * Use for search/filter operations that should not block behind tree scans.
     *
     * @param task the search task to execute
     */
    public void executeSearchTask(Task<?> task) {
        log.debug("Submitting search task: {}", task.getClass().getSimpleName());
        searchExecutor.submit(task);
    }

    // --- lifecycle ---

    public void shutdown() {
        log.debug("Shutting down application model");
        try {
            executorService.shutdownNow();
            searchExecutor.shutdownNow();
            if (!executorService.awaitTermination(1, TimeUnit.SECONDS)) {
                log.warn("Application model worker did not terminate in time");
            }
            if (!searchExecutor.awaitTermination(1, TimeUnit.SECONDS)) {
                log.warn("Search worker did not terminate in time");
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while shutting down application model");
        }
    }
}
