package org.sehkah.ddon.tools.extractor.desktop.service;

import java.nio.file.Path;

/**
 * Immutable metadata about a selected file in the tree.
 * <p>
 * Split into two tiers: quick metadata (file system properties + extension lookup)
 * available instantly, and expensive metadata (SHA-256, file header) computed
 * asynchronously via {@code FileMetaTask}.
 *
 * @param path              absolute filesystem path
 * @param fileName          display name
 * @param fileSize          size in bytes
 * @param extension         file extension including leading dot (e.g. {@code ".tex"}), or null
 * @param resourceClassName MT Framework resource class name (e.g. {@code "rTexture"}), or null if unrecognized
 * @param jamCrc            JamCRC of the resource class name (hex string, e.g. {@code "0x73850D05"}), or null
 * @param sha256            SHA-256 hex digest, or null if not yet computed
 * @param headerMagic       file header magic string (e.g. {@code "ARC\0"}), or null
 * @param headerVersion     file header version number, or -1 if not yet parsed
 */
public record FileMetaInfo(
        Path path,
        String fileName,
        long fileSize,
        String extension,
        String resourceClassName,
        String jamCrc,
        String sha256,
        String headerMagic,
        long headerVersion
) {
    /**
     * Returns a human-readable file size string.
     */
    public String formattedSize() {
        if (fileSize < 1024) {
            return fileSize + " B";
        }
        if (fileSize < 1024 * 1024) {
            return "%.1f KB".formatted(fileSize / 1024.0);
        }
        if (fileSize < 1024L * 1024 * 1024) {
            return "%.1f MB".formatted(fileSize / (1024.0 * 1024));
        }
        return "%.2f GB".formatted(fileSize / (1024.0 * 1024 * 1024));
    }

    /**
     * Returns a copy with the expensive fields populated.
     */
    public FileMetaInfo withExpensiveFields(String sha256, String headerMagic, long headerVersion) {
        return new FileMetaInfo(path, fileName, fileSize, extension, resourceClassName,
                jamCrc, sha256, headerMagic, headerVersion);
    }
}
