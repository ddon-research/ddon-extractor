package org.sehkah.ddon.tools.extractor.desktop.view.detail;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.sehkah.ddon.tools.extractor.desktop.service.FileMetaInfo;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ResourceBundle;

/**
 * Programmatic JavaFX component displaying file metadata in a collapsible
 * {@link Accordion} panel. Designed to sit at the top of the detail pane.
 * <p>
 * All value fields use read-only {@link TextField} so text is user-selectable.
 * Copy and open actions use Material Design 2 icons via the ikonli library.
 * <p>
 * Exposes three states: {@link #clear()} (no selection), {@link #showMeta(FileMetaInfo)}
 * (file selected, quick data shown with "Computing…" placeholders for expensive fields),
 * and {@link #updateExpensiveFields(FileMetaInfo)} (full data after background task).
 */
public final class FileMetaPanel {

    private static final String STYLE_LABEL = "-fx-font-size: 12; -fx-text-fill: #666666;";
    private static final String STYLE_VALUE = "-fx-font-size: 12; -fx-background-color: transparent; -fx-padding: 0;";
    private static final String STYLE_MONO = "-fx-font-size: 11; -fx-font-family: 'Consolas', 'Courier New', monospace; -fx-background-color: transparent; -fx-padding: 0;";
    private static final String COMPUTING = "Computing…";
    private static final String EM_DASH = "—";
    private static final int ICON_SIZE = 14;

    private final VBox container;
    private final Accordion accordion;
    private final TitledPane fileInfoPane;
    private final GridPane grid;

    // Value fields (read-only TextFields for selectability)
    private final TextField fileNameValue = createValueField(false);
    private final TextField filePathValue = createValueField(true);
    private final TextField fileSizeValue = createValueField(false);
    private final TextField extensionValue = createValueField(false);
    private final TextField resourceClassValue = createValueField(false);
    private final TextField jamCrcValue = createValueField(true);
    private final TextField sha256Value = createValueField(true);
    private final TextField headerMagicValue = createValueField(true);
    private final TextField headerVersionValue = createValueField(false);

    // Action buttons
    private final Button copyPathButton;
    private final Button openExplorerButton;
    private final Button copyJamCrcButton;
    private final Button copySha256Button;

    // Placeholder shown when no file is selected
    private final VBox placeholderBox;

    // Main content wrapper
    private final VBox contentBox;
    // View Content button — enabled when file has a recognized extension
    private final Button viewContentButton;
    private FileMetaInfo currentMeta;
    private Runnable onViewContent;

    public FileMetaPanel(ResourceBundle resources) {
        // -- Build grid --
        grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(6);
        grid.setPadding(new Insets(8, 12, 8, 12));

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(110);
        labelCol.setPrefWidth(120);
        ColumnConstraints valueCol = new ColumnConstraints();
        valueCol.setHgrow(Priority.ALWAYS);
        ColumnConstraints actionCol = new ColumnConstraints();
        actionCol.setMinWidth(30);
        grid.getColumnConstraints().addAll(labelCol, valueCol, actionCol);

        // -- Action buttons with icons --
        copyPathButton = createIconButton(MaterialDesignC.CONTENT_COPY, resources.getString("detail.meta.copyPath"));
        copyPathButton.setOnAction(_ -> copyToClipboard(currentMeta != null ? currentMeta.path().toString() : ""));

        openExplorerButton = createIconButton(MaterialDesignF.FOLDER_OPEN_OUTLINE, resources.getString("detail.meta.openExplorer"));
        openExplorerButton.setOnAction(_ -> openInExplorer());

        copyJamCrcButton = createIconButton(MaterialDesignC.CONTENT_COPY, resources.getString("detail.meta.copyJamCrc"));
        copyJamCrcButton.setOnAction(_ -> copyToClipboard(currentMeta != null && currentMeta.jamCrc() != null ? currentMeta.jamCrc() : ""));

        copySha256Button = createIconButton(MaterialDesignC.CONTENT_COPY, resources.getString("detail.meta.copySha256"));
        copySha256Button.setOnAction(_ -> copyToClipboard(currentMeta != null && currentMeta.sha256() != null ? currentMeta.sha256() : ""));

        // -- Grid rows --
        int row = 0;
        addRow(row++, resources.getString("detail.meta.fileName"), fileNameValue, null);
        addRow(row++, resources.getString("detail.meta.filePath"), filePathValue, createButtonBox(copyPathButton, openExplorerButton));
        addRow(row++, resources.getString("detail.meta.fileSize"), fileSizeValue, null);
        addRow(row++, resources.getString("detail.meta.extension"), extensionValue, null);
        addRow(row++, resources.getString("detail.meta.resourceClass"), resourceClassValue, null);
        addRow(row++, resources.getString("detail.meta.jamCrc"), jamCrcValue, copyJamCrcButton);
        addRow(row++, resources.getString("detail.meta.sha256"), sha256Value, copySha256Button);
        addRow(row++, resources.getString("detail.meta.headerMagic"), headerMagicValue, null);
        addRow(row, resources.getString("detail.meta.headerVersion"), headerVersionValue, null);

        // -- Accordion --
        fileInfoPane = new TitledPane(resources.getString("detail.meta.title"), grid);
        fileInfoPane.setAnimated(true);
        accordion = new Accordion(fileInfoPane);
        accordion.setExpandedPane(fileInfoPane);

        // -- Action bar --
        HBox actionBar = new HBox(8);
        actionBar.setPadding(new Insets(8, 12, 8, 12));
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setStyle("-fx-border-color: #dddddd; -fx-border-width: 1 0 0 0;");

        viewContentButton = new Button(resources.getString("detail.action.viewContent"));
        viewContentButton.setDisable(true);
        viewContentButton.setTooltip(new Tooltip(resources.getString("detail.action.viewContent.tooltip")));
        viewContentButton.setOnAction(_ -> {
            if (onViewContent != null) {
                onViewContent.run();
            }
        });

        Button exportJsonBtn = new Button(resources.getString("detail.action.exportJson"));
        exportJsonBtn.setDisable(true);
        exportJsonBtn.setTooltip(new Tooltip(resources.getString("detail.action.exportJson.tooltip")));

        Button exportBinaryBtn = new Button(resources.getString("detail.action.exportBinary"));
        exportBinaryBtn.setDisable(true);
        exportBinaryBtn.setTooltip(new Tooltip(resources.getString("detail.action.exportBinary.tooltip")));

        actionBar.getChildren().addAll(viewContentButton, exportJsonBtn, exportBinaryBtn);

        // -- Content box --
        contentBox = new VBox(accordion, new Separator(), actionBar);
        VBox.setVgrow(accordion, Priority.NEVER);

        // -- Placeholder --
        Label placeholderLabel = new Label(resources.getString("detail.placeholder"));
        placeholderLabel.setStyle("-fx-font-size: 14; -fx-text-fill: #999999;");
        placeholderBox = new VBox(placeholderLabel);
        placeholderBox.setAlignment(Pos.CENTER);
        VBox.setVgrow(placeholderBox, Priority.ALWAYS);

        // -- Container --
        container = new VBox();
        VBox.setVgrow(container, Priority.ALWAYS);
        clear();
    }

