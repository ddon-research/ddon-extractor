package org.sehkah.ddon.tools.extractor.desktop.controller.map;

import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.model.ApplicationModel;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.map.MapMenuViewImpl;

@Slf4j
public class MapMenuControllerImpl implements MenuController {
    private final ApplicationModel model;
    private final MenuView view;

    public MapMenuControllerImpl() {
        model = new ApplicationModel();
        view = new MapMenuViewImpl(this);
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
