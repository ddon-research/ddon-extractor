package org.sehkah.ddon.tools.extractor.desktop.view.main;

import lombok.Data;

import java.nio.file.Path;

@Data
public class MainMenuPreset {
    private Path clientRootFolder;
    private Path clientTranslationFile;
}
