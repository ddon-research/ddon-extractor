package org.sehkah.ddon.tools.extractor.desktop.view.map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.nio.file.Path;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MapDataSettings {
    private Path guiMapArcFile;
}
