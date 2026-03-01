package org.sehkah.ddon.tools.extractor.desktop.service;

import javafx.concurrent.Task;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;

/**
 * JavaFX {@link Task} that computes the expensive metadata fields for a file
 * on a background thread: SHA-256 digest and file header parsing.
 * <p>
 * Takes a pre-resolved {@link FileMetaInfo} (with quick fields already populated)
 * and returns a new instance with the expensive fields filled in.
 * Supports cancellation via {@link #isCancelled()}.
 */
@Slf4j
public class FileMetaTask extends Task<FileMetaInfo> {
    private final FileMetaInfo quickMeta;

    public FileMetaTask(FileMetaInfo quickMeta) {
        this.quickMeta = quickMeta;
    }

    @Override
    protected FileMetaInfo call() throws Exception {
        Path path = quickMeta.path();
        log.debug("Computing expensive metadata for: {}", path.getFileName());

        updateMessage("Computing SHA-256…");
        String sha256 = FileMetaService.computeSha256(path);

        if (isCancelled()) {
            return null;
        }

        updateMessage("Reading file header…");
        Object[] header = FileMetaService.readFileHeader(path);
        String headerMagic = (String) header[0];
        long headerVersion = (Long) header[1];

        log.debug("Metadata computed — SHA-256: {}…, header: magic={}, version={}",
                sha256.substring(0, Math.min(16, sha256.length())), headerMagic, headerVersion);

        return quickMeta.withExpensiveFields(sha256, headerMagic, headerVersion);
    }
}
