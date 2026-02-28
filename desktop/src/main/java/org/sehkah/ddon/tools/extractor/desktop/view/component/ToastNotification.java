package org.sehkah.ddon.tools.extractor.desktop.view.component;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;

/**
 * Lightweight, non-blocking toast notification overlay.
 * <p>
 * Shows a brief message at the bottom of a {@link StackPane} container that
 * fades in, stays visible briefly, then fades out and removes itself.
 * <p>
 * Usage:
 * <pre>{@code
 *     ToastNotification.show(workspacePane, "Folder loaded successfully", ToastNotification.Level.INFO);
 * }</pre>
 */
@Slf4j
public class ToastNotification {

    private static final Duration FADE_IN = Duration.millis(200);
    private static final Duration DISPLAY = Duration.seconds(3);
    private static final Duration FADE_OUT = Duration.millis(400);
    private static final String DEFAULT_LABEL_STYLE = "-fx-text-fill: white; -fx-font-size: 13;";

    private ToastNotification() {
    }

    /**
     * Shows a toast message overlaid on the given container.
     *
     * @param container the parent StackPane to overlay the toast on
     * @param message   the text to display
     * @param level     the severity level (determines styling)
     */
    public static void show(StackPane container, String message, Level level) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.setMaxWidth(500);
        label.setStyle(level.labelStyle());

        VBox toast = new VBox(label);
        toast.setAlignment(Pos.CENTER);
        toast.setPadding(new Insets(10, 16, 10, 16));
        toast.setMaxWidth(520);
        toast.setMaxHeight(60);
        toast.setStyle(level.toastStyle());
        toast.setMouseTransparent(true);
        toast.setOpacity(0);

        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        container.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(FADE_IN, toast);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(0.95);

        PauseTransition stay = new PauseTransition(DISPLAY);

        FadeTransition fadeOut = new FadeTransition(FADE_OUT, toast);
        fadeOut.setFromValue(0.95);
        fadeOut.setToValue(0);

        SequentialTransition sequence = new SequentialTransition(fadeIn, stay, fadeOut);
        sequence.setOnFinished(_ -> container.getChildren().remove(toast));
        sequence.play();

        log.debug("Toast shown [{}]: {}", level, message);
    }

    /**
     * Toast severity levels with associated styling.
     */
    public enum Level {
        INFO(
                "-fx-background-color: #323232; -fx-background-radius: 8;",
                DEFAULT_LABEL_STYLE
        ),
        SUCCESS(
                "-fx-background-color: #2e7d32; -fx-background-radius: 8;",
                DEFAULT_LABEL_STYLE
        ),
        WARNING(
                "-fx-background-color: #f57c00; -fx-background-radius: 8;",
                DEFAULT_LABEL_STYLE
        ),
        ERROR(
                "-fx-background-color: #c62828; -fx-background-radius: 8;",
                DEFAULT_LABEL_STYLE
        );

        private final String toastStyle;
        private final String labelStyle;

        Level(String toastStyle, String labelStyle) {
            this.toastStyle = toastStyle;
            this.labelStyle = labelStyle;
        }

        String toastStyle() {
            return toastStyle;
        }

        String labelStyle() {
            return labelStyle;
        }
    }
}
