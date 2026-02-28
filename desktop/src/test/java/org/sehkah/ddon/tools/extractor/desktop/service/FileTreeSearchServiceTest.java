package org.sehkah.ddon.tools.extractor.desktop.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService.FileSearchIndex;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class FileTreeSearchServiceTest {

    private static FileTreeEntry file(String name, boolean recognized) {
        return new FileTreeEntry(name, Path.of("/mock/" + name), false, recognized, List.of());
    }

    private static FileTreeEntry dir(String name, FileTreeEntry... children) {
        return new FileTreeEntry(name, Path.of("/mock/" + name), true, true, List.of(children));
    }

    @Nested
    class CountSignificantChars {

        @Test
        void countsOnlyNonWildcardNonWhitespace() {
            assertEquals(4, FileTreeSearchService.countSignificantChars("*.tex"));
        }

        @Test
        void excludesAsterisksAndSpaces() {
            assertEquals(4, FileTreeSearchService.countSignificantChars("*om53*"));
        }

        @Test
        void returnsZeroForNullOrEmpty() {
            assertEquals(0, FileTreeSearchService.countSignificantChars(null));
            assertEquals(0, FileTreeSearchService.countSignificantChars(""));
        }

        @Test
        void returnsZeroForOnlyWildcards() {
            assertEquals(0, FileTreeSearchService.countSignificantChars("***"));
        }
    }

    @Nested
    class IsQueryValid {

        @Test
        void acceptsThreeOrMoreSignificantChars() {
            assertTrue(FileTreeSearchService.isQueryValid("*.tex"));
            assertTrue(FileTreeSearchService.isQueryValid("rom"));
        }

        @Test
        void rejectsTooFewSignificantChars() {
            assertFalse(FileTreeSearchService.isQueryValid("*.t"));
            assertFalse(FileTreeSearchService.isQueryValid("**"));
            assertFalse(FileTreeSearchService.isQueryValid("ab"));
        }
    }

    @Nested
    class CompileGlobPattern {

        @Test
        void wildcardMatchesAnySequence() {
            Pattern pattern = FileTreeSearchService.compileGlobPattern("*.tex");

            assertTrue(pattern.matcher("enemy.tex").matches());
            assertTrue(pattern.matcher("MAP_TILE.TEX").matches());
            assertFalse(pattern.matcher("enemy.arc").matches());
        }

        @Test
        void middleWildcardMatchesSubstring() {
            Pattern pattern = FileTreeSearchService.compileGlobPattern("*om53*");

            assertTrue(pattern.matcher("rom5300_data.arc").matches());
            assertFalse(pattern.matcher("rom4400_data.arc").matches());
        }

        @Test
        void escapesRegexMetaCharacters() {
            Pattern pattern = FileTreeSearchService.compileGlobPattern("file.name[1]");

            assertTrue(pattern.matcher("file.name[1]").matches());
            assertFalse(pattern.matcher("filenameX1Y").matches());
        }
    }

    @Nested
    class FilterTree {

        @Test
        void retainsMatchingFilesAndTheirAncestors() throws InterruptedException {
            FileTreeEntry enemyTex = file("enemy.tex", true);
            FileTreeEntry playerTex = file("player.tex", true);
            FileTreeEntry tree = dir("root",
                    dir("textures", enemyTex, playerTex, file("readme.txt", false)),
                    dir("models", file("sword.mod", true))
            );

            Set<Path> matching = Set.of(enemyTex.path(), playerTex.path());
            FileTreeEntry filtered = FileTreeSearchService.filterTree(tree, matching);

            assertNotNull(filtered);
            assertEquals("root", filtered.name());
            assertEquals(1, filtered.children().size());
            assertEquals("textures", filtered.children().getFirst().name());
            assertEquals(2, filtered.children().getFirst().children().size());
        }

        @Test
        void returnsNullWhenNoMatches() throws InterruptedException {
            FileTreeEntry tree = dir("root", file("readme.txt", false));

            FileTreeEntry filtered = FileTreeSearchService.filterTree(tree, Set.of());

            assertNull(filtered);
        }

        @Test
        void prunesEmptyDirectoryBranches() throws InterruptedException {
            FileTreeEntry mapTex = file("map.tex", true);
            FileTreeEntry tree = dir("root",
                    dir("empty", file("readme.txt", false)),
                    dir("data", mapTex)
            );

            Set<Path> matching = Set.of(mapTex.path());
            FileTreeEntry filtered = FileTreeSearchService.filterTree(tree, matching);

            assertNotNull(filtered);
            assertEquals(1, filtered.children().size());
            assertEquals("data", filtered.children().getFirst().name());
        }
    }

    @Nested
    class CountFiles {

        @Test
        void countsOnlyLeafFiles() {
            FileTreeEntry tree = dir("root",
                    dir("sub", file("a.tex", true), file("b.tex", true)),
                    file("c.arc", true)
            );

            assertEquals(3, FileTreeSearchService.countFiles(tree));
        }

        @Test
        void returnsZeroForNull() {
            assertEquals(0, FileTreeSearchService.countFiles(null));
        }
    }

    @Nested
    class FileSearchIndexTest {

        @Test
        void buildsIndexWithCorrectFileCount() {
            FileTreeEntry tree = dir("root",
                    dir("sub", file("a.tex", true), file("b.arc", true)),
                    file("c.mod", true)
            );

            FileSearchIndex index = FileSearchIndex.build(tree);

            assertEquals(3, index.totalFileCount());
        }

        @Test
        void findMatchingPathsReturnsMatchesForGlob() throws InterruptedException {
            FileTreeEntry aTex = file("a.tex", true);
            FileTreeEntry bArc = file("b.arc", true);
            FileTreeEntry tree = dir("root", aTex, bArc);

            FileSearchIndex index = FileSearchIndex.build(tree);
            Pattern pattern = FileTreeSearchService.compileGlobPattern("*.tex");
            Set<Path> matches = index.findMatchingPaths(pattern);

            assertEquals(1, matches.size());
            assertTrue(matches.contains(aTex.path()));
        }

        @Test
        void findMatchingPathsReturnsEmptyForNoMatches() throws InterruptedException {
            FileTreeEntry tree = dir("root", file("a.arc", true));

            FileSearchIndex index = FileSearchIndex.build(tree);
            Pattern pattern = FileTreeSearchService.compileGlobPattern("*.tex");
            Set<Path> matches = index.findMatchingPaths(pattern);

            assertTrue(matches.isEmpty());
        }
    }
}
