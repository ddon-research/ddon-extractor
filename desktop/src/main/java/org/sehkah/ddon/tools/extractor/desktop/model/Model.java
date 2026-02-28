package org.sehkah.ddon.tools.extractor.desktop.model;


import org.sehkah.ddon.tools.extractor.desktop.view.View;

public interface Model {
    void close();

    void addView(View view);

    void removeView(View view);
}
