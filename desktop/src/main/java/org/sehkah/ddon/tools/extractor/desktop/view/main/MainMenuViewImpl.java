package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;
import org.sehkah.ddon.tools.extractor.desktop.service.ClientRootFolderService;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeScanTask;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.component.FileTreeCell;
import org.sehkah.ddon.tools.extractor.desktop.view.component.ToastNotification;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

import static org.sehkah.ddon.tools.extractor.desktop.view.util.FxmlUtil.loadFxml;

/**
 * FXML controller and view implementation for the main application window.
 * <p>
 * Manages the menu bar, toolbar, welcome pane, content pane (file tree + detail),
 * status bar, and toast notifications. Handles opening DDON client root folders
 * via menu action and drag-and-drop, and populates the file tree asynchronously
 * using JavaFX {@link javafx.concurrent.Task} with property bindings for progress.
 */
@Slf4j
public class MainMenuViewImpl implements MenuView {

    /**
     * Minimum duration the progress bar stays visible so the user perceives it,
     * even when the background scan completes faster than a single frame.
     */
    private static final Duration MIN_PROGRESS_VISIBLE = Duration.millis(600);
    private final ApplicationModel model;
    // --- FXML-injected nodes ---
    @FXML
    private BorderPane root;
    @FXML
    private StackPane workspacePane;
    @FXML
    private VBox welcomePane;
    @FXML
    private SplitPane contentPane;
    @FXML
    private TreeView<FileTreeEntry> fileTreeView;
    @FXML
    private ProgressBar treeLoadingBar;
    @FXML
    private StackPane detailPane;
    @FXML
    private Label rootFolderLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label folderStatusLabel;
    @FXML
    private MenuItem closeMenuItem;
    @FXML
    private Menu openRecentMenu;
    private ResourceBundle resources;
    private Stage stage;
    /**
     * Reference to the currently running file tree scan task, if any.
     * Used to cancel a previous scan when a new folder is opened.
     */
    private FileTreeScanTask activeTreeScanTask;

    public MainMenuViewImpl() {
        this.model = new ApplicationModel();
    }

    public MainMenuViewImpl(ApplicationModel model) {
        this.model = model;
    }

    private static boolean containsDirectory(List<File> files) {
        return files.stream().anyMatch(File::isDirectory);
    }

    @Override
    public void start(Stage stage) {
        try {
            resources = ResourceBundle.getBundle("i18n/main-menu", Locale.ENGLISH);
            this.stage = loadFxml("main-menu.fxml", "i18n/main-menu", this, Locale.ENGLISH);
            setupFileTree();
            setupDragAndDrop();
            setupModelBindings();
            this.stage.centerOnScreen();
            this.stage.setOnCloseRequest(_ -> {
                cancelActiveTask();
                model.shutdown();
            });
            this.stage.show();
        } catch (IOException e) {
            log.error("Failed to start main menu stage.", e);
            throw new TechnicalException(e);
        }
    }

    /**
     * Configures the file tree view with a custom cell factory.
     */
    private void setupFileTree() {
        fileTreeView.setCellFactory(_ -> new FileTreeCell());
        fileTreeView.setShowRoot(true);
    }

    /**
     * Binds UI elements to the ApplicationModel properties.
     */
    private void setupModelBindings() {
        model.clientRootFolderProperty().addListener((_, _, newPath) -> {
            boolean hasFolder = newPath != null;

            // Toggle welcome vs content pane
            welcomePane.setVisible(!hasFolder);
            welcomePane.setManaged(!hasFolder);
            contentPane.setVisible(hasFolder);
            contentPane.setManaged(hasFolder);

            // Update toolbar label
            rootFolderLabel.setText(hasFolder
                    ? newPath.toString()
                    : resources.getString("toolbar.noFolderLoaded"));

            // Update status bar
            folderStatusLabel.setText(hasFolder ? newPath.toString() : "");

            // Enable/disable close action
            closeMenuItem.setDisable(!hasFolder);

            // Load or clear the file tree
            if (hasFolder) {
                loadFileTree(newPath);
            } else {
                cancelActiveTask();
                fileTreeView.setRoot(null);
            }
        });

        statusLabel.textProperty().bind(model.statusMessageProperty());
    }

    /**
     * Creates a {@link FileTreeScanTask}, binds the progress bar to its progress property,
     * registers lifecycle callbacks ({@code onSucceeded}, {@code onFailed}), and submits
     * it to the model's background executor.
     * <p>
     * Any previously running scan task is cancelled first.
     */
    private void loadFileTree(Path clientRootFolder) {
        cancelActiveTask();

        FileTreeScanTask task = new FileTreeScanTask(clientRootFolder);

        // Show progress bar and bind to task progress
        treeLoadingBar.progressProperty().bind(task.progressProperty());
        treeLoadingBar.setOpacity(1.0);

        // Bind status bar to task message during scan
        model.statusMessageProperty().bind(task.messageProperty());

        task.setOnSucceeded(_ -> {
            FileTreeEntry treeRoot = task.getValue();
            // Show the bar as full during the brief pause
            treeLoadingBar.progressProperty().unbind();
            treeLoadingBar.setProgress(1.0);
            model.statusMessageProperty().unbind();
            PauseTransition pause = new PauseTransition(MIN_PROGRESS_VISIBLE);
            pause.setOnFinished(_ -> {
                treeLoadingBar.setOpacity(0.0);
                treeLoadingBar.setProgress(0);
                activeTreeScanTask = null;
                populateTreeView(treeRoot);
                model.setFileTreeRoot(treeRoot);
                model.setStatusMessage(resources.getString("status.folderOpened")
                        .replace("{0}", clientRootFolder.toString()));
                ToastNotification.show(workspacePane,
                        resources.getString("toast.treeLoaded"),
                        ToastNotification.Level.SUCCESS);
            });
            pause.play();
        });

        task.setOnFailed(_ -> {
            Throwable ex = task.getException();
            log.error("File tree scan failed for: {}", clientRootFolder, ex);
            unbindTaskProperties();
            model.setStatusMessage(resources.getString("status.treeScanFailed"));
            ToastNotification.show(workspacePane,
                    resources.getString("toast.treeScanFailed")
                            .replace("{0}", ex.getMessage()),
                    ToastNotification.Level.ERROR);
        });

        task.setOnCancelled(_ -> {
            unbindTaskProperties();
            model.setStatusMessage(resources.getString("status.ready"));
        });

        activeTreeScanTask = task;
        model.executeTask(task);
    }

