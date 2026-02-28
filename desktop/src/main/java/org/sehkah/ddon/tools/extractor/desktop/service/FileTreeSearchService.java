package org.sehkah.ddon.tools.extractor.desktop.service;

import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Service for filtering a {@link FileTreeEntry} tree based on a user-supplied
 * glob-style search query.
 * <p>
 * Supports {@code *} as a wildcard matching any sequence of characters.
 * The search is case-insensitive. The query must contain at least
 * {@value #MIN_SIGNIFICANT_CHARS} significant characters (non-wildcard, non-whitespace)
 * for the filter to be applied.
 * <p>
 * For performance on large trees (100k+ entries), the service builds a
 * {@link FileSearchIndex} once after scanning. The index maintains a flat
 * sorted list of all file names and a path-to-entry lookup map, enabling
 * fast cancellable searches without re-traversing the tree.
 */
public final class FileTreeSearchService {

    /**
     * Minimum number of significant (non-wildcard, non-whitespace) characters required
     * for the search to activate.
     */
    public static final int MIN_SIGNIFICANT_CHARS = 3;

    private FileTreeSearchService() {
    }

    /**
     * Counts the number of significant characters in the query — characters that
     * are not wildcards ({@code *}) and not whitespace.
     *
     * @param query the raw search query
     * @return number of significant characters
     */
    public static int countSignificantChars(String query) {
        if (query == null || query.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (c != '*' && !Character.isWhitespace(c)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Checks whether the given query has enough significant characters to perform a search.
     *
     * @param query the raw search query
     * @return true if the query is valid for searching
     */
    public static boolean isQueryValid(String query) {
        return countSignificantChars(query) >= MIN_SIGNIFICANT_CHARS;
    }

    /**
     * Converts a glob-style query string into a compiled regex {@link Pattern}.
     * <p>
     * The conversion is case-insensitive. {@code *} is translated to {@code .*},
     * and all other regex-special characters are escaped.
     *
     * @param query the glob query (e.g. {@code "*.tex"} or {@code "*om53*"})
     * @return compiled regex pattern
     * @throws PatternSyntaxException if the resulting pattern is somehow invalid
     */
    public static Pattern compileGlobPattern(String query) {
        Objects.requireNonNull(query, "query must not be null");
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (c == '*') {
                regex.append(".*");
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE);
    }

    /**
     * Filters the given file tree using a pre-built set of matching file paths,
     * retaining only files whose paths are in the match set and directories that
     * contain at least one matching descendant.
     * <p>
     * Returns {@code null} if the entire subtree has no matches.
     * Checks {@link Thread#isInterrupted()} periodically for cancellation.
     *
     * @param entry         the root entry to filter
     * @param matchingPaths set of absolute file paths that matched the search
     * @return filtered tree entry, or null if no matches exist in this subtree
     * @throws InterruptedException if the current thread is interrupted
     */
    public static FileTreeEntry filterTree(FileTreeEntry entry, Set<Path> matchingPaths) throws InterruptedException {
        Objects.requireNonNull(entry, "entry must not be null");
        Objects.requireNonNull(matchingPaths, "matchingPaths must not be null");

        if (Thread.interrupted()) {
            throw new InterruptedException("Search cancelled during tree filtering");
        }

        if (!entry.directory()) {
            return matchingPaths.contains(entry.path()) ? entry : null;
        }

        List<FileTreeEntry> filteredChildren = new ArrayList<>();
        for (FileTreeEntry child : entry.children()) {
            FileTreeEntry filtered = filterTree(child, matchingPaths);
            if (filtered != null) {
                filteredChildren.add(filtered);
            }
        }

        if (filteredChildren.isEmpty()) {
            return null;
        }

        return new FileTreeEntry(
                entry.name(),
                entry.path(),
                true,
                entry.recognized(),
                filteredChildren
        );
    }

    /**
     * Counts the total number of file (non-directory) entries in the tree.
     *
     * @param entry the root entry
     * @return total file count
     */
    public static long countFiles(FileTreeEntry entry) {
        if (entry == null) {
            return 0;
        }
        if (!entry.directory()) {
            return 1;
        }
        long count = 0;
        for (FileTreeEntry child : entry.children()) {
            count += countFiles(child);
        }
        return count;
    }

    /**
     * Pre-built search index over a {@link FileTreeEntry} tree.
     * <p>
     * Flattens all file (non-directory) entries into a sorted array of
     * lower-cased file names and a parallel array of their absolute paths.
     * The sorting enables binary search for prefix queries and fast linear
     * scans for regex patterns. The path lookup uses a {@link HashMap} for
     * O(1) containment checks when rebuilding the filtered tree.
     * <p>
     * This index is built once per tree scan and reused across multiple
     * search queries until the tree changes.
     */
    public static final class FileSearchIndex {
        private final String[] sortedNames;
        private final Path[] sortedPaths;
        private final long totalFileCount;

        private FileSearchIndex(String[] sortedNames, Path[] sortedPaths) {
            this.sortedNames = sortedNames;
            this.sortedPaths = sortedPaths;
            this.totalFileCount = sortedNames.length;
        }

        /**
         * Builds a search index from the given file tree root.
         *
         * @param root the root entry of the file tree
         * @return the search index
         */
        public static FileSearchIndex build(FileTreeEntry root) {
            Objects.requireNonNull(root, "root must not be null");
            List<String> names = new ArrayList<>();
            List<Path> paths = new ArrayList<>();
            collectFiles(root, names, paths);

            // Sort by lower-cased name for binary search
            Integer[] indices = new Integer[names.size()];
            for (int i = 0; i < indices.length; i++) {
                indices[i] = i;
            }
            Arrays.sort(indices, Comparator.comparing(i -> names.get(i).toLowerCase(Locale.ROOT)));

            String[] sortedNames = new String[indices.length];
            Path[] sortedPaths = new Path[indices.length];
            for (int i = 0; i < indices.length; i++) {
                sortedNames[i] = names.get(indices[i]).toLowerCase(Locale.ROOT);
                sortedPaths[i] = paths.get(indices[i]);
            }

            return new FileSearchIndex(sortedNames, sortedPaths);
        }

        private static void collectFiles(FileTreeEntry entry, List<String> names, List<Path> paths) {
            if (!entry.directory()) {
                names.add(entry.name());
                paths.add(entry.path());
                return;
            }
            for (FileTreeEntry child : entry.children()) {
                collectFiles(child, names, paths);
            }
        }

        /**
         * Returns the total number of files in the index.
         */
        public long totalFileCount() {
            return totalFileCount;
        }

        /**
         * Searches the index for file names matching the given compiled glob pattern.
         * <p>
         * Returns a set of matching file paths for use with
         * {@link FileTreeSearchService#filterTree(FileTreeEntry, Set)}.
         * Checks {@link Thread#isInterrupted()} periodically for cancellation.
         *
         * @param pattern the compiled glob pattern
         * @return set of matching file paths
         * @throws InterruptedException if the current thread is interrupted
         */
        public Set<Path> findMatchingPaths(Pattern pattern) throws InterruptedException {
            Set<Path> matches = new HashSet<>();
            for (int i = 0; i < sortedNames.length; i++) {
                if (i % 1000 == 0 && Thread.interrupted()) {
                    throw new InterruptedException("Search cancelled during index scan");
                }
                if (pattern.matcher(sortedNames[i]).matches()) {
                    matches.add(sortedPaths[i]);
                }
            }
            return matches;
        }
    }
}
