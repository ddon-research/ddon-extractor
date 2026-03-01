package org.sehkah.ddon.tools.extractor.desktop.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sehkah.ddon.tools.extractor.api.logic.resource.ClientVersion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourceDeserializationServiceTest {

    @Nested
    class DetectSeason {

        @Test
        void detectsSeason3FromVersionlist(@TempDir Path tempDir) throws IOException {
            Path dlinfo = tempDir.resolve("dlinfo");
            Files.createDirectories(dlinfo);
            Files.writeString(dlinfo.resolve("versionlist"), "03040008");

            ClientVersion version = ResourceDeserializationService.detectSeason(tempDir);

            assertEquals(ClientVersion.VERSION_3_4, version);
        }

        @Test
        void detectsSeason1FromVersionlist(@TempDir Path tempDir) throws IOException {
            Path dlinfo = tempDir.resolve("dlinfo");
            Files.createDirectories(dlinfo);
            Files.writeString(dlinfo.resolve("versionlist"), "01010001");

            ClientVersion version = ResourceDeserializationService.detectSeason(tempDir);

            assertEquals(ClientVersion.VERSION_1_1, version);
        }

        @Test
        void detectsSeason2FromVersionlist(@TempDir Path tempDir) throws IOException {
            Path dlinfo = tempDir.resolve("dlinfo");
            Files.createDirectories(dlinfo);
            Files.writeString(dlinfo.resolve("versionlist"), "02030005");

            ClientVersion version = ResourceDeserializationService.detectSeason(tempDir);

            assertEquals(ClientVersion.VERSION_2_3, version);
        }

        @Test
        void defaultsToSeason3WhenVersionlistMissing(@TempDir Path tempDir) throws IOException {
            ClientVersion version = ResourceDeserializationService.detectSeason(tempDir);

            assertEquals(ClientVersion.VERSION_3_4, version);
        }

        @Test
        void defaultsToSeason3WhenVersionlistTooShort(@TempDir Path tempDir) throws IOException {
            Path dlinfo = tempDir.resolve("dlinfo");
            Files.createDirectories(dlinfo);
            Files.writeString(dlinfo.resolve("versionlist"), "03");

            ClientVersion version = ResourceDeserializationService.detectSeason(tempDir);

            assertEquals(ClientVersion.VERSION_3_4, version);
        }
    }

    @Nested
    class ClearCache {

        @Test
        void clearCacheResetsState() {
            var service = new ResourceDeserializationService();

            service.clearCache();

            assertNull(service.getCachedSeason());
        }
    }
}
