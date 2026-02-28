package org.sehkah.ddon.tools.extractor.desktop.controller.main;

import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.model.main.MainMenuModel;
import org.sehkah.ddon.tools.extractor.desktop.model.main.MainMenuModelImpl;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.main.MainMenuViewImpl;

@Slf4j
public class MainMenuControllerImpl implements MenuController {
    private final MainMenuModel model;
    private final MenuView view;

    public MainMenuControllerImpl() {
        model = new MainMenuModelImpl();
        view = new MainMenuViewImpl(this);
        model.addView(view);
    }

    @Override
    public void startView(Stage stage) {
        view.start(stage);
    }

    @Override
    public void handleCloseRequest() {
        model.close();
    }

    @Override
    public void handleCancelRequest() {
//        model.cancel();
    }
}