    private static TextField createValueField(boolean mono) {
        TextField field = new TextField();
        field.setEditable(false);
        field.setStyle(mono ? STYLE_MONO : STYLE_VALUE);
        return field;
    }

    private static Button createIconButton(org.kordamp.ikonli.Ikon icon, String tooltipText) {
        FontIcon fontIcon = new FontIcon(icon);
        fontIcon.setIconSize(ICON_SIZE);
        Button button = new Button();
        button.setGraphic(fontIcon);
        button.setTooltip(new Tooltip(tooltipText));
        button.setStyle("-fx-padding: 2 4 2 4; -fx-cursor: hand; -fx-background-color: transparent;");
        return button;
    }

    private static HBox createButtonBox(Button... buttons) {
        HBox box = new HBox(4);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(buttons);
        return box;
    }

    /**
     * Returns the root node to be added to the detail pane.
     */
    public VBox getNode() {
        return container;
    }

    /**
     * Resets to the placeholder state (no file selected).
     */
    public void clear() {
        currentMeta = null;
        container.getChildren().setAll(placeholderBox);
    }

    /**
     * Sets the callback invoked when the user clicks "View Content".
     */
    public void setOnViewContent(Runnable callback) {
        this.onViewContent = callback;
    }

    /**
     * Shows quick metadata with "Computing…" placeholders for expensive fields.
     */
    public void showMeta(FileMetaInfo meta) {
        currentMeta = meta;
        fileNameValue.setText(meta.fileName());
        filePathValue.setText(meta.path().toString());
        fileSizeValue.setText("%s (%,d bytes)".formatted(meta.formattedSize(), meta.fileSize()));
        extensionValue.setText(meta.extension() != null ? meta.extension() : EM_DASH);
        resourceClassValue.setText(meta.resourceClassName() != null ? meta.resourceClassName() : EM_DASH);
        jamCrcValue.setText(meta.jamCrc() != null ? meta.jamCrc() : EM_DASH);

        sha256Value.setText(COMPUTING);
        headerMagicValue.setText(COMPUTING);
        headerVersionValue.setText(COMPUTING);

        copyJamCrcButton.setDisable(meta.jamCrc() == null);
        copySha256Button.setDisable(true);
        viewContentButton.setDisable(meta.resourceClassName() == null);

        accordion.setExpandedPane(fileInfoPane);
        container.getChildren().setAll(contentBox);
    }

    /**
     * Updates the expensive fields after the background task completes.
     */
    public void updateExpensiveFields(FileMetaInfo fullMeta) {
        if (currentMeta == null || !currentMeta.path().equals(fullMeta.path())) {
            return;
        }
        currentMeta = fullMeta;
        sha256Value.setText(fullMeta.sha256() != null ? fullMeta.sha256() : EM_DASH);
        headerMagicValue.setText(fullMeta.headerMagic() != null ? "\"%s\"".formatted(fullMeta.headerMagic()) : EM_DASH);
        headerVersionValue.setText(fullMeta.headerVersion() >= 0 ? String.valueOf(fullMeta.headerVersion()) : EM_DASH);
        copySha256Button.setDisable(fullMeta.sha256() == null);
    }

    private void addRow(int row, String labelText, TextField valueField, javafx.scene.Node actionNode) {
        Label label = new Label(labelText);
        label.setStyle(STYLE_LABEL);
        label.setMinWidth(Region.USE_PREF_SIZE);
        grid.add(label, 0, row);
        grid.add(valueField, 1, row);
        if (actionNode != null) {
            grid.add(actionNode, 2, row);
        }
    }

    private void copyToClipboard(String text) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
    }

    private void openInExplorer() {
        if (currentMeta == null) {
            return;
        }
        try {
            File parent = currentMeta.path().getParent().toFile();
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(parent);
            }
        } catch (IOException _) {
            // Silently ignore — not critical
        }
    }
}
