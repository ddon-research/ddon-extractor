package org.sehkah.ddon.tools.extractor.desktop.service;

import javafx.concurrent.Task;
import javafx.scene.control.TreeItem;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService.FileSearchIndex;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * JavaFX {@link Task} that performs a file tree search on a background thread.
 * <p>
 * Uses the pre-built {@link FileSearchIndex} to find matching file paths,
 * then reconstructs a filtered {@link FileTreeEntry} tree containing only
 * the matched files and their ancestor directories, and pre-builds the
 * {@link TreeItem} hierarchy with all directories expanded — ready to be
 * set as the TreeView root without any FX thread computation.
 * <p>
 * Supports cancellation via {@link Thread#isInterrupted()} checks inside
 * the index scan and tree filtering steps.
 *
 * @see FileTreeSearchService
 * @see FileSearchIndex
 */
@Slf4j
public class FileTreeSearchTask extends Task<FileTreeSearchTask.SearchResult> {
    private final FileTreeEntry fullTree;
    private final FileSearchIndex index;
    private final String query;

    /**
     * @param fullTree the unfiltered file tree root
     * @param index    the pre-built search index
     * @param query    the glob-style search query
     */
    public FileTreeSearchTask(FileTreeEntry fullTree, FileSearchIndex index, String query) {
        this.fullTree = fullTree;
        this.index = index;
        this.query = query;
    }

    /**
     * Recursively builds a {@link TreeItem} from a {@link FileTreeEntry} with
     * all directory nodes expanded. Built on the background thread.
     */
    private static TreeItem<FileTreeEntry> buildExpandedTreeItem(FileTreeEntry entry) {
        TreeItem<FileTreeEntry> item = new TreeItem<>(entry);
        if (entry.directory()) {
            for (FileTreeEntry child : entry.children()) {
                item.getChildren().add(buildExpandedTreeItem(child));
            }
            item.setExpanded(true);
        }
        return item;
    }

    @Override
    protected SearchResult call() throws Exception {
        log.debug("Search task started for query: '{}'", query);
        long startTime = System.nanoTime();

        updateMessage("Searching for: %s".formatted(query));

        Pattern pattern = FileTreeSearchService.compileGlobPattern(query);
        Set<Path> matchingPaths = index.findMatchingPaths(pattern);

        if (isCancelled()) {
            log.debug("Search task cancelled after index scan");
            return null;
        }

        long matchCount = matchingPaths.size();
        log.debug("Index scan found {} matches for query '{}'", matchCount, query);

        if (matchingPaths.isEmpty()) {
            long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
            log.debug("Search completed in {} ms — 0 matches", elapsedMs);
            return new SearchResult(null, 0, index.totalFileCount());
        }

        updateMessage("Building filtered tree (%d matches)…".formatted(matchCount));
        FileTreeEntry filtered = FileTreeSearchService.filterTree(fullTree, matchingPaths);

        if (isCancelled() || filtered == null) {
            return new SearchResult(null, 0, index.totalFileCount());
        }

        // Build TreeItem hierarchy on background thread with all directories expanded
        TreeItem<FileTreeEntry> treeRoot = buildExpandedTreeItem(filtered);

        long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
        log.debug("Search completed in {} ms — {} matches", elapsedMs, matchCount);

        return new SearchResult(treeRoot, matchCount, index.totalFileCount());
    }

    /**
     * Result of a file tree search operation.
     *
     * @param treeItemRoot the pre-built TreeItem hierarchy (null if no matches), all expanded
     * @param matchCount   number of files that matched the query
     * @param totalCount   total number of files in the unfiltered tree
     */
    public record SearchResult(TreeItem<FileTreeEntry> treeItemRoot, long matchCount, long totalCount) {
    }
}
