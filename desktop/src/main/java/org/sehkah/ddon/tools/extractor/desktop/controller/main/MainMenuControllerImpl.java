package org.sehkah.ddon.tools.extractor.desktop.controller.main;

import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.main.MainMenuViewImpl;

@Slf4j
public class MainMenuControllerImpl implements MenuController {
    private final ApplicationModel model;
    private final MenuView view;

    public MainMenuControllerImpl() {
        model = new ApplicationModel();
        view = new MainMenuViewImpl(model);
    }

    @Override
    public void startView(Stage stage) {
        view.start(stage);
    }

    @Override
    public void handleCloseRequest() {
        model.shutdown();
    }

    @Override
    public void handleCancelRequest() {
        // Reserved for future use
    }
}
