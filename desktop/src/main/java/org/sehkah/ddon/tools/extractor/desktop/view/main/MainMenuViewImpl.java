package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;
import org.sehkah.ddon.tools.extractor.desktop.service.ClientRootFolderService;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;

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
 * Manages the menu bar, toolbar, welcome pane, content pane, and status bar.
 * Handles opening DDON client root folders via menu action and drag-and-drop.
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
    private VBox contentPane;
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
        log.debug("Starting main menu stage");
        try {
            resources = ResourceBundle.getBundle("i18n/main-menu", Locale.ENGLISH);
            this.stage = loadFxml("main-menu.fxml", "i18n/main-menu", this, Locale.ENGLISH);
            setupDragAndDrop();
            setupModelBindings();
            this.stage.centerOnScreen();
            this.stage.setOnCloseRequest(_ -> {
                log.debug("Close request received");
                model.shutdown();
            });
            this.stage.show();
        } catch (IOException e) {
            log.error("Failed to start main menu stage.", e);
            throw new TechnicalException(e);
        }
        log.debug("Main menu stage started");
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
        });

        statusLabel.textProperty().bind(model.statusMessageProperty());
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
        model.setClientRootFolder(null);
        model.setStatusMessage(resources.getString("status.ready"));
        log.info("Closed current folder");
    }

    @FXML
    private void handleQuit() {
        log.debug("Quit requested");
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
     *
     * @param path the candidate folder path
     * @return true if the folder was successfully validated and opened
     */
    private boolean tryOpenFolder(Path path) {
        log.info("Attempting to open folder: {}", path);

        Optional<Path> resolved = ClientRootFolderService.resolve(path);
        if (resolved.isPresent()) {
            Path clientRoot = resolved.get();
            model.setClientRootFolder(clientRoot);
            model.setStatusMessage(resources.getString("status.folderOpened")
                    .replace("{0}", clientRoot.toString()));
            log.info("Successfully opened client root folder: {}", clientRoot);
            return true;
        }

        // Show validation error to user
        Optional<String> error = ClientRootFolderService.getValidationError(path);
        String errorMessage = error.orElse("Unknown validation error for path: %s".formatted(path));
        log.warn("Invalid folder selected: {}", errorMessage);
        model.setStatusMessage(resources.getString("status.invalidFolder"));

        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(resources.getString("dialog.invalidFolder.title"));
        alert.setHeaderText(resources.getString("dialog.invalidFolder.header"));
        alert.setContentText(errorMessage);
        alert.initOwner(stage);
        alert.showAndWait();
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
