package org.sehkah.ddon.tools.extractor.desktop.view.component;

import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import org.sehkah.ddon.tools.extractor.desktop.service.FileTreeService.FileTreeEntry;

/**
 * Custom {@link TreeCell} for displaying {@link FileTreeEntry} nodes in the file tree.
 * <p>
 * Directories are shown normally. Files with recognized DDON extensions are shown
 * normally. Unrecognized files are greyed out to indicate they cannot be deserialized.
 */
public class FileTreeCell extends TreeCell<FileTreeEntry> {
    private static final String STYLE_NORMAL = "";
    private static final String STYLE_GREYED_OUT = "-fx-text-fill: #aaaaaa;";
    private static final String STYLE_DIRECTORY = "-fx-font-weight: bold;";

    @Override
    protected void updateItem(FileTreeEntry entry, boolean empty) {
        super.updateItem(entry, empty);
        if (empty || entry == null) {
            setText(null);
            setStyle(STYLE_NORMAL);
            setTooltip(null);
            return;
        }

        setText(entry.name());

        if (entry.directory()) {
            setStyle(STYLE_DIRECTORY);
            setTooltip(null);
        } else if (entry.recognized()) {
            setStyle(STYLE_NORMAL);
            setTooltip(new Tooltip(entry.path().toString()));
        } else {
            setStyle(STYLE_GREYED_OUT);
            setTooltip(new Tooltip(entry.path().toString() + " (unrecognized format)"));
        }
    }
}
