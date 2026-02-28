package org.sehkah.ddon.tools.extractor.desktop.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileTreeServiceTest {

    @Nested
    class BuildTree {

        @Test
        void throwsForNullPath() {
            assertThrows(NullPointerException.class, () -> FileTreeService.buildTree(null));
        }

        @Test
        void throwsWhenNativePCDirectoryIsMissing(@TempDir Path tempDir) {
            assertThrows(IOException.class, () -> FileTreeService.buildTree(tempDir));
        }

        @Test
        void returnsRootEntryForValidFolder(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));

            FileTreeEntry root = FileTreeService.buildTree(tempDir);

            assertTrue(root.directory());
            assertEquals("nativePC", root.name());
        }

        @Test
        void includesFilesAndSubdirectories(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Path rom = Files.createDirectory(nativePC.resolve("rom"));
            Files.createFile(rom.resolve("test.gmd"));
            Files.createDirectory(rom.resolve("subfolder"));

            FileTreeEntry root = FileTreeService.buildTree(tempDir);
            FileTreeEntry romEntry = root.children().stream()
                    .filter(e -> e.name().equals("rom"))
                    .findFirst().orElseThrow();

            assertFalse(romEntry.children().isEmpty());
        }

        @Test
        void sortsDirectoriesBeforeFiles(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createFile(nativePC.resolve("z_file.gmd"));
            Files.createDirectory(nativePC.resolve("a_folder"));

            FileTreeEntry root = FileTreeService.buildTree(tempDir);

            assertTrue(root.children().getFirst().directory(), "Directories should come before files");
        }

        @Test
        void recognizesKnownFileExtension(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));
            Files.createFile(nativePC.resolve("enemy_data.emg"));

            FileTreeEntry root = FileTreeService.buildTree(tempDir);
            FileTreeEntry fileEntry = root.children().stream()
                    .filter(e -> !e.directory())
                    .findFirst().orElseThrow();

            assertTrue(fileEntry.recognized());
        }

        @Test
        void marksUnknownExtensionAsUnrecognized(@TempDir Path tempDir) throws IOException {
            Path nativePC = Files.createDirectory(tempDir.resolve("nativePC"));
            Files.createDirectory(nativePC.resolve("rom"));
            Files.createFile(nativePC.resolve("readme.xyz_unknown"));

            FileTreeEntry root = FileTreeService.buildTree(tempDir);
            FileTreeEntry fileEntry = root.children().stream()
                    .filter(e -> !e.directory())
                    .findFirst().orElseThrow();

            assertFalse(fileEntry.recognized());
        }
    }

    @Nested
    class ExtractExtension {

        @Test
        void extractsDotPrefixedExtension() {
            assertEquals(".gmd", FileTreeService.extractExtension("message.gmd"));
        }

        @Test
        void extractsExtensionAfterFirstDot() {
            assertEquals(".cpe", FileTreeService.extractExtension("enemy_param.cpe"));
        }

        @Test
        void returnsNullForNoExtension() {
            assertNull(FileTreeService.extractExtension("Makefile"));
        }

        @Test
        void returnsNullForTrailingDot() {
            assertNull(FileTreeService.extractExtension("file."));
        }
    }

    @Nested
    class IsRecognizedExtension {

        @Test
        void returnsTrueForKnownExtension() {
            assertTrue(FileTreeService.isRecognizedExtension(".arc"));
        }

        @Test
        void returnsFalseForUnknownExtension() {
            assertFalse(FileTreeService.isRecognizedExtension(".xyz_unknown"));
        }

        @Test
        void returnsFalseForNull() {
            assertFalse(FileTreeService.isRecognizedExtension(null));
        }
    }
}
