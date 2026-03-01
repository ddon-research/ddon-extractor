package org.sehkah.ddon.tools.extractor.desktop.view.detail;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.sehkah.ddon.tools.extractor.desktop.service.DeserializationResult;

import java.util.ResourceBundle;

/**
 * Programmatic JavaFX component that displays deserialized resource content
 * as read-only, selectable, copiable JSON in a {@link TextArea}.
 * <p>
 * Sits below the {@link FileMetaPanel} in the detail pane. Includes a header
 * bar showing the resource type name, the detected season, and a "Copy JSON"
 * icon button.
 * <p>
 * <b>Future TODO:</b> Replace the plain {@link TextArea} with
 * <a href="https://github.com/gluonhq/rich-text-area">Gluon Rich Text Area</a>
 * for JSON syntax highlighting (keys, strings, numbers, booleans, brackets
 * in distinct colours).
 */
public final class ResourceContentPanel {

    private static final String MONO_STYLE =
            "-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-size: 12;";
    private static final int ICON_SIZE = 14;

    private final VBox container;
    private final HBox headerBar;
    private final Label resourceTypeLabel;
    private final Label seasonLabel;
    private final Button copyJsonButton;
    private final TextArea contentArea;
    private final Label loadingLabel;
    private final Label errorLabel;
    private final ResourceBundle resources;

    private String currentJson;

    public ResourceContentPanel(ResourceBundle resources) {
        this.resources = resources;

        // -- Header bar --
        resourceTypeLabel = new Label();
        resourceTypeLabel.setStyle("-fx-font-size: 12; -fx-font-weight: bold;");

        seasonLabel = new Label();
        seasonLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #888888;");

        FontIcon copyIcon = new FontIcon(MaterialDesignC.CONTENT_COPY);
        copyIcon.setIconSize(ICON_SIZE);
        copyJsonButton = new Button();
        copyJsonButton.setGraphic(copyIcon);
        copyJsonButton.setTooltip(new Tooltip(resources.getString("detail.content.copyJson")));
        copyJsonButton.setStyle("-fx-padding: 2 4 2 4; -fx-cursor: hand; -fx-background-color: transparent;");
        copyJsonButton.setOnAction(_ -> copyJsonToClipboard());

        HBox leftHeader = new HBox(8, resourceTypeLabel, seasonLabel);
        leftHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(leftHeader, Priority.ALWAYS);

        headerBar = new HBox(8, leftHeader, copyJsonButton);
        headerBar.setAlignment(Pos.CENTER_LEFT);
        headerBar.setPadding(new Insets(6, 12, 6, 12));
        headerBar.setStyle("-fx-border-color: #dddddd; -fx-border-width: 0 0 1 0;");

        // -- Content area (read-only, selectable TextArea) --
        // TODO: Replace with Gluon Rich Text Area for JSON syntax highlighting
        // See: https://github.com/gluonhq/rich-text-area
        contentArea = new TextArea();
        contentArea.setEditable(false);
        contentArea.setWrapText(false);
        contentArea.setStyle(MONO_STYLE);
        VBox.setVgrow(contentArea, Priority.ALWAYS);

        // -- Loading label --
        loadingLabel = new Label(resources.getString("detail.content.loading"));
        loadingLabel.setStyle("-fx-font-size: 13; -fx-text-fill: #999999;");
        loadingLabel.setAlignment(Pos.CENTER);

        // -- Error label --
        errorLabel = new Label();
        errorLabel.setStyle("-fx-font-size: 13; -fx-text-fill: #d32f2f;");
        errorLabel.setWrapText(true);
        errorLabel.setPadding(new Insets(12));

        // -- Container --
        container = new VBox();
        VBox.setVgrow(container, Priority.ALWAYS);
        container.setVisible(false);
        container.setManaged(false);
    }

    private static String formatSeason(String versionName) {
        return switch (versionName) {
            case "VERSION_1_1" -> "Season 1";
            case "VERSION_2_3" -> "Season 2";
            case "VERSION_3_4" -> "Season 3";
            default -> versionName;
        };
    }

    /**
     * Returns the root node to be added to the detail pane layout.
     */
    public VBox getNode() {
        return container;
    }

    /**
     * Shows the deserialized JSON content with resource metadata in the header.
     */
    public void showContent(DeserializationResult result) {
        currentJson = result.json();
        resourceTypeLabel.setText(result.resourceTypeName());
        seasonLabel.setText(formatSeason(result.season().name()));
        contentArea.setText(result.json());
        contentArea.positionCaret(0);

        copyJsonButton.setDisable(false);
        container.getChildren().setAll(headerBar, contentArea);
        container.setVisible(true);
        container.setManaged(true);
    }

    /**
     * Shows a loading indicator while deserialization is in progress.
     */
    public void showLoading() {
        currentJson = null;
        copyJsonButton.setDisable(true);
        container.getChildren().setAll(headerBar, loadingLabel);
        resourceTypeLabel.setText(resources.getString("detail.content.title"));
        seasonLabel.setText("");
        container.setVisible(true);
        container.setManaged(true);
    }

    /**
     * Shows an error message when deserialization fails.
     */
    public void showError(String message) {
        currentJson = null;
        copyJsonButton.setDisable(true);
        errorLabel.setText(message);
        container.getChildren().setAll(headerBar, errorLabel);
        resourceTypeLabel.setText(resources.getString("detail.content.title"));
        seasonLabel.setText("");
        container.setVisible(true);
        container.setManaged(true);
    }

    /**
     * Hides the content panel entirely.
     */
    public void clear() {
        currentJson = null;
        contentArea.clear();
        container.setVisible(false);
        container.setManaged(false);
    }

    private void copyJsonToClipboard() {
        if (currentJson != null && !currentJson.isEmpty()) {
            ClipboardContent content = new ClipboardContent();
            content.putString(currentJson);
            Clipboard.getSystemClipboard().setContent(content);
        }
    }
}
