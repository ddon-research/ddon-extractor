package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.animation.PauseTransition;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeScanTask;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeScanTask.ScanResult;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;
import org.sehkah.ddon.tools.extractor.desktop.view.component.ToastNotification;

import java.nio.file.Path;
import java.util.ResourceBundle;

/**
 * Manages asynchronous file tree scanning: creates the {@link FileTreeScanTask},
 * binds the progress bar, handles success/failure/cancellation callbacks, and
 * stores the result in the model.
 * <p>
 * On success the pre-built {@link TreeItem} hierarchy (constructed on the
 * background thread) is set directly as the TreeView root — no FX-thread
 * tree construction is needed.
 */
@Slf4j
public final class FileTreeLoader {

    /**
     * Minimum duration the progress bar stays visible so the user perceives it,
     * even when the background scan completes faster than a single frame.
     */
    private static final Duration MIN_PROGRESS_VISIBLE = Duration.millis(600);

    private final ApplicationModel model;
    private final TreeView<FileTreeEntry> fileTreeView;
    private final ProgressBar treeLoadingBar;
    private final StackPane toastContainer;
    private final ResourceBundle resources;

    private FileTreeScanTask activeTask;

    /**
     * Cached pre-built TreeItem root for the full (unfiltered) tree.
     * Used to restore the tree instantly when clearing a search filter.
     */
    private TreeItem<FileTreeEntry> fullTreeItemRoot;

    /**
     * Callback invoked on the FX thread after a scan completes successfully.
     * The main view uses this to reset search state.
     */
    private Runnable onScanCompleted;

    public FileTreeLoader(ApplicationModel model,
                          TreeView<FileTreeEntry> fileTreeView,
                          ProgressBar treeLoadingBar,
                          StackPane toastContainer,
                          ResourceBundle resources) {
        this.model = model;
        this.fileTreeView = fileTreeView;
        this.treeLoadingBar = treeLoadingBar;
        this.toastContainer = toastContainer;
        this.resources = resources;
    }

    /**
     * Sets a callback invoked on the FX thread after a scan completes successfully.
     */
    public void setOnScanCompleted(Runnable callback) {
        this.onScanCompleted = callback;
    }

    /**
     * Returns the cached full TreeItem root, or null if no tree has been loaded.
     */
    public TreeItem<FileTreeEntry> getFullTreeItemRoot() {
        return fullTreeItemRoot;
    }

    /**
     * Starts an asynchronous file tree scan for the given client root folder.
     * Cancels any previously running scan first.
     */
    public void load(Path clientRootFolder) {
        cancel();

        FileTreeScanTask task = new FileTreeScanTask(clientRootFolder);

        treeLoadingBar.progressProperty().bind(task.progressProperty());
        treeLoadingBar.setOpacity(1.0);
        model.statusMessageProperty().bind(task.messageProperty());

        task.setOnSucceeded(_ -> {
            ScanResult result = task.getValue();
            treeLoadingBar.progressProperty().unbind();
            treeLoadingBar.setProgress(1.0);
            model.statusMessageProperty().unbind();

            PauseTransition pause = new PauseTransition(MIN_PROGRESS_VISIBLE);
            pause.setOnFinished(_ -> {
                treeLoadingBar.setOpacity(0.0);
                treeLoadingBar.setProgress(0);
                activeTask = null;

                model.setFileTreeRoot(result.fileTreeRoot());
                model.setSearchIndex(result.searchIndex());
                fullTreeItemRoot = result.treeItemRoot();
                fileTreeView.setRoot(fullTreeItemRoot);

                if (onScanCompleted != null) {
                    onScanCompleted.run();
                }

                model.setStatusMessage(resources.getString("status.folderOpened")
                        .replace("{0}", clientRootFolder.toString()));
                ToastNotification.show(toastContainer,
                        resources.getString("toast.treeLoaded"),
                        ToastNotification.Level.SUCCESS);
            });
            pause.play();
        });

        task.setOnFailed(_ -> {
            Throwable ex = task.getException();
            log.error("File tree scan failed for: {}", clientRootFolder, ex);
            unbindAndHideProgress();
            model.setStatusMessage(resources.getString("status.treeScanFailed"));
            ToastNotification.show(toastContainer,
                    resources.getString("toast.treeScanFailed")
                            .replace("{0}", ex.getMessage()),
                    ToastNotification.Level.ERROR);
        });

        task.setOnCancelled(_ -> {
            unbindAndHideProgress();
            model.setStatusMessage(resources.getString("status.ready"));
        });

        activeTask = task;
        model.executeTask(task);
    }

    /**
     * Cancels any currently running scan task.
     */
    public void cancel() {
        if (activeTask != null && activeTask.isRunning()) {
            activeTask.cancel();
        }
    }

    /**
     * Clears all tree-related cached state. Called when closing a folder.
     */
    public void clearState() {
        fullTreeItemRoot = null;
        model.setFileTreeRoot(null);
        model.setSearchIndex(null);
    }

    private void unbindAndHideProgress() {
        treeLoadingBar.progressProperty().unbind();
        treeLoadingBar.setProgress(0);
        treeLoadingBar.setOpacity(0.0);
        model.statusMessageProperty().unbind();
        activeTask = null;
    }
}
