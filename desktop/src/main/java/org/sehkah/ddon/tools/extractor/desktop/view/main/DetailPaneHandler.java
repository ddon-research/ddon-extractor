package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.scene.control.TreeView;
import javafx.scene.layout.StackPane;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.service.FileMetaInfo;
import org.sehkah.ddon.tools.extractor.desktop.service.FileMetaService;
import org.sehkah.ddon.tools.extractor.desktop.service.FileMetaTask;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;
import org.sehkah.ddon.tools.extractor.desktop.view.component.ToastNotification;
import org.sehkah.ddon.tools.extractor.desktop.view.detail.FileMetaPanel;

import java.io.IOException;
import java.util.ResourceBundle;

/**
 * Manages the right-side detail pane: listens to {@link TreeView} selection changes,
 * resolves quick metadata on the FX thread, and submits a {@link FileMetaTask} for
 * expensive fields (SHA-256, file header) on the background executor.
 * <p>
 * Cancels any running meta task when the selection changes or the folder is closed.
 * Populates a {@link FileMetaPanel} that is embedded inside the detail {@link StackPane}.
 */
@Slf4j
public final class DetailPaneHandler {

    private final ApplicationModel model;
    private final TreeView<FileTreeEntry> fileTreeView;
    private final StackPane detailPane;
    private final StackPane toastContainer;
    private final ResourceBundle resources;
    private final FileMetaPanel metaPanel;

    private FileMetaTask activeMetaTask;

    public DetailPaneHandler(ApplicationModel model,
                             TreeView<FileTreeEntry> fileTreeView,
                             StackPane detailPane,
                             StackPane toastContainer,
                             ResourceBundle resources) {
        this.model = model;
        this.fileTreeView = fileTreeView;
        this.detailPane = detailPane;
        this.toastContainer = toastContainer;
        this.resources = resources;
        this.metaPanel = new FileMetaPanel(resources);
    }

    /**
     * Wires up the selection listener and adds the meta panel to the detail pane.
     * Call once after FXML injection.
     */
    public void initialize() {
        // Replace the placeholder content with the meta panel
        detailPane.getChildren().setAll(metaPanel.getNode());

        fileTreeView.getSelectionModel().selectedItemProperty().addListener((_, _, newItem) -> {
            cancelActiveTask();

            if (newItem == null || newItem.getValue() == null || newItem.getValue().directory()) {
                metaPanel.clear();
                return;
            }

            FileTreeEntry entry = newItem.getValue();
            handleFileSelection(entry);
        });
    }

    /**
     * Clears the detail pane. Called when the folder is closed.
     */
    public void clear() {
        cancelActiveTask();
        metaPanel.clear();
    }

    private void handleFileSelection(FileTreeEntry entry) {
        try {
            // Quick metadata — no heavy I/O, safe on FX thread
            FileMetaInfo quickMeta = FileMetaService.resolveQuickMeta(entry.path());
            metaPanel.showMeta(quickMeta);

            // Submit expensive computation on background thread
            FileMetaTask task = new FileMetaTask(quickMeta);

            task.setOnSucceeded(_ -> {
                activeMetaTask = null;
                FileMetaInfo fullMeta = task.getValue();
                if (fullMeta != null) {
                    metaPanel.updateExpensiveFields(fullMeta);
                }
            });

            task.setOnFailed(_ -> {
                activeMetaTask = null;
                Throwable ex = task.getException();
                log.error("Failed to compute metadata for: {}", entry.path(), ex);
                ToastNotification.show(toastContainer,
                        resources.getString("detail.meta.computeFailed"),
                        ToastNotification.Level.ERROR);
            });

            task.setOnCancelled(_ -> {
                activeMetaTask = null;
                log.debug("Meta task cancelled for: {}", entry.path().getFileName());
            });

            activeMetaTask = task;
            model.executeTask(task);

        } catch (IOException e) {
            log.error("Failed to resolve quick metadata for: {}", entry.path(), e);
            metaPanel.clear();
            ToastNotification.show(toastContainer,
                    resources.getString("detail.meta.computeFailed"),
                    ToastNotification.Level.ERROR);
        }
    }

    private void cancelActiveTask() {
        if (activeMetaTask != null && activeMetaTask.isRunning()) {
            activeMetaTask.cancel(true);
            activeMetaTask = null;
        }
    }
}
