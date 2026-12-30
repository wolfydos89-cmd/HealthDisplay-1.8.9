package com.healthdisplay;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

public final class HealthConfig {
    public enum Anchor {
        TOP_LEFT(0f, 0f), TOP_CENTER(0.5f, 0f), TOP_RIGHT(1f, 0f),
        MIDDLE_LEFT(0f, 0.5f), CENTER(0.5f, 0.5f), MIDDLE_RIGHT(1f, 0.5f),
        BOTTOM_LEFT(0f, 1f), BOTTOM_CENTER(0.5f, 1f), BOTTOM_RIGHT(1f, 1f);

        public final float fx;
        public final float fy;

        Anchor(float fx, float fy) {
            this.fx = fx;
            this.fy = fy;
        }

        public static Anchor containing(float cx, float cy, int sw, int sh) {
            int col = cx < sw / 3f ? 0 : (cx > sw * 2f / 3f ? 2 : 1);
            int row = cy < sh / 3f ? 0 : (cy > sh * 2f / 3f ? 2 : 1);
            return values()[row * 3 + col];
        }

        public static Anchor parse(String s, Anchor fallback) {
            if (s == null) return fallback;
            for (Anchor a : values()) {
                if (a.name().equalsIgnoreCase(s.trim())) return a;
            }
            return fallback;
        }
    }

    public enum HeartStyle {
        HARDCORE("Hardcore"),
        NORMAL("Normal");

        public final String label;

        HeartStyle(String label) {
            this.label = label;
        }

        public HeartStyle next() {
            HeartStyle[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static HeartStyle parse(String s, HeartStyle fallback) {
            if (s == null) return fallback;
            for (HeartStyle h : values()) {
                if (h.name().equalsIgnoreCase(s.trim())) return h;
            }
            return fallback;
        }
    }

    public enum AbsorptionMode {
        SEPARATE("Separada"),
        COMBINED("Sumada"),
        OFF("Oculta");

        public final String label;

        AbsorptionMode(String label) {
            this.label = label;
        }

        public AbsorptionMode next() {
            AbsorptionMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static AbsorptionMode parse(String s, AbsorptionMode fallback) {
            if (s == null) return fallback;
            for (AbsorptionMode m : values()) {
                if (m.name().equalsIgnoreCase(s.trim())) return m;
            }
            return fallback;
        }
    }

    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 3.0f;
    public static final int[] GRID_SIZES = {0, 4, 8, 16, 32};

    public static final int[] TEXT_PALETTE = {
            0xFFFFFFFF,
            0xFFFF5555,
            0xFFE0A950,
            0xFFFFD84D,
            0xFF55FF55,
            0xFF55FFFF,
            0xFFFF55FF,
            0xFFAAAAAA
    };

    public static final int[] BG_PALETTE = {
            0xFF000000,
            0xFF161619,
            0xFF1F2229,
            0xFF2B1214,
            0xFF1B1912,
            0xFFFFFFFF
    };

    public static final Anchor DEFAULT_ANCHOR = Anchor.CENTER;
    public static final float DEFAULT_OFFSET_X = 0f;
    public static final float DEFAULT_OFFSET_Y = 11f;
    public static final float DEFAULT_SCALE = 1.0f;

    public boolean enabled = true;
    public boolean onlySurvivalAdventure = true;
    public Anchor anchor = DEFAULT_ANCHOR;
    public float offsetX = DEFAULT_OFFSET_X;
    public float offsetY = DEFAULT_OFFSET_Y;
    public float scale = DEFAULT_SCALE;

    public HeartStyle heartStyle = HeartStyle.HARDCORE;
    public AbsorptionMode absorptionMode = AbsorptionMode.COMBINED;
    public boolean iconFirst = false;

    public boolean shadow = true;
    public boolean background = false;
    public int bgColor = 0xFF000000;
    public int bgOpacity = 45;
    public int textColor = 0xFFFFFFFF;
    public int absorptionColor = 0xFFFFD84D;
    public boolean dynamicColor = true;

    public int gridSize = 8;
    public boolean snapToGuides = true;

    private File file;

    public void setFile(File file) {
        this.file = file;
    }

    public float computeX(int sw, float scaledW) {
        return anchor.fx * (sw - scaledW) + offsetX;
    }

    public float computeY(int sh, float scaledH) {
        return anchor.fy * (sh - scaledH) + offsetY;
    }

    public void setFromPosition(float x, float y, float scaledW, float scaledH, int sw, int sh) {
        Anchor a = Anchor.containing(x + scaledW / 2f, y + scaledH / 2f, sw, sh);
        this.anchor = a;
        this.offsetX = Math.round(x - a.fx * (sw - scaledW));
        this.offsetY = Math.round(y - a.fy * (sh - scaledH));
    }

    public void setScale(float s) {
        if (Float.isNaN(s) || Float.isInfinite(s)) {
            this.scale = DEFAULT_SCALE;
            return;
        }
        this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, s));
    }

