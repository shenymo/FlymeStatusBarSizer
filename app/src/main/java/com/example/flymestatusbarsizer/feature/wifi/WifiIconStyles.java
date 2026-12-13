package com.example.flymestatusbarsizer.feature.wifi;

/** Stable persisted style IDs and creation of independently owned renderers. */
public final class WifiIconStyles {
    static final int CLASSIC = 0;
    public static final int VECTOR = 1;
    public static final int DEFAULT = CLASSIC;

    private WifiIconStyles() {
    }

    public static int normalize(int styleId) {
        switch (styleId) {
            case CLASSIC:
                return styleId;
            default:
                return DEFAULT;
        }
    }

    /** Each drawable owns its renderer's mutable drawing objects. */
    public static WifiIconRenderer createRenderer(int styleId) {
        switch (normalize(styleId)) {
            case CLASSIC:
            default:
                return new ClassicWifiRenderer();
        }
    }

    /** Creates either a vector renderer for the selected library pack or the classic renderer. */
    public static WifiIconRenderer createRenderer(int styleId, WifiIconLibrary.Entry entry) {
        if (entry != null && !entry.isClassic() && entry.pack() != null) {
            return new VectorWifiRenderer(entry.pack(), entry.signature());
        }
        return createRenderer(styleId);
    }
}
