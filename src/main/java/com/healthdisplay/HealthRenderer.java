package com.healthdisplay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;

public final class HealthRenderer {
    private static final int HEART_SIZE = 9;
    private static final int GAP_TEXT_ICON = 2;
    private static final int GAP_SECTION = 4;
    private static final int PAD_X = 3;
    private static final int PAD_Y = 2;

    private static final float SAMPLE_HEALTH = 19.0f;
    private static final float SAMPLE_MAX_HEALTH = 20.0f;
    private static final float SAMPLE_ABSORPTION = 4.0f;

    private HealthRenderer() {}

    public static final class Metrics {
        public String healthText = "";
        public String absorbText = "";
        public boolean hasAbsorb = false;
        public int unscaledW;
        public int unscaledH;
        public float healthRatio = 1f;
    }

    public static void measure(Minecraft mc, HealthConfig cfg, boolean sample, Metrics out) {
        FontRenderer fr = mc.fontRendererObj;
        float hp;
        float maxHp;
        float abs;

        EntityPlayer p = mc.thePlayer;
        if (p != null) {
            hp = Math.max(0f, p.getHealth());
            maxHp = Math.max(1f, p.getMaxHealth());
            abs = Math.max(0f, p.getAbsorptionAmount());
        } else if (sample) {
            hp = SAMPLE_HEALTH;
            maxHp = SAMPLE_MAX_HEALTH;
            abs = SAMPLE_ABSORPTION;
        } else {
            out.unscaledW = 0;
            out.unscaledH = 0;
            out.healthText = "";
            out.absorbText = "";
            out.hasAbsorb = false;
            return;
        }

        float hearts = hp / 2.0f;
        float absHearts = abs / 2.0f;
        out.healthRatio = Math.max(0f, Math.min(1f, hp / maxHp));

        if (cfg.absorptionMode == HealthConfig.AbsorptionMode.COMBINED) {
            out.healthText = formatHearts(hearts + absHearts);
            out.absorbText = "";
            out.hasAbsorb = false;
        } else {
            out.healthText = formatHearts(hearts);
            if (cfg.absorptionMode == HealthConfig.AbsorptionMode.SEPARATE && absHearts > 0.01f) {
                out.absorbText = "+" + formatHearts(absHearts);
                out.hasAbsorb = true;
            } else {
                out.absorbText = "";
                out.hasAbsorb = false;
            }
        }

        int contentW = fr.getStringWidth(out.healthText) + GAP_TEXT_ICON + HEART_SIZE;
        if (out.hasAbsorb) {
            contentW += GAP_SECTION + fr.getStringWidth(out.absorbText) + GAP_TEXT_ICON + HEART_SIZE;
        }
        int contentH = Math.max(HEART_SIZE, fr.FONT_HEIGHT);

        int px = cfg.background ? PAD_X : 0;
        int py = cfg.background ? PAD_Y : 0;
        out.unscaledW = contentW + px * 2;
        out.unscaledH = contentH + py * 2;
    }

    public static void draw(Minecraft mc, HealthConfig cfg, int sw, int sh, boolean sample, Metrics m) {
        measure(mc, cfg, sample, m);
        if (m.unscaledW <= 0 || m.unscaledH <= 0) return;

        float scale = cfg.scale;
        float scaledW = m.unscaledW * scale;
        float scaledH = m.unscaledH * scale;
        int x = Math.round(cfg.computeX(sw, scaledW));
        int y = Math.round(cfg.computeY(sh, scaledH));

        drawAt(mc, cfg, x, y, m);
    }

    public static void drawAt(Minecraft mc, HealthConfig cfg, int x, int y, Metrics m) {
        if (m.unscaledW <= 0 || m.unscaledH <= 0) return;

        FontRenderer fr = mc.fontRendererObj;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, 0.0F);
        GlStateManager.scale(cfg.scale, cfg.scale, 1.0F);

        int px = cfg.background ? PAD_X : 0;
        int py = cfg.background ? PAD_Y : 0;
        if (cfg.background && cfg.bgOpacity > 0) {
            int alpha = Math.round(cfg.bgOpacity * 2.55f);
            int argb = ((alpha & 0xFF) << 24) | (cfg.bgColor & 0xFFFFFF);
            GuiUtil.fill(0, 0, m.unscaledW, m.unscaledH, argb);
        }

        int contentH = Math.max(HEART_SIZE, fr.FONT_HEIGHT);
        int textY = py + (contentH - fr.FONT_HEIGHT) / 2 + 1;
        int heartY = py + (contentH - HEART_SIZE) / 2;

        int color = cfg.dynamicColor ? dynamicHealthColor(m.healthRatio) : (cfg.textColor | 0xFF000000);
        int curX = px;

        if (cfg.iconFirst) {
            GuiUtil.drawHeart(mc, curX, heartY, cfg.heartStyle, false);
            curX += HEART_SIZE + GAP_TEXT_ICON;
            fr.drawString(m.healthText, (float) curX, (float) textY, color, cfg.shadow);
            curX += fr.getStringWidth(m.healthText);
        } else {
            fr.drawString(m.healthText, (float) curX, (float) textY, color, cfg.shadow);
            curX += fr.getStringWidth(m.healthText) + GAP_TEXT_ICON;
            GuiUtil.drawHeart(mc, curX, heartY, cfg.heartStyle, false);
            curX += HEART_SIZE;
        }

        if (m.hasAbsorb) {
            curX += GAP_SECTION;
            int absColor = cfg.absorptionColor | 0xFF000000;
            if (cfg.iconFirst) {
                GuiUtil.drawHeart(mc, curX, heartY, cfg.heartStyle, true);
                curX += HEART_SIZE + GAP_TEXT_ICON;
                fr.drawString(m.absorbText, (float) curX, (float) textY, absColor, cfg.shadow);
            } else {
                fr.drawString(m.absorbText, (float) curX, (float) textY, absColor, cfg.shadow);
                curX += fr.getStringWidth(m.absorbText) + GAP_TEXT_ICON;
                GuiUtil.drawHeart(mc, curX, heartY, cfg.heartStyle, true);
            }
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.popMatrix();
    }

    public static String formatHearts(float hearts) {
        if (hearts < 0f) hearts = 0f;
        float rounded = Math.round(hearts * 10.0f) / 10.0f;
        int whole = (int) rounded;
        if (Math.abs(rounded - whole) < 0.001f) {
            return String.valueOf(whole);
        }
        return String.valueOf(rounded);
    }

    private static int dynamicHealthColor(float ratio) {
        if (ratio >= 0.75f) return 0xFFFFFFFF;
        if (ratio >= 0.50f) return 0xFFFFE066;
        if (ratio >= 0.25f) return 0xFFFF9B42;
        return 0xFFFF5555;
    }
}
