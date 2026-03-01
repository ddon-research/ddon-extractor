package org.sehkah.ddon.tools.extractor.desktop.service;

import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.api.entity.Resource;
import org.sehkah.ddon.tools.extractor.api.io.BinaryReader;
import org.sehkah.ddon.tools.extractor.api.io.BufferReader;
import org.sehkah.ddon.tools.extractor.api.logic.resource.ClientVersion;
import org.sehkah.ddon.tools.extractor.api.serialization.SerializationFormat;
import org.sehkah.ddon.tools.extractor.common.logic.resource.ClientResourceFileManager;
import org.sehkah.ddon.tools.extractor.season1.logic.resource.ClientResourceFileManagerSeason1;
import org.sehkah.ddon.tools.extractor.season2.logic.resource.ClientResourceFileManagerSeason2;
import org.sehkah.ddon.tools.extractor.season3.logic.resource.ClientResourceFileManagerSeason3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Service that encapsulates the full deserialization pipeline:
 * season detection via {@code dlinfo/versionlist}, manager creation,
 * binary reading, deserialization, and JSON serialization.
 * <p>
 * The {@link ClientResourceFileManager} is expensive to create (~200 resource
 * registrations) so it is cached per session and reused across files.
 * Call {@link #clearCache()} when the folder is closed.
 */
@Slf4j
public final class ResourceDeserializationService {

    private ClientResourceFileManager cachedManager;
    private ClientVersion cachedSeason;
    private Path cachedRootFolder;

    /**
     * Detects the client season from {@code dlinfo/versionlist}.
     *
     * @param clientRootFolder the DDON client root folder
     * @return the detected client version
     * @throws IOException if the versionlist file cannot be read
     */
    public static ClientVersion detectSeason(Path clientRootFolder) throws IOException {
        Path versionlist = clientRootFolder.resolve("dlinfo").resolve("versionlist");
        if (!Files.isRegularFile(versionlist)) {
            log.warn("versionlist not found at {}, defaulting to Season 3", versionlist);
            return ClientVersion.VERSION_3_4;
        }
        String content = Files.readString(versionlist).trim();
        if (content.length() < 4) {
            log.warn("versionlist content too short: '{}', defaulting to Season 3", content);
            return ClientVersion.VERSION_3_4;
        }
        int major = Integer.parseInt(content.substring(0, 2));
        int minor = Integer.parseInt(content.substring(2, 4));
        ClientVersion version = ClientVersion.of(major, minor);
        log.info("Detected client version: major={}, minor={} → {}", major, minor, version);
        return version;
    }

    private static ClientResourceFileManager createManager(ClientVersion season, Path clientRootFolder) {
        return switch (season) {
            case VERSION_1_1 ->
                    new ClientResourceFileManagerSeason1(clientRootFolder, null, SerializationFormat.json, false);
            case VERSION_2_3 ->
                    new ClientResourceFileManagerSeason2(clientRootFolder, null, SerializationFormat.json, false);
            case VERSION_3_4 ->
                    new ClientResourceFileManagerSeason3(clientRootFolder, null, SerializationFormat.json, false);
        };
    }

    private static String extractExtension(String fileName) {
        int dotIndex = fileName.indexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dotIndex);
    }

    /**
     * Deserializes the given file and returns the result as pretty-printed JSON.
     * Creates or reuses the cached {@link ClientResourceFileManager} for the
     * current session.
     *
     * @param filePath         the binary resource file to deserialize
     * @param clientRootFolder the DDON client root folder (for season detection)
     * @return the deserialization result, or null if no deserializer was found
     * @throws IOException if file I/O fails
     */
    public DeserializationResult deserialize(Path filePath, Path clientRootFolder) throws IOException {
        ClientResourceFileManager manager = getOrCreateManager(clientRootFolder);

        BufferReader reader = new BinaryReader(filePath);
        Resource resource = manager.deserialize(filePath, reader);
        if (resource == null) {
            log.debug("No deserializer found for: {}", filePath.getFileName());
            return null;
        }

        String json = manager.getStringSerializer().serialize(resource);
        String resourceTypeName = resource.getClass().getSimpleName();
        String extension = extractExtension(filePath.getFileName().toString());

        log.debug("Deserialized {} as {} ({} chars JSON)", filePath.getFileName(), resourceTypeName, json.length());

        return new DeserializationResult(filePath, json, resourceTypeName, cachedSeason, extension);
    }

    /**
     * Clears the cached manager. Call when closing a folder.
     */
    public void clearCache() {
        cachedManager = null;
        cachedSeason = null;
        cachedRootFolder = null;
        log.debug("Deserialization cache cleared");
    }

    /**
     * Returns the detected season for the current session, or null if no folder is loaded.
     */
    public ClientVersion getCachedSeason() {
        return cachedSeason;
    }

    private ClientResourceFileManager getOrCreateManager(Path clientRootFolder) throws IOException {
        if (cachedManager != null && clientRootFolder.equals(cachedRootFolder)) {
            return cachedManager;
        }

        cachedSeason = detectSeason(clientRootFolder);
        cachedRootFolder = clientRootFolder;
        cachedManager = createManager(cachedSeason, clientRootFolder);
        log.info("Created ClientResourceFileManager for season: {}", cachedSeason);
        return cachedManager;
    }
}
