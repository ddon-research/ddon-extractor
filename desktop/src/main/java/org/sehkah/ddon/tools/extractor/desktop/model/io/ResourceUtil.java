package org.sehkah.ddon.tools.extractor.desktop.model.io;


import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Slf4j
public class ResourceUtil {
    private ResourceUtil() {

    }

    public static byte[] loadFile(Path filePath) {
        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            log.error("Failed to load file.", e);
            throw new TechnicalException(e);
        }
    }

    public static byte[] loadResourceFile(String resourceFilePath) {
        try (InputStream in = ResourceUtil.class.getResourceAsStream(resourceFilePath)) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new TechnicalException(e);
        }
    }

    public static String loadResourceString(String resourceFilePath) {
        return new String(loadResourceFile(resourceFilePath), StandardCharsets.UTF_8);
    }

    public static List<String> loadResourceFileLines(String resourceFilePath) {
        try (InputStream in = ResourceUtil.class.getClassLoader().getResourceAsStream(resourceFilePath)) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return reader.lines().toList();
        } catch (IOException e) {
            throw new TechnicalException(e);
        }
    }
}
