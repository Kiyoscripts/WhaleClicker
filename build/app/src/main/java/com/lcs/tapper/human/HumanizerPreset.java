package com.lcs.tapper.human;

/**
 * [V2] User-selectable Humanizer strength presets:
 * {@code OFF (0)}, {@code LIGHT (1)}, {@code REALISTIC (2)}, {@code ULTRA_CAUTIOUS (3)}.
 */
public enum HumanizerPreset {
    OFF(0, "Exact (Off)", 0.0, 0.0, 0.0, 0.0, 0.0),
    LIGHT(1, "Light", 0.12, 0.06, 2.5, 0.005, 0.001),
    REALISTIC(2, "Realistic", 0.24, 0.12, 5.5, 0.02, 0.005),
    ULTRA_CAUTIOUS(3, "Ultra-Cautious", 0.32, 0.18, 8.0, 0.03, 0.01);

    public static final String PREF_KEY = "humanizerPreset";

    public final int id;
    public final String label;
    public final double sigmaLog;
    public final double phi;
    public final double sigmaPx;
    public final double pMiss;
    public final double pLongBreak;

    HumanizerPreset(int id, String label, double sigmaLog, double phi,
                    double sigmaPx, double pMiss, double pLongBreak) {
        this.id = id;
        this.label = label;
        this.sigmaLog = sigmaLog;
        this.phi = phi;
        this.sigmaPx = sigmaPx;
        this.pMiss = pMiss;
        this.pLongBreak = pLongBreak;
    }

    public static HumanizerPreset fromId(int id) {
        for (HumanizerPreset p : values()) {
            if (p.id == id) {
                return p;
            }
        }
        return REALISTIC;
    }

    public HumanizerPreset next() {
        return fromId((this.id + 1) % values().length);
    }
}
