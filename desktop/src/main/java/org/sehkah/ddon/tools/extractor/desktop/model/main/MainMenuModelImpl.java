package org.sehkah.ddon.tools.extractor.desktop.model.main;

import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.desktop.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
public class MainMenuModelImpl implements MainMenuModel {
    private final List<MenuView> views;
    private final ExecutorService executorService;

    public MainMenuModelImpl() {
        views = new ArrayList<>();
        executorService = Executors.newSingleThreadExecutor();
    }

    @Override
    public void close() {
        log.debug("Close requested");
        try {
            executorService.shutdownNow();
            executorService.awaitTermination(1, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            log.warn("Application did not close in time.");
        }
    }

    @Override
    public void addView(View view) {
        views.add((MenuView) view);
    }

    @Override
    public void removeView(View view) {
        views.add((MenuView) view);
    }
}