    /**
     * Unbinds the progress bar and status message from the completed/cancelled task
     * and hides the loading indicator.
     */
    private void unbindTaskProperties() {
        treeLoadingBar.progressProperty().unbind();
        treeLoadingBar.setProgress(0);
        treeLoadingBar.setOpacity(0.0);
        model.statusMessageProperty().unbind();
        activeTreeScanTask = null;
    }

    /**
     * Cancels any currently running file tree scan task.
     */
    private void cancelActiveTask() {
        if (activeTreeScanTask != null && activeTreeScanTask.isRunning()) {
            activeTreeScanTask.cancel();
        }
    }

    /**
     * Converts the {@link FileTreeEntry} hierarchy into JavaFX {@link TreeItem} nodes
     * and sets the tree root. The root and first-level directories are expanded by default.
     */
    private void populateTreeView(FileTreeEntry rootEntry) {
        TreeItem<FileTreeEntry> rootItem = createTreeItem(rootEntry, true);
        rootItem.setExpanded(true);
        fileTreeView.setRoot(rootItem);
    }

    /**
     * Recursively creates a {@link TreeItem} from a {@link FileTreeEntry}.
     *
     * @param entry            the entry to convert
     * @param expandFirstLevel whether to expand this node's direct children
     */
    private TreeItem<FileTreeEntry> createTreeItem(FileTreeEntry entry, boolean expandFirstLevel) {
        TreeItem<FileTreeEntry> item = new TreeItem<>(entry);
        if (entry.directory()) {
            for (FileTreeEntry child : entry.children()) {
                item.getChildren().add(createTreeItem(child, false));
            }
            if (expandFirstLevel) {
                item.setExpanded(true);
            }
        }
        return item;
    }

    /**
     * Configures drag-and-drop support on the workspace pane.
     * Accepts directories dropped from the OS file manager.
     */
    private void setupDragAndDrop() {
        workspacePane.setOnDragOver(this::handleDragOver);
        workspacePane.setOnDragDropped(this::handleDragDropped);
    }

    private void handleDragOver(DragEvent event) {
        Dragboard dragboard = event.getDragboard();
        if (dragboard.hasFiles() && containsDirectory(dragboard.getFiles())) {
            event.acceptTransferModes(TransferMode.LINK);
        }
        event.consume();
    }

    private void handleDragDropped(DragEvent event) {
        Dragboard dragboard = event.getDragboard();
        boolean success = false;
        if (dragboard.hasFiles()) {
            Optional<File> directory = dragboard.getFiles().stream()
                    .filter(File::isDirectory)
                    .findFirst();
            if (directory.isPresent()) {
                success = tryOpenFolder(directory.get().toPath());
            }
        }
        event.setDropCompleted(success);
        event.consume();
    }

    // --- FXML action handlers ---

    @FXML
    private void handleOpenFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(resources.getString("menu.file.openFolder"));
        File selectedDir = chooser.showDialog(stage);
        if (selectedDir != null) {
            tryOpenFolder(selectedDir.toPath());
        }
    }

    @FXML
    private void handleClose() {
        cancelActiveTask();
        model.setClientRootFolder(null);
        model.setFileTreeRoot(null);
        model.setStatusMessage(resources.getString("status.ready"));
    }

    @FXML
    private void handleQuit() {
        cancelActiveTask();
        model.shutdown();
        stage.close();
    }

    @FXML
    private void handleAbout() {
        Alert about = new Alert(Alert.AlertType.INFORMATION);
        about.setTitle(resources.getString("dialog.about.title"));
        about.setHeaderText(resources.getString("dialog.about.header"));
        about.setContentText(resources.getString("dialog.about.content"));
        about.initOwner(stage);
        about.showAndWait();
    }

    // --- Folder opening logic ---

    /**
     * Attempts to validate and open a DDON client root folder.
     * Uses toast notifications instead of blocking dialogs for error feedback.
     *
     * @param path the candidate folder path
     * @return true if the folder was successfully validated and opened
     */
    private boolean tryOpenFolder(Path path) {
        Optional<Path> resolved = ClientRootFolderService.resolve(path);
        if (resolved.isPresent()) {
            Path clientRoot = resolved.get();
            model.setClientRootFolder(clientRoot);
            return true;
        }

        // Show validation error as toast
        Optional<String> error = ClientRootFolderService.getValidationError(path);
        String errorMessage = error.orElse("Unknown validation error for path: %s".formatted(path));
        log.warn("Invalid folder selected: {}", errorMessage);
        model.setStatusMessage(resources.getString("status.invalidFolder"));

        ToastNotification.show(workspacePane, errorMessage, ToastNotification.Level.WARNING);
        return false;
    }

    @Override
    public Stage getStage() {
        return stage;
    }

    @Override
    public void updateProgress(double progress) {
        // Reserved for future use (e.g. progress bar in status bar)
    }
}
