package org.sehkah.ddon.tools.extractor.desktop.service;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Service responsible for validating and resolving DDON client root folders.
 * <p>
 * A valid DDON client root folder must contain a {@code nativePC} directory.
 * The service accepts either the root folder itself (e.g. {@code D:\DDON_03040008})
 * or the {@code nativePC} subfolder directly (e.g. {@code D:\DDON_03040008\nativePC}).
 */
@Slf4j
public class ClientRootFolderService {
    private static final String NATIVE_PC_DIR = "nativePC";
    private static final String ROM_DIR = "rom";

    private ClientRootFolderService() {
    }

    /**
     * Validates and resolves the given path to a canonical DDON client root folder.
     * <p>
     * The returned path is always the parent of {@code nativePC} — i.e. the game installation root.
     * Accepts either the root folder or the {@code nativePC} folder directly.
     *
     * @param path the candidate folder path
     * @return the resolved client root folder, or empty if validation fails
     */
    public static Optional<Path> resolve(Path path) {
        Objects.requireNonNull(path, "path must not be null");
        Path normalized = path.toAbsolutePath().normalize();

        if (!Files.isDirectory(normalized)) {
            log.debug("Path is not a directory: {}", normalized);
            return Optional.empty();
        }

        // Case 1: path IS the nativePC directory itself
        if (NATIVE_PC_DIR.equals(normalized.getFileName().toString())) {
            Path parent = normalized.getParent();
            if (parent != null && containsRomDirectory(normalized)) {
                log.info("Resolved client root folder from nativePC path: {}", parent);
                return Optional.of(parent);
            }
            log.debug("nativePC directory at {} does not contain a rom subdirectory", normalized);
            return Optional.empty();
        }

        // Case 2: path is the client root containing nativePC
        Path nativePcPath = normalized.resolve(NATIVE_PC_DIR);
        if (Files.isDirectory(nativePcPath)) {
            if (containsRomDirectory(nativePcPath)) {
                log.info("Resolved client root folder: {}", normalized);
                return Optional.of(normalized);
            }
            log.debug("nativePC directory at {} does not contain a rom subdirectory", nativePcPath);
            return Optional.empty();
        }

        log.debug("Path does not contain a nativePC directory: {}", normalized);
        return Optional.empty();
    }

    /**
     * Checks whether the given nativePC directory contains the expected {@code rom} subdirectory.
     */
    private static boolean containsRomDirectory(Path nativePcPath) {
        return Files.isDirectory(nativePcPath.resolve(ROM_DIR));
    }

    /**
     * Returns a human-readable validation error message for a given path.
     * Returns empty if the path is valid.
     */
    public static Optional<String> getValidationError(Path path) {
        if (path == null) {
            return Optional.of("No folder selected.");
        }

        Path normalized = path.toAbsolutePath().normalize();

        if (!Files.isDirectory(normalized)) {
            return Optional.of("The selected path is not a directory: %s".formatted(normalized));
        }

        // Check if it's already the nativePC folder
        if (NATIVE_PC_DIR.equals(normalized.getFileName().toString())) {
            if (!containsRomDirectory(normalized)) {
                return Optional.of("The nativePC directory does not contain a 'rom' subdirectory: %s".formatted(normalized));
            }
            return Optional.empty();
        }

        Path nativePcPath = normalized.resolve(NATIVE_PC_DIR);
        if (!Files.isDirectory(nativePcPath)) {
            return Optional.of("The selected folder does not contain a 'nativePC' directory: %s".formatted(normalized));
        }

        if (!containsRomDirectory(nativePcPath)) {
            return Optional.of("The nativePC directory does not contain a 'rom' subdirectory: %s".formatted(nativePcPath));
        }

        return Optional.empty();
    }
}
