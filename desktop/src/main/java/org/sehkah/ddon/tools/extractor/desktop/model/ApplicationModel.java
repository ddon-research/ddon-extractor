package org.sehkah.ddon.tools.extractor.desktop.model;

import javafx.beans.property.*;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Central application state model using JavaFX observable properties.
 * <p>
 * All UI-bound state is expressed as JavaFX properties so controllers and views
 * can bind to them directly. This replaces the previous observer-list pattern
 * with idiomatic JavaFX property binding.
 */
@Slf4j
public class ApplicationModel {
    private final ObjectProperty<Path> clientRootFolder = new SimpleObjectProperty<>();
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
