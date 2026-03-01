package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.service.*;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;
import org.sehkah.ddon.tools.extractor.desktop.view.component.ToastNotification;
import org.sehkah.ddon.tools.extractor.desktop.view.detail.FileMetaPanel;
import org.sehkah.ddon.tools.extractor.desktop.view.detail.ResourceContentPanel;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ResourceBundle;

/**
 * Manages the right-side detail pane: listens to {@link TreeView} selection changes,
 * resolves quick metadata on the FX thread, submits background tasks for expensive
 * metadata and resource deserialization, and coordinates the {@link FileMetaPanel}
 * and {@link ResourceContentPanel}.
 * <p>
 * Layout: a {@link ScrollPane} wrapping a {@link VBox} containing the meta panel
 * on top and the content panel below. The content panel is hidden until the user
 * clicks "View Content" or double-clicks a recognized file.
 */
@Slf4j
public final class DetailPaneHandler {

    private final ApplicationModel model;
    private final TreeView<FileTreeEntry> fileTreeView;
    private final StackPane detailPane;
    private final StackPane toastContainer;
    private final ResourceBundle resources;
    private final FileMetaPanel metaPanel;
    private final ResourceContentPanel contentPanel;
    private final ResourceDeserializationService deserializationService;

    private FileMetaTask activeMetaTask;
    private ResourceViewTask activeViewTask;
    private Path currentFilePath;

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
        this.contentPanel = new ResourceContentPanel(resources);
        this.deserializationService = new ResourceDeserializationService();
    }

    /**
     * Wires up the selection listener, double-click handler, and View Content
     * button callback. Builds the detail pane layout.
     * Call once after FXML injection.
     */
    public void initialize() {
        // Build layout: meta panel + content panel in a scrollable VBox
        VBox detailContent = new VBox();
        detailContent.getChildren().addAll(metaPanel.getNode(), contentPanel.getNode());
        VBox.setVgrow(contentPanel.getNode(), Priority.ALWAYS);

        ScrollPane scrollPane = new ScrollPane(detailContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        detailPane.getChildren().setAll(scrollPane);

        // Wire "View Content" button in the meta panel
        metaPanel.setOnViewContent(this::triggerViewContent);

        // Selection listener
        fileTreeView.getSelectionModel().selectedItemProperty().addListener((_, _, newItem) -> {
            cancelAllTasks();
            contentPanel.clear();

            if (newItem == null || newItem.getValue() == null || newItem.getValue().directory()) {
                metaPanel.clear();
                currentFilePath = null;
                return;
            }

            FileTreeEntry entry = newItem.getValue();
            currentFilePath = entry.path();
            handleFileSelection(entry);
        });

        // Double-click handler for recognized files
        fileTreeView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && event.getButton() == MouseButton.PRIMARY) {
                var selected = fileTreeView.getSelectionModel().getSelectedItem();
                if (selected != null && selected.getValue() != null
                        && !selected.getValue().directory()
                        && selected.getValue().recognized()) {
                    triggerViewContent();
                }
            }
        });
    }

    /**
     * Clears the detail pane. Called when the folder is closed.
     */
    public void clear() {
        cancelAllTasks();
        metaPanel.clear();
        contentPanel.clear();
        currentFilePath = null;
        deserializationService.clearCache();
    }

    private void handleFileSelection(FileTreeEntry entry) {
        try {
            FileMetaInfo quickMeta = FileMetaService.resolveQuickMeta(entry.path());
            metaPanel.showMeta(quickMeta);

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

    private void triggerViewContent() {
        if (currentFilePath == null) {
            return;
        }
        Path clientRoot = model.getClientRootFolder();
        if (clientRoot == null) {
            return;
        }

        cancelViewTask();
        contentPanel.showLoading();

        ResourceViewTask task = new ResourceViewTask(currentFilePath, clientRoot, deserializationService);

        task.setOnSucceeded(_ -> {
            activeViewTask = null;
            DeserializationResult result = task.getValue();
            if (result != null) {
                contentPanel.showContent(result);
            } else {
                contentPanel.showError(resources.getString("detail.content.noDeserializer"));
            }
        });

        task.setOnFailed(_ -> {
            activeViewTask = null;
            Throwable ex = task.getException();
            log.error("Deserialization failed for: {}", currentFilePath, ex);
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            contentPanel.showError(message);
            ToastNotification.show(toastContainer,
                    resources.getString("toast.deserializationFailed"),
                    ToastNotification.Level.ERROR);
        });

        task.setOnCancelled(_ -> {
            activeViewTask = null;
            log.debug("View task cancelled for: {}", currentFilePath.getFileName());
        });

        activeViewTask = task;
        model.executeTask(task);
    }

    private void cancelAllTasks() {
        cancelMetaTask();
        cancelViewTask();
    }

    private void cancelMetaTask() {
        if (activeMetaTask != null && activeMetaTask.isRunning()) {
            activeMetaTask.cancel(true);
            activeMetaTask = null;
        }
    }

    private void cancelViewTask() {
        if (activeViewTask != null && activeViewTask.isRunning()) {
            activeViewTask.cancel(true);
            activeViewTask = null;
        }
    }
}
