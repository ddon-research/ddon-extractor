package org.sehkah.ddon.tools.extractor.desktop.view.map;

import lombok.Data;

import java.nio.file.Path;

@Data
public class MapMenuPreset {
    private Path clientRootFolder;
    private Path clientTranslationFile;
}
