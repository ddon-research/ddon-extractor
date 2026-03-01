package org.sehkah.ddon.tools.extractor.desktop.service;

import org.sehkah.ddon.tools.extractor.api.logic.resource.ClientVersion;

import java.nio.file.Path;

/**
 * Immutable result of a resource deserialization operation.
 *
 * @param filePath         the file that was deserialized
 * @param json             pretty-printed JSON string
 * @param resourceTypeName concrete Resource class name (e.g. {@code "EnemyGroupList"})
 * @param season           the detected client season
 * @param fileExtension    file extension used for lookup (e.g. {@code ".emg"})
 */
public record DeserializationResult(
        Path filePath,
        String json,
        String resourceTypeName,
        ClientVersion season,
        String fileExtension
) {
}
