package org.sehkah.ddon.tools.extractor.desktop.service;

import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.api.crypto.CrcUtil;
import org.sehkah.ddon.tools.extractor.api.logic.resource.ClientResourceFileExtension;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Service for resolving file metadata from the filesystem and the DDON
 * resource extension registry.
 * <p>
 * {@link #resolveQuickMeta(Path)} is fast (no I/O beyond {@code Files.size()})
 * and safe to call on the FX thread. {@link #computeSha256(Path)} reads the
 * full file and must run on a background thread.
 */
@Slf4j
public final class FileMetaService {

    private static final HexFormat HEX = HexFormat.of().withLowerCase();

    private FileMetaService() {
    }

    /**
     * Resolves quick metadata for the given file path. This includes filesystem
     * properties (name, size) and extension-based lookups (resource class, JamCRC).
     * <p>
     * Expensive fields ({@code sha256}, {@code headerMagic}, {@code headerVersion})
     * are left as {@code null} / {@code -1} and populated later via {@code FileMetaTask}.
     *
     * @param path absolute path to a regular file
     * @return quick metadata, never null
     * @throws IOException if file size cannot be read
     */
    public static FileMetaInfo resolveQuickMeta(Path path) throws IOException {
        String fileName = path.getFileName().toString();
        long fileSize = Files.size(path);
        String extension = extractExtension(fileName);

        String resourceClassName = null;
        String jamCrc = null;

        if (extension != null) {
            ClientResourceFileExtension resourceType = ClientResourceFileExtension.of(extension);
            if (resourceType != null) {
                resourceClassName = resourceType.name();
                long crc = CrcUtil.jamCrc32(resourceClassName);
                jamCrc = "%08x".formatted(crc);
            }
        }

        return new FileMetaInfo(path, fileName, fileSize, extension,
                resourceClassName, jamCrc, null, null, -1);
    }

    /**
     * Computes the SHA-256 hex digest of the given file.
     * Reads the full file — must be called from a background thread.
     *
     * @param path absolute path to a regular file
     * @return lowercase hex SHA-256 string
     * @throws IOException if the file cannot be read
     */
    public static String computeSha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            try (InputStream in = Files.newInputStream(path)) {
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            return HEX.formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError("SHA-256 must be available in every JVM", e);
        }
    }

    /**
     * Reads the first 8 bytes of a file and attempts to parse a file header.
     * Returns a two-element array: [magicString, versionNumber].
     * <p>
     * Heuristic: if the first 4 bytes are printable ASCII, treat them as a magic string
     * and the next 2 bytes as a version (LE unsigned short). Otherwise, treat the first
     * 4 bytes as a version (LE unsigned int) with no magic.
     *
     * @param path absolute path to a regular file
     * @return array of [String magicOrNull, long version]
     * @throws IOException if the file cannot be read
     */
    public static Object[] readFileHeader(Path path) throws IOException {
        byte[] header = new byte[8];
        int read;
        try (InputStream in = Files.newInputStream(path)) {
            read = in.read(header);
        }
        if (read < 4) {
            return new Object[]{null, -1L};
        }

        boolean printable = true;
        for (int i = 0; i < 4; i++) {
            if (header[i] < 0x20 || header[i] > 0x7E) {
                printable = false;
                break;
            }
        }

        if (printable && read >= 6) {
            String magic = new String(header, 0, 4, java.nio.charset.StandardCharsets.US_ASCII);
            long version = Byte.toUnsignedInt(header[4]) | (Byte.toUnsignedInt(header[5]) << 8);
            return new Object[]{magic, version};
        }

        // No magic string — first 4 bytes as LE unsigned int version
        long version = Byte.toUnsignedInt(header[0])
                | (Byte.toUnsignedInt(header[1]) << 8)
                | (Byte.toUnsignedInt(header[2]) << 16)
                | ((long) Byte.toUnsignedInt(header[3]) << 24);
        return new Object[]{null, version};
    }

    private static String extractExtension(String fileName) {
        int dotIndex = fileName.indexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dotIndex);
    }
}