    public void setAnchorWithDefaultMargin(Anchor a) {
        this.anchor = a == null ? DEFAULT_ANCHOR : a;
        if (this.anchor == Anchor.CENTER) {
            this.offsetX = 0f;
            this.offsetY = DEFAULT_OFFSET_Y;
        } else {
            this.offsetX = a.fx == 0f ? 6f : (a.fx == 1f ? -6f : 0f);
            this.offsetY = a.fy == 0f ? 6f : (a.fy == 1f ? -6f : 0f);
        }
    }

    public void resetPosition() {
        this.anchor = DEFAULT_ANCHOR;
        this.offsetX = DEFAULT_OFFSET_X;
        this.offsetY = DEFAULT_OFFSET_Y;
        this.scale = DEFAULT_SCALE;
    }

    public void resetAll() {
        this.enabled = true;
        this.onlySurvivalAdventure = true;
        resetPosition();
        this.heartStyle = HeartStyle.HARDCORE;
        this.absorptionMode = AbsorptionMode.COMBINED;
        this.iconFirst = false;
        this.shadow = true;
        this.background = false;
        this.bgColor = 0xFF000000;
        this.bgOpacity = 45;
        this.textColor = 0xFFFFFFFF;
        this.absorptionColor = 0xFFFFD84D;
        this.dynamicColor = true;
        this.gridSize = 8;
        this.snapToGuides = true;
    }

    public void cycleGrid() {
        int idx = 0;
        for (int i = 0; i < GRID_SIZES.length; i++) {
            if (GRID_SIZES[i] == gridSize) {
                idx = i;
                break;
            }
        }
        gridSize = GRID_SIZES[(idx + 1) % GRID_SIZES.length];
    }

    public void load() {
        if (file == null || !file.isFile()) return;
        Properties p = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            p.load(in);
            enabled = parseBool(p, "enabled", enabled);
            onlySurvivalAdventure = parseBool(p, "onlySurvivalAdventure", onlySurvivalAdventure);
            anchor = Anchor.parse(p.getProperty("anchor"), anchor);
            offsetX = parseFloat(p, "offsetX", offsetX);
            offsetY = parseFloat(p, "offsetY", offsetY);
            setScale(parseFloat(p, "scale", scale));
            heartStyle = HeartStyle.parse(p.getProperty("heartStyle"), heartStyle);
            absorptionMode = AbsorptionMode.parse(p.getProperty("absorptionMode"), absorptionMode);
            iconFirst = parseBool(p, "iconFirst", iconFirst);
            shadow = parseBool(p, "shadow", shadow);
            background = parseBool(p, "background", background);
            bgColor = parseHexColor(p, "bgColor", bgColor);
            bgOpacity = clampInt(parseInt(p, "bgOpacity", bgOpacity), 0, 100);
            textColor = parseHexColor(p, "textColor", textColor);
            absorptionColor = parseHexColor(p, "absorptionColor", absorptionColor);
            dynamicColor = parseBool(p, "dynamicColor", dynamicColor);
            gridSize = parseInt(p, "gridSize", gridSize);
            snapToGuides = parseBool(p, "snapToGuides", snapToGuides);
        } catch (IOException ignored) {
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public void save() {
        if (file == null) return;
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("onlySurvivalAdventure", String.valueOf(onlySurvivalAdventure));
        p.setProperty("anchor", anchor.name());
        p.setProperty("offsetX", String.valueOf(offsetX));
        p.setProperty("offsetY", String.valueOf(offsetY));
        p.setProperty("scale", String.valueOf(scale));
        p.setProperty("heartStyle", heartStyle.name());
        p.setProperty("absorptionMode", absorptionMode.name());
        p.setProperty("iconFirst", String.valueOf(iconFirst));
        p.setProperty("shadow", String.valueOf(shadow));
        p.setProperty("background", String.valueOf(background));
        p.setProperty("bgColor", String.format("%06X", bgColor & 0xFFFFFF));
        p.setProperty("bgOpacity", String.valueOf(bgOpacity));
        p.setProperty("textColor", String.format("%06X", textColor & 0xFFFFFF));
        p.setProperty("absorptionColor", String.format("%06X", absorptionColor & 0xFFFFFF));
        p.setProperty("dynamicColor", String.valueOf(dynamicColor));
        p.setProperty("gridSize", String.valueOf(gridSize));
        p.setProperty("snapToGuides", String.valueOf(snapToGuides));

        FileOutputStream out = null;
        try {
            out = new FileOutputStream(file);
            p.store(out, "Health Display Mod Configuration");
        } catch (IOException ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static boolean parseBool(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int parseInt(Properties p, String k, int def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static float parseFloat(Properties p, String k, float def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try {
            float f = Float.parseFloat(v.trim());
            return Float.isNaN(f) || Float.isInfinite(f) ? def : f;
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static int parseHexColor(Properties p, String k, int def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try {
            String clean = v.trim();
            if (clean.startsWith("#")) clean = clean.substring(1);
            if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
            return 0xFF000000 | (Integer.parseInt(clean, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
