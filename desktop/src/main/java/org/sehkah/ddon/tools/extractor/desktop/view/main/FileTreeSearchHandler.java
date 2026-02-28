package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeView;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchService.FileSearchIndex;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchTask;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeSearchTask.SearchResult;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

import java.util.ResourceBundle;

/**
 * Manages the file tree search bar: debounced input handling, query validation,
 * asynchronous search task submission, and result display.
 * <p>
 * Uses the pre-built {@link FileSearchIndex} from the model for fast matching.
 * Each keystroke cancels any in-flight search before scheduling a new one after
 * a 300ms debounce delay.
 */
@Slf4j
public final class FileTreeSearchHandler {

    private static final Duration DEBOUNCE_DELAY = Duration.millis(300);

    private final ApplicationModel model;
    private final TreeView<FileTreeEntry> fileTreeView;
    private final TextField searchField;
    private final Label searchMatchLabel;
    private final Label searchValidationLabel;
    private final ResourceBundle resources;

    /**
     * Supplier for the full (unfiltered) TreeItem root, used to restore the tree
     * when the search is cleared.
     */
    private final FileTreeLoader treeLoader;

    private PauseTransition debounce;
    private FileTreeSearchTask activeTask;

    public FileTreeSearchHandler(ApplicationModel model,
                                 TreeView<FileTreeEntry> fileTreeView,
                                 TextField searchField,
                                 Label searchMatchLabel,
                                 Label searchValidationLabel,
                                 FileTreeLoader treeLoader,
                                 ResourceBundle resources) {
        this.model = model;
        this.fileTreeView = fileTreeView;
        this.searchField = searchField;
        this.searchMatchLabel = searchMatchLabel;
        this.searchValidationLabel = searchValidationLabel;
        this.treeLoader = treeLoader;
        this.resources = resources;
    }

    /**
     * Wires up the search field listener and debounce timer.
     * Call once after FXML injection.
     */
    public void initialize() {
        debounce = new PauseTransition(DEBOUNCE_DELAY);
        debounce.setOnFinished(_ -> submitSearchTask());

        searchField.textProperty().addListener((_, _, newValue) -> {
            String query = newValue == null ? "" : newValue.trim();

            cancelActiveTask();

            if (query.isEmpty()) {
                debounce.stop();
                clearSearch();
                return;
            }

            if (!FileTreeSearchService.isQueryValid(query)) {
                debounce.stop();
                showValidation(resources.getString("search.tooShort"));
                restoreFullTree();
                return;
            }

            hideValidation();
            debounce.playFromStart();
        });
    }

    /**
     * Resets the search field and all related state.
     */
    public void reset() {
        cancelActiveTask();
        searchField.clear();
        searchMatchLabel.setText("");
        hideValidation();
    }

    private void submitSearchTask() {
        FileTreeEntry fullTree = model.getFileTreeRoot();
        FileSearchIndex index = model.getSearchIndex();
        if (fullTree == null || index == null) {
            return;
        }

        String query = searchField.getText().trim();
        if (!FileTreeSearchService.isQueryValid(query)) {
            return;
        }

        cancelActiveTask();

        FileTreeSearchTask task = new FileTreeSearchTask(fullTree, index, query);

        task.setOnSucceeded(_ -> {
            activeTask = null;
            SearchResult result = task.getValue();
            if (result == null) {
                return;
            }

            if (result.treeItemRoot() == null) {
                fileTreeView.setRoot(null);
                searchMatchLabel.setText(resources.getString("search.noMatches"));
                searchMatchLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #d32f2f;");
            } else {
                searchMatchLabel.setText(resources.getString("search.matchCount")
                        .replace("{0}", String.valueOf(result.matchCount()))
                        .replace("{1}", String.valueOf(result.totalCount())));
                searchMatchLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");
                fileTreeView.setRoot(result.treeItemRoot());
            }
        });

        task.setOnFailed(_ -> {
            activeTask = null;
            Throwable ex = task.getException();
            if (ex instanceof InterruptedException) {
                log.debug("Search task was interrupted (cancelled)");
            } else {
                log.error("Search task failed for query: '{}'", query, ex);
            }
        });

        task.setOnCancelled(_ -> {
            activeTask = null;
            log.debug("Search task cancelled for query: '{}'", query);
        });

        activeTask = task;
        model.executeSearchTask(task);
    }

    private void cancelActiveTask() {
        if (activeTask != null && activeTask.isRunning()) {
            activeTask.cancel(true);
            activeTask = null;
        }
    }

    private void clearSearch() {
        hideValidation();
        restoreFullTree();
    }

    private void restoreFullTree() {
        searchMatchLabel.setText("");
        var fullRoot = treeLoader.getFullTreeItemRoot();
        if (fullRoot != null) {
            fileTreeView.setRoot(fullRoot);
        }
    }

    private void showValidation(String message) {
        searchValidationLabel.setText(message);
        searchValidationLabel.setVisible(true);
        searchValidationLabel.setManaged(true);
    }

    private void hideValidation() {
        searchValidationLabel.setVisible(false);
        searchValidationLabel.setManaged(false);
        searchValidationLabel.setText("");
    }
}
