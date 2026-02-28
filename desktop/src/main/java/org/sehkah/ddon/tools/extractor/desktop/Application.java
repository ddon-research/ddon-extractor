package org.sehkah.ddon.tools.extractor.desktop;

import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.controller.main.MainMenuControllerImpl;

@Slf4j
public class Application extends javafx.application.Application {
    static void main(String[] args) {
        launch();
    }

    @Override
    public void start(Stage stage) {

        log.debug("Starting application");
        MenuController controller = new MainMenuControllerImpl();
        controller.startView(stage);
    }
}
