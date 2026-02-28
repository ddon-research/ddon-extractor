package org.sehkah.ddon.tools.extractor.desktop.service;

import javafx.concurrent.Task;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

/**
 * JavaFX {@link Task} that scans a DDON client root folder and produces a
 * {@link FileTreeEntry} tree on a background thread.
 * <p>
 * Reports smooth, determinate progress by first counting total filesystem entries,
 * then scanning recursively and updating progress after each file or directory
 * is processed. The task's {@code progress} and {@code message} properties are
 * updated on the FX thread automatically via the JavaFX Task observer contract.
 *
 * @see FileTreeService
 */
@Slf4j
public class FileTreeScanTask extends Task<FileTreeEntry> {
    private final Path clientRootFolder;

    public FileTreeScanTask(Path clientRootFolder) {
        this.clientRootFolder = clientRootFolder;
    }

    @Override
    protected FileTreeEntry call() throws Exception {
        log.debug("FileTreeScanTask started for: {}", clientRootFolder);

        updateMessage("Resolving nativePC folder…");
        updateProgress(0, 1);

        Path nativePcPath = FileTreeService.resolveNativePcPath(clientRootFolder);

        updateMessage("Counting files…");
        long totalEntries = FileTreeService.countEntries(nativePcPath);
        log.info("Counted {} total entries to scan", totalEntries);

        updateMessage("Scanning %d entries…".formatted(totalEntries));
        AtomicLong counter = new AtomicLong(0);
        FileTreeEntry root = FileTreeService.scanDirectoryWithProgress(
                nativePcPath,
                processed -> updateProgress(processed, totalEntries),
                counter
        );

        updateProgress(totalEntries, totalEntries);
        updateMessage("File tree scan complete.");
        log.info("FileTreeScanTask completed — {} entries processed", counter.get());
        return root;
    }
}
