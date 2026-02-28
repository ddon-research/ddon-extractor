package org.sehkah.ddon.tools.extractor.desktop.service;

import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.api.logic.resource.ClientResourceFileExtension;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongConsumer;
import java.util.stream.Stream;

/**
 * Service responsible for scanning the DDON client {@code nativePC/rom} directory
 * and building a sorted tree of filesystem entries.
 * <p>
 * Each entry knows whether it is a recognized (potentially deserializable) resource
 * based on its file extension being present in {@link ClientResourceFileExtension}.
 * ARC files are recognized but shown as leaf files until unpacked.
 */
@Slf4j
public class FileTreeService {
    private static final String NATIVE_PC_DIR = "nativePC";
    private static final Set<String> KNOWN_EXTENSIONS;

    static {
        KNOWN_EXTENSIONS = ClientResourceFileExtension.getSupportedFileExtensions();
    }

    private FileTreeService() {
    }

    /**
     * Resolves the {@code nativePC} path from a validated client root folder.
     *
     * @param clientRootFolder the validated DDON client root folder (parent of {@code nativePC})
     * @return the nativePC directory path
     * @throws IOException if the nativePC directory does not exist
     */
    public static Path resolveNativePcPath(Path clientRootFolder) throws IOException {
        Objects.requireNonNull(clientRootFolder, "clientRootFolder must not be null");
        Path nativePcPath = clientRootFolder.resolve(NATIVE_PC_DIR);
        if (!Files.isDirectory(nativePcPath)) {
            throw new IOException("nativePC directory not found at: %s".formatted(nativePcPath));
        }
        return nativePcPath;
    }

    /**
     * Counts the total number of filesystem entries (files + directories) under the
     * given directory, including the directory itself. Used to determine the total
     * work for progress reporting.
     *
     * @param directory the root directory to count
     * @return total number of entries
     * @throws IOException if the directory tree cannot be walked
     */
    public static long countEntries(Path directory) throws IOException {
        try (Stream<Path> walk = Files.walk(directory)) {
            return walk.count();
        }
    }

    /**
     * Recursively scans a directory and returns a {@link FileTreeEntry} tree,
     * invoking the given callback after each entry is processed. The callback
     * receives the cumulative number of entries processed so far.
     *
     * @param directory        the directory to scan
     * @param progressCallback called with the running count after each entry is processed
     * @param counter          shared mutable counter tracking entries processed
     * @return the directory's file tree entry
     * @throws IOException if a directory cannot be read
     */
    public static FileTreeEntry scanDirectoryWithProgress(Path directory, LongConsumer progressCallback, AtomicLong counter) throws IOException {
        List<FileTreeEntry> children = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    children.add(scanDirectoryWithProgress(entry, progressCallback, counter));
                } else if (Files.isRegularFile(entry)) {
                    children.add(createFileEntry(entry));
                    progressCallback.accept(counter.incrementAndGet());
                }
            }
        }
        children.sort(FileTreeEntry.DIRECTORY_FIRST_THEN_NAME);
        String name = directory.getFileName().toString();
        progressCallback.accept(counter.incrementAndGet());
        return new FileTreeEntry(name, directory, true, true, children);
    }

    /**
     * Lists the immediate children (files and subdirectories) of the given directory.
     *
     * @param directory the directory to list
     * @return sorted list of child paths (directories first, then files, alphabetically)
     * @throws IOException if the directory cannot be read
     */
    public static List<Path> listTopLevelEntries(Path directory) throws IOException {
        List<Path> dirs = new ArrayList<>();
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    dirs.add(entry);
                } else if (Files.isRegularFile(entry)) {
                    files.add(entry);
                }
            }
        }
        dirs.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)));
        files.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)));
        List<Path> result = new ArrayList<>(dirs.size() + files.size());
        result.addAll(dirs);
        result.addAll(files);
        return result;
    }

    /**
     * Scans a single path entry and returns a {@link FileTreeEntry}.
     * If the path is a directory, it is scanned recursively.
     *
     * @param path the path to scan
     * @return the resulting file tree entry
     * @throws IOException if a directory cannot be read
     */
    public static FileTreeEntry scanEntry(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            return scanDirectory(path);
        }
        return createFileEntry(path);
    }

    /**
     * Builds a tree of {@link FileTreeEntry} nodes rooted at the {@code nativePC} directory
     * inside the given client root folder. Convenience method for non-incremental usage.
     *
     * @param clientRootFolder the validated DDON client root folder (parent of {@code nativePC})
     * @return the root entry representing the {@code nativePC} directory
     * @throws IOException if the directory cannot be read
     */
    public static FileTreeEntry buildTree(Path clientRootFolder) throws IOException {
        Path nativePcPath = resolveNativePcPath(clientRootFolder);
        long startTime = System.nanoTime();
        FileTreeEntry root = scanDirectory(nativePcPath);
        long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
        log.info("File tree scan completed in {} ms — {} top-level entries", elapsedMs, root.children().size());
        return root;
    }

    /**
     * Recursively scans a directory and returns a {@link FileTreeEntry} tree.
     * Children are sorted: directories first (alphabetically), then files (alphabetically).
     */
    private static FileTreeEntry scanDirectory(Path directory) throws IOException {
        List<FileTreeEntry> children = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    children.add(scanDirectory(entry));
                } else if (Files.isRegularFile(entry)) {
                    children.add(createFileEntry(entry));
                }
            }
        }
        children.sort(FileTreeEntry.DIRECTORY_FIRST_THEN_NAME);
        String name = directory.getFileName().toString();
        return new FileTreeEntry(name, directory, true, true, children);
    }

    private static FileTreeEntry createFileEntry(Path file) {
        String name = file.getFileName().toString();
        String extension = extractExtension(name);
        boolean recognized = extension != null && KNOWN_EXTENSIONS.contains(extension);
        return new FileTreeEntry(name, file, false, recognized, List.of());
    }

    /**
     * Extracts the file extension including the leading dot (e.g. {@code ".arc"}).
     * For multi-dot filenames like {@code "enemy_param.cpe"}, returns the extension
     * after the first dot ({@code ".cpe"}).
     */
    static String extractExtension(String fileName) {
        int dotIndex = fileName.indexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dotIndex);
    }

    /**
     * Checks if a file extension is recognized as a deserializable DDON resource.
     */
    public static boolean isRecognizedExtension(String extension) {
        return extension != null && KNOWN_EXTENSIONS.contains(extension);
    }

    /**
     * An entry in the file tree, representing either a directory or a file.
     *
     * @param name       display name (filename or directory name)
     * @param path       absolute filesystem path
     * @param directory  true if this is a directory
     * @param recognized true if the file extension is a known DDON resource type
     * @param children   child entries (empty for files, sorted for directories)
     */
    public record FileTreeEntry(
            String name,
            Path path,
            boolean directory,
            boolean recognized,
            List<FileTreeEntry> children
    ) {
        static final Comparator<FileTreeEntry> DIRECTORY_FIRST_THEN_NAME =
                Comparator.comparing((FileTreeEntry e) -> !e.directory)
                        .thenComparing(e -> e.name.toLowerCase(Locale.ROOT));
    }
}
