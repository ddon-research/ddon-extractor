package org.sehkah.ddon.tools.extractor.desktop.model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationModelTest {

    private ApplicationModel model;

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            javafx.application.Platform.startup(latch::countDown);
            assertTrue(latch.await(5, TimeUnit.SECONDS), "JavaFX toolkit init timed out");
        } catch (IllegalStateException _) {
            // Already initialized
        }
    }

    @BeforeEach
    void setUp() {
        model = new ApplicationModel();
    }

    @AfterEach
    void tearDown() {
        model.shutdown();
    }

    @Test
    void clientRootFolderIsNullByDefault() {
        assertNull(model.getClientRootFolder());
    }

    @Test
    void setClientRootFolderUpdatesProperty() {
        Path expected = Path.of("D:/DDON_03040008");

        model.setClientRootFolder(expected);

        assertEquals(expected, model.getClientRootFolder());
    }

    @Test
    void clientRootFolderCanBeResetToNull() {
        model.setClientRootFolder(Path.of("/some/path"));
        model.setClientRootFolder(null);

        assertNull(model.getClientRootFolder());
    }

    @Test
    void statusMessageDefaultsToReady() {
        assertEquals("Ready", model.getStatusMessage());
    }

    @Test
    void setStatusMessageUpdatesProperty() {
        model.setStatusMessage("Loading...");

        assertEquals("Loading...", model.getStatusMessage());
    }

    @Test
    void shutdownIsIdempotent() {
        model.shutdown();
        assertDoesNotThrow(() -> model.shutdown());
    }
}
