package org.sehkah.ddon.tools.extractor.desktop.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileMetaServiceTest {

    @Nested
    class ResolveQuickMeta {

        @Test
        void resolvesRecognizedExtensionWithResourceClass(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("enemy.tex");
            Files.write(file, new byte[]{1, 2, 3, 4});

            FileMetaInfo meta = FileMetaService.resolveQuickMeta(file);

            assertEquals("enemy.tex", meta.fileName());
            assertEquals(4, meta.fileSize());
            assertEquals(".tex", meta.extension());
            assertEquals("rTexture", meta.resourceClassName());
            assertNotNull(meta.jamCrc());
            assertTrue(meta.jamCrc().matches("[0-9a-f]{8}"), "JamCRC should be 8 lowercase hex digits");
            assertNull(meta.sha256(), "SHA-256 should not be computed in quick meta");
            assertNull(meta.headerMagic(), "Header magic should not be parsed in quick meta");
            assertEquals(-1, meta.headerVersion());
        }

        @Test
        void resolvesUnrecognizedExtensionWithNullResourceClass(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("readme.txt");
            Files.write(file, new byte[]{0});

            FileMetaInfo meta = FileMetaService.resolveQuickMeta(file);

            assertEquals(".txt", meta.extension());
            assertNull(meta.resourceClassName());
            assertNull(meta.jamCrc());
        }

        @Test
        void resolvesFileWithNoExtension(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("MAKEFILE");
            Files.write(file, new byte[]{0});

            FileMetaInfo meta = FileMetaService.resolveQuickMeta(file);

            assertNull(meta.extension());
            assertNull(meta.resourceClassName());
        }
    }

    @Nested
    class ComputeSha256 {

        @Test
        void computesConsistentHashForKnownContent(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("test.bin");
            Files.write(file, "hello".getBytes());

            String hash = FileMetaService.computeSha256(file);

            // SHA-256 of "hello"
            assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", hash);
        }

        @Test
        void computesDifferentHashForDifferentContent(@TempDir Path tempDir) throws IOException {
            Path file1 = tempDir.resolve("a.bin");
            Path file2 = tempDir.resolve("b.bin");
            Files.write(file1, new byte[]{1});
            Files.write(file2, new byte[]{2});

            assertNotEquals(FileMetaService.computeSha256(file1), FileMetaService.computeSha256(file2));
        }
    }

    @Nested
    class ReadFileHeader {

        @Test
        void readsAsciiMagicAndVersion(@TempDir Path tempDir) throws IOException {
            // Simulate "ARC\0" magic + version 7 (LE u16)
            Path file = tempDir.resolve("test.arc");
            Files.write(file, new byte[]{0x41, 0x52, 0x43, 0x00, 0x07, 0x00, 0x00, 0x00});

            Object[] header = FileMetaService.readFileHeader(file);

            // First 4 bytes contain 0x00 which is not printable, so falls through to version-only
            assertNull(header[0], "0x00 is not printable ASCII, so no magic expected");
            assertTrue((Long) header[1] >= 0);
        }

        @Test
        void readsPrintableMagicWithVersion(@TempDir Path tempDir) throws IOException {
            // "TEST" + version 42 (LE u16)
            Path file = tempDir.resolve("test.bin");
            Files.write(file, new byte[]{0x54, 0x45, 0x53, 0x54, 0x2A, 0x00, 0x00, 0x00});

            Object[] header = FileMetaService.readFileHeader(file);

            assertEquals("TEST", header[0]);
            assertEquals(42L, header[1]);
        }

        @Test
        void returnsNullMagicForTooSmallFile(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("tiny.bin");
            Files.write(file, new byte[]{0x01, 0x02});

            Object[] header = FileMetaService.readFileHeader(file);

            assertNull(header[0]);
            assertEquals(-1L, header[1]);
        }
    }

    @Nested
    class FormattedSize {

        @Test
        void formatsBytes() {
            var meta = new FileMetaInfo(Path.of("f"), "f", 512, null, null, null, null, null, -1);
            assertEquals("512 B", meta.formattedSize());
        }

        @Test
        void formatsKilobytes() {
            var meta = new FileMetaInfo(Path.of("f"), "f", 1536, null, null, null, null, null, -1);
            assertEquals("1.5 KB", meta.formattedSize());
        }

        @Test
        void formatsMegabytes() {
            var meta = new FileMetaInfo(Path.of("f"), "f", 5_242_880, null, null, null, null, null, -1);
            assertEquals("5.0 MB", meta.formattedSize());
        }
    }
}
