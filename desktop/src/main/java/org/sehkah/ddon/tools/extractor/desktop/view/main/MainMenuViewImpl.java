package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.component.FileTreeCell;

import java.io.IOException;
import java.util.Locale;
import java.util.ResourceBundle;

import static org.sehkah.ddon.tools.extractor.desktop.view.util.FxmlUtil.loadFxml;

/**
 * FXML controller for the main application window.
 * <p>
 * Acts as a thin coordinator between the FXML-injected nodes and three
 * dedicated handlers that encapsulate distinct responsibilities:
 * <ul>
 *   <li>{@link FolderOpenHandler} — folder chooser, drag-and-drop, validation</li>
 *   <li>{@link FileTreeLoader} — async tree scanning, progress bar, result caching</li>
 *   <li>{@link FileTreeSearchHandler} — debounced search, async filtering, result display</li>
 * </ul>
 */
@Slf4j
public class MainMenuViewImpl implements MenuView {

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
    private MenuItem closeMenuItem;
    @FXML
    private Menu openRecentMenu;
    @FXML
    private TextField searchField;
    @FXML
    private Label searchMatchLabel;
    @FXML
    private Label searchValidationLabel;
    @FXML
    private HBox searchBar;

    private ResourceBundle resources;
    private Stage stage;

    // --- Delegated handlers ---
    private FolderOpenHandler folderOpenHandler;
    private FileTreeLoader fileTreeLoader;
    private FileTreeSearchHandler searchHandler;
    private DetailPaneHandler detailPaneHandler;

    public MainMenuViewImpl() {
        this.model = new ApplicationModel();
    }

    public MainMenuViewImpl(ApplicationModel model) {
        this.model = model;
    }

    @Override
    public void start(Stage stage) {
        try {
            resources = ResourceBundle.getBundle("i18n/main-menu", Locale.ENGLISH);
            this.stage = loadFxml("main-menu.fxml", "i18n/main-menu", this, Locale.ENGLISH);
            initializeHandlers();
            setupFileTree();
            setupModelBindings();
            this.stage.centerOnScreen();
            this.stage.setOnCloseRequest(_ -> {
                fileTreeLoader.cancel();
                model.shutdown();
            });
            this.stage.show();
        } catch (IOException e) {
            log.error("Failed to start main menu stage.", e);
            throw new TechnicalException(e);
        }
    }

    /**
     * Creates the handler objects after FXML injection and wires them up.
     */
    private void initializeHandlers() {
        folderOpenHandler = new FolderOpenHandler(model, workspacePane, resources);
        folderOpenHandler.setupDragAndDrop(workspacePane);

        fileTreeLoader = new FileTreeLoader(model, fileTreeView, treeLoadingBar, workspacePane, resources);
        fileTreeLoader.setOnScanCompleted(() -> searchHandler.reset());

        searchHandler = new FileTreeSearchHandler(
                model, fileTreeView, searchField,
                searchMatchLabel, searchValidationLabel,
                fileTreeLoader, resources);
        searchHandler.initialize();

        detailPaneHandler = new DetailPaneHandler(model, fileTreeView, detailPane, workspacePane, resources);
        detailPaneHandler.initialize();
    }

    private void setupFileTree() {
        fileTreeView.setCellFactory(_ -> new FileTreeCell());
        fileTreeView.setShowRoot(true);
    }

    /**
     * Binds model properties to UI elements: pane toggling, toolbar/status labels,
     * close action state, and file tree loading.
     */
    private void setupModelBindings() {
        model.clientRootFolderProperty().addListener((_, _, newPath) -> {
            boolean hasFolder = newPath != null;

            welcomePane.setVisible(!hasFolder);
            welcomePane.setManaged(!hasFolder);
            contentPane.setVisible(hasFolder);
            contentPane.setManaged(hasFolder);

            rootFolderLabel.setText(hasFolder
                    ? newPath.toString()
                    : resources.getString("toolbar.noFolderLoaded"));
            closeMenuItem.setDisable(!hasFolder);

            if (hasFolder) {
                fileTreeLoader.load(newPath);
            } else {
                fileTreeLoader.cancel();
                fileTreeView.setRoot(null);
            }
        });

        statusLabel.textProperty().bind(model.statusMessageProperty());
    }

    // --- FXML action handlers (thin delegates) ---

    @FXML
    private void handleOpenFolder() {
        folderOpenHandler.openViaChooser(stage);
    }

    @FXML
    private void handleClose() {
        fileTreeLoader.cancel();
        searchHandler.reset();
        detailPaneHandler.clear();
        fileTreeLoader.clearState();
        model.setClientRootFolder(null);
        model.setStatusMessage(resources.getString("status.ready"));
    }

    @FXML
    private void handleQuit() {
        fileTreeLoader.cancel();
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

    @Override
    public Stage getStage() {
        return stage;
    }

    @Override
    public void updateProgress(double progress) {
        // Reserved for future use
    }
}
