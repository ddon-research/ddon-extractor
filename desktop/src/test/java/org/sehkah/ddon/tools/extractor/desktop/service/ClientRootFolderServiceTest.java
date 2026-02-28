package org.sehkah.ddon.tools.extractor.desktop.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ClientRootFolderServiceTest {

    @Nested
    class Resolve {

        @Test
        void throwsForNullPath() {
            assertThrows(NullPointerException.class, () -> ClientRootFolderService.resolve(null));
        }

        @Test
        void returnsEmptyForPathThatIsNotADirectory(@TempDir Path tempDir) throws IOException {
            Path file = Files.createFile(tempDir.resolve("somefile.txt"));

            assertTrue(ClientRootFolderService.resolve(file).isEmpty());
        }

        @Test
        void returnsEmptyWhenNativePCDirectoryIsMissing(@TempDir Path tempDir) {
            assertTrue(ClientRootFolderService.resolve(tempDir).isEmpty());
        }

        @Test
        void returnsEmptyWhenRomSubdirectoryIsMissing(@TempDir Path tempDir) throws IOException {
            Files.createDirectory(tempDir.resolve("nativePC"));

            assertTrue(ClientRootFolderService.resolve(tempDir).isEmpty());
        }

        @Test
        void resolvesValidRootFolder(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));

            Optional<Path> result = ClientRootFolderService.resolve(tempDir);

            assertTrue(result.isPresent());
            assertEquals(tempDir.toAbsolutePath().normalize(), result.get());
        }

        @Test
        void resolvesWhenNativePCIsPassedDirectly(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));

            Optional<Path> result = ClientRootFolderService.resolve(nativePC);

            assertTrue(result.isPresent());
            assertEquals(tempDir.toAbsolutePath().normalize(), result.get());
        }
    }

    @Nested
    class GetValidationError {

        @Test
        void returnsErrorForNullPath() {
            Optional<String> error = ClientRootFolderService.getValidationError(null);

            assertTrue(error.isPresent());
        }

        @Test
        void returnsErrorDescribingMissingNativePC(@TempDir Path tempDir) {
            Optional<String> error = ClientRootFolderService.getValidationError(tempDir);

            assertTrue(error.isPresent());
            assertTrue(error.get().contains("nativePC"));
        }

        @Test
        void returnsEmptyForValidFolder(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));

            assertTrue(ClientRootFolderService.getValidationError(tempDir).isEmpty());
        }
    }
}
