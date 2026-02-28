package org.sehkah.ddon.tools.extractor.desktop.view;

import javafx.application.Platform;
import javafx.stage.Stage;

public interface MenuView extends View {
    void start(Stage stage);

    Stage getStage();

    default void queueTaskThreadSafe(Runnable r) {
        Platform.runLater(r);
    }
}
