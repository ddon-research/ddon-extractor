package org.sehkah.ddon.tools.extractor.desktop.view.main;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import javafx.fxml.FXML;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;
import org.sehkah.ddon.tools.extractor.desktop.model.io.ResourceUtil;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import static org.sehkah.ddon.tools.extractor.desktop.view.util.FxmlUtil.loadFxml;

@Slf4j
public class MainMenuViewImpl implements MenuView {
    @FXML
    private StackPane contentPane;

    private Map<String, MainMenuPreset> presets;
    private MenuController controller;
    private Stage stage;

    public MainMenuViewImpl() {

    }

    public MainMenuViewImpl(MenuController controller) {
        this.controller = controller;
    }


    @Override
    public void start(Stage stage) {
        log.debug("Starting stage");
        try {
            this.stage = loadFxml("main-menu.fxml", "i18n/main-menu", this, Locale.ENGLISH);
            setupListeners();
            setupData();
            this.stage.centerOnScreen();
            this.stage.setOnCloseRequest(e -> {
                log.debug("Close request");
                controller.handleCloseRequest();
            });
            this.stage.show();
        } catch (IOException e) {
            log.error("Failed to start stage.", e);
            throw new TechnicalException(e);
        }
        log.debug("Started stage");
    }

    private void setupData() {
        log.debug("Attempting to load main menu presets");
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        mapper.findAndRegisterModules();
        try {
            String presetsContent = ResourceUtil.loadResourceString("/main-menu-presets.yaml");
            presets = mapper.readValue(presetsContent, new TypeReference<>() {
            });
        } catch (IOException e) {
            log.error("Failed to load presets.", e);
            throw new TechnicalException(e);
        }
    }


    private void setupListeners() {

    }

    @Override
    public Stage getStage() {
        return stage;
    }

    @Override
    public void updateProgress(double progress) {
    }
}
