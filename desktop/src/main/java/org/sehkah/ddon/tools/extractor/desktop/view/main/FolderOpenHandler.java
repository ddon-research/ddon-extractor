package org.sehkah.ddon.tools.extractor.desktop.view.main;

import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.service.ClientRootFolderService;
import org.sehkah.ddon.tools.extractor.desktop.view.component.ToastNotification;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Handles all folder-opening interactions: menu action, drag-and-drop,
 * and validation with toast feedback.
 * <p>
 * Validates candidate folders via {@link ClientRootFolderService} and
 * updates the {@link ApplicationModel#clientRootFolderProperty()} on success.
 */
@Slf4j
public final class FolderOpenHandler {
    private final ApplicationModel model;
    private final StackPane toastContainer;
    private final ResourceBundle resources;

    public FolderOpenHandler(ApplicationModel model, StackPane toastContainer, ResourceBundle resources) {
        this.model = model;
        this.toastContainer = toastContainer;
        this.resources = resources;
    }

    private static boolean containsDirectory(List<File> files) {
        return files.stream().anyMatch(File::isDirectory);
    }

    /**
     * Shows a {@link DirectoryChooser} and opens the selected folder.
     *
     * @param ownerStage the owner stage for the chooser dialog
     */
    public void openViaChooser(Stage ownerStage) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(resources.getString("menu.file.openFolder"));
        File selectedDir = chooser.showDialog(ownerStage);
        if (selectedDir != null) {
            tryOpen(selectedDir.toPath());
        }
    }

    /**
     * Configures drag-and-drop support on the given pane.
     * Accepts directories dropped from the OS file manager.
     */
    public void setupDragAndDrop(StackPane dropTarget) {
        dropTarget.setOnDragOver(this::handleDragOver);
        dropTarget.setOnDragDropped(this::handleDragDropped);
    }

    /**
     * Attempts to validate and open a DDON client root folder.
     * Shows toast notifications for validation errors.
     *
     * @param path the candidate folder path
     * @return true if the folder was successfully validated and opened
     */
    public boolean tryOpen(Path path) {
        Optional<Path> resolved = ClientRootFolderService.resolve(path);
        if (resolved.isPresent()) {
            model.setClientRootFolder(resolved.get());
            return true;
        }

        Optional<String> error = ClientRootFolderService.getValidationError(path);
        String errorMessage = error.orElse("Unknown validation error for path: %s".formatted(path));
        log.warn("Invalid folder selected: {}", errorMessage);
        model.setStatusMessage(resources.getString("status.invalidFolder"));
        ToastNotification.show(toastContainer, errorMessage, ToastNotification.Level.WARNING);
        return false;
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
                success = tryOpen(directory.get().toPath());
            }
        }
        event.setDropCompleted(success);
        event.consume();
    }
}
