package org.sehkah.ddon.tools.extractor.desktop.service;

import javafx.concurrent.Task;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;

/**
 * JavaFX {@link Task} that deserializes a binary resource file on a background
 * thread and returns the JSON result.
 * <p>
 * Delegates to {@link ResourceDeserializationService} which handles season
 * detection, manager caching, binary reading, and JSON serialization.
 * Supports cancellation via {@link #isCancelled()}.
 */
@Slf4j
public class ResourceViewTask extends Task<DeserializationResult> {
    private final Path filePath;
    private final Path clientRootFolder;
    private final ResourceDeserializationService service;

    public ResourceViewTask(Path filePath, Path clientRootFolder,
                            ResourceDeserializationService service) {
        this.filePath = filePath;
        this.clientRootFolder = clientRootFolder;
        this.service = service;
    }

    @Override
    protected DeserializationResult call() throws Exception {
        updateMessage("Reading resource…");
        log.debug("Starting deserialization of: {}", filePath.getFileName());

        if (isCancelled()) {
            return null;
        }

        DeserializationResult result = service.deserialize(filePath, clientRootFolder);

        if (isCancelled()) {
            return null;
        }

        if (result == null) {
            updateMessage("No deserializer available for this file.");
        } else {
            updateMessage("Deserialization complete.");
        }

        return result;
    }
}
