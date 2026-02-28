package org.sehkah.ddon.tools.extractor.desktop.view.util;

import javafx.fxml.FXMLLoader;
import javafx.fxml.JavaFXBuilderFactory;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

@Slf4j
public class FxmlUtil {
    public static <T> T loadFxml(String fxmlName, String i18nName) throws IOException {
        return loadFxml(fxmlName, i18nName, null, Locale.getDefault());
    }

    public static <T> T loadFxml(String fxmlName, String i18nName, Object controller) throws IOException {
        return loadFxml(fxmlName, i18nName, controller, Locale.getDefault());
    }

    public static <T> T loadFxml(String fxmlName, String i18nName, Object controller, Locale locale) throws IOException {
        log.debug("Attempting to load fxml {} with locale {}", fxmlName, locale);
        URL resourceLocation = ClassLoader.getSystemClassLoader().getResource(fxmlName);
        FXMLLoader fxmlLoader = new FXMLLoader(resourceLocation);
        fxmlLoader.setResources(ResourceBundle.getBundle(i18nName, locale));
        fxmlLoader.setBuilderFactory(new JavaFXBuilderFactory());
        if (controller != null) {
            fxmlLoader.setController(controller);
        }
        log.debug("Loading FXML from location: {}", resourceLocation);
        T root;
        try (InputStream in = Objects.requireNonNull(resourceLocation).openStream()) {
            root = fxmlLoader.load(in);
        }
        return root;
    }

}
