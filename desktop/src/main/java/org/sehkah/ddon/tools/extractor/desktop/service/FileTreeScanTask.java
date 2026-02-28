package org.sehkah.ddon.tools.extractor.desktop.service;

import javafx.concurrent.Task;
import javafx.scene.control.TreeItem;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService.FileSearchIndex;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

/**
 * JavaFX {@link Task} that scans a DDON client root folder and produces a
 * fully constructed {@link ScanResult} on a background thread.
 * <p>
 * The result includes the {@link FileTreeEntry} data model, a pre-built
 * {@link TreeItem} hierarchy ready to be set as the TreeView root (avoiding
 * expensive node construction on the FX thread), a pre-built
 * {@link FileSearchIndex} for fast searches, and the total file count.
 * <p>
 * Reports smooth, determinate progress by first counting total filesystem entries,
 * then scanning recursively and updating progress after each entry is processed.
 *
 * @see FileTreeService
 */
@Slf4j
public class FileTreeScanTask extends Task<FileTreeScanTask.ScanResult> {
    private final Path clientRootFolder;

    public FileTreeScanTask(Path clientRootFolder) {
        this.clientRootFolder = clientRootFolder;
    }

    /**
     * Recursively creates a {@link TreeItem} hierarchy from a {@link FileTreeEntry}.
     * Safe to call from a background thread — TreeItems are not attached to a scene
     * until the caller sets the root on the FX thread.
     *
     * @param entry            the entry to convert
     * @param expandFirstLevel whether to expand this node's direct children
     * @return the constructed TreeItem
     */
    static TreeItem<FileTreeEntry> buildTreeItem(FileTreeEntry entry, boolean expandFirstLevel) {
        TreeItem<FileTreeEntry> item = new TreeItem<>(entry);
        if (entry.directory()) {
            for (FileTreeEntry child : entry.children()) {
                item.getChildren().add(buildTreeItem(child, false));
            }
            if (expandFirstLevel) {
                item.setExpanded(true);
            }
        }
        return item;
    }

    @Override
    protected ScanResult call() throws Exception {
        log.debug("FileTreeScanTask started for: {}", clientRootFolder);

        updateMessage("Resolving nativePC folder…");
        updateProgress(0, 1);

        Path nativePcPath = FileTreeService.resolveNativePcPath(clientRootFolder);

        updateMessage("Counting files…");
        long totalEntries = FileTreeService.countEntries(nativePcPath);
        log.info("Counted {} total filesystem entries to scan", totalEntries);

        updateMessage("Scanning: 0 / %d".formatted(totalEntries));
        AtomicLong counter = new AtomicLong(0);
        FileTreeEntry root = FileTreeService.scanDirectoryWithProgress(
                nativePcPath,
                processed -> {
                    updateProgress(processed, totalEntries);
                    if (processed % 500 == 0 || processed == totalEntries) {
                        updateMessage("Scanning: %d / %d".formatted(processed, totalEntries));
                    }
                },
                counter
        );

        updateProgress(totalEntries, totalEntries);
        updateMessage("Building search index…");
        FileSearchIndex searchIndex = FileSearchIndex.build(root);
        long fileCount = searchIndex.totalFileCount();
        log.info("Search index built: {} files, {} total entries", fileCount, counter.get());

        updateMessage("Building tree view…");
        TreeItem<FileTreeEntry> treeRoot = buildTreeItem(root, true);
        treeRoot.setExpanded(true);

        updateMessage("Scan complete: %d files".formatted(fileCount));
        log.info("FileTreeScanTask completed — {} files, {} entries", fileCount, counter.get());
        return new ScanResult(root, treeRoot, searchIndex, fileCount);
    }

    /**
     * Result of a file tree scan operation.
     *
     * @param fileTreeRoot the data model root entry
     * @param treeItemRoot the pre-built TreeItem hierarchy ready for TreeView.setRoot()
     * @param searchIndex  the pre-built search index for fast queries
     * @param fileCount    total number of files (non-directories) in the tree
     */
    public record ScanResult(
            FileTreeEntry fileTreeRoot,
            TreeItem<FileTreeEntry> treeItemRoot,
            FileSearchIndex searchIndex,
            long fileCount
    ) {
    }
}
