module org.sehkah.ddon.tools.extractor.desktop {
    requires static lombok;
    requires java.xml;
    requires javafx.controls;
    requires javafx.fxml;

    requires java.desktop;
    requires io.github.ititus.ddsiio;

    requires org.sehkah.ddon.tools.extractor.lib.season1;
    requires org.sehkah.ddon.tools.extractor.lib.season2;
    requires org.sehkah.ddon.tools.extractor.lib.season3;
    requires org.sehkah.ddon.tools.extractor.lib.common;
    requires org.sehkah.ddon.tools.extractor.lib.api;
    requires com.fasterxml.jackson.dataformat.yaml;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;
    requires org.apache.logging.log4j;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;

    opens org.sehkah.ddon.tools.extractor.desktop;
    opens org.sehkah.ddon.tools.extractor.desktop.controller;
    opens org.sehkah.ddon.tools.extractor.desktop.controller.main;
    opens org.sehkah.ddon.tools.extractor.desktop.model;
    opens org.sehkah.ddon.tools.extractor.desktop.model.main;
    opens org.sehkah.ddon.tools.extractor.desktop.service;
    opens org.sehkah.ddon.tools.extractor.desktop.view;
    opens org.sehkah.ddon.tools.extractor.desktop.view.main;
    opens org.sehkah.ddon.tools.extractor.desktop.view.component;
    opens org.sehkah.ddon.tools.extractor.desktop.view.detail;

    exports org.sehkah.ddon.tools.extractor.desktop;
    exports org.sehkah.ddon.tools.extractor.desktop.controller;
    exports org.sehkah.ddon.tools.extractor.desktop.controller.main;
    exports org.sehkah.ddon.tools.extractor.desktop.model;
    exports org.sehkah.ddon.tools.extractor.desktop.model.main;
    exports org.sehkah.ddon.tools.extractor.desktop.service;
    exports org.sehkah.ddon.tools.extractor.desktop.view;
    exports org.sehkah.ddon.tools.extractor.desktop.view.main;
    exports org.sehkah.ddon.tools.extractor.desktop.view.component;
    exports org.sehkah.ddon.tools.extractor.desktop.view.detail;
    exports org.sehkah.ddon.tools.extractor.desktop.view.map;
    opens org.sehkah.ddon.tools.extractor.desktop.view.map;
}
