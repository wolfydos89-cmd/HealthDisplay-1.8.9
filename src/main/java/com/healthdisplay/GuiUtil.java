package com.healthdisplay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

public final class GuiUtil {
    public static final int ACCENT = 0xFFE0A950;
    public static final int ACCENT_HOVER = 0xFFE5B66A;
    public static final int TEXT = 0xFFFDF8ED;
    public static final int MUTED = 0xFFA1A3AB;
    public static final int PANEL_BG = 0xF0161619;
    public static final int PANEL_SOFT = 0xE0161619;
    public static final int CTRL_BG = 0xFF282A30;
    public static final int CTRL_HOV = 0xFF34363D;
    public static final int BORDER = 0xFF3A3C45;
    public static final int ON_GREEN = 0xFF22C55E;
    public static final int OFF_TRACK = 0xFF4A4D57;
    public static final int DARK_TEXT = 0xFF15161A;

    private GuiUtil() {}

    public static void fill(int left, int top, int right, int bottom, int color) {
        if (left > right) {
            int t = left; left = right; right = t;
        }
        if (top > bottom) {
            int t = top; top = bottom; bottom = t;
        }
        float a = (float) (color >>> 24 & 255) / 255.0F;
        float r = (float) (color >>> 16 & 255) / 255.0F;
        float g = (float) (color >>> 8 & 255) / 255.0F;
        float b = (float) (color & 255) / 255.0F;
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(r, g, b, a);
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        wr.pos(left, bottom, 0.0D).endVertex();
        wr.pos(right, bottom, 0.0D).endVertex();
        wr.pos(right, top, 0.0D).endVertex();
        wr.pos(left, top, 0.0D).endVertex();
        tessellator.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void outline(int x, int y, int w, int h, int color) {
        fill(x, y, x + w, y + 1, color);
        fill(x, y + h - 1, x + w, y + h, color);
        fill(x, y + 1, x + 1, y + h - 1, color);
        fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void box(int x, int y, int w, int h, int fillColor, int borderColor) {
        fill(x + 1, y, x + w - 1, y + h, borderColor);
        fill(x, y + 1, x + w, y + h - 1, borderColor);
        fill(x + 1, y + 1, x + w - 1, y + h - 1, fillColor);
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void drawCentered(FontRenderer fr, String text, int cx, int y, int color, boolean shadow) {
        int x = cx - fr.getStringWidth(text) / 2;
        fr.drawString(text, (float) x, (float) y, color, shadow);
    }

    public static String trim(FontRenderer fr, String text, int maxW) {
        if (fr.getStringWidth(text) <= maxW) return text;
        int dotsW = fr.getStringWidth("...");
        return fr.trimStringToWidth(text, Math.max(0, maxW - dotsW)) + "...";
    }

    public static void drawToggle(int x, int y, boolean on) {
        int track = on ? ON_GREEN : OFF_TRACK;
        fill(x + 1, y, x + 25, y + 12, track);
        fill(x, y + 1, x + 26, y + 11, track);
        int kx = on ? x + 15 : x + 1;
        fill(kx, y + 1, kx + 10, y + 11, on ? 0xFFFFFFFF : MUTED);
    }

    public static void drawHeart(Minecraft mc, int x, int y, HealthConfig.HeartStyle style, boolean absorption) {
        mc.getTextureManager().bindTexture(Gui.icons);
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        int v = (style == HealthConfig.HeartStyle.HARDCORE) ? 45 : 0;

        drawTexturedModalRect(x, y, 16, v, 9, 9);

        int fillU = absorption ? 160 : 52;
        drawTexturedModalRect(x, y, fillU, v, 9, 9);

        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void drawTexturedModalRect(int x, int y, int textureX, int textureY, int width, int height) {
        float f = 0.00390625F;
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        wr.pos(x, y + height, 0.0D).tex(textureX * f, (textureY + height) * f).endVertex();
        wr.pos(x + width, y + height, 0.0D).tex((textureX + width) * f, (textureY + height) * f).endVertex();
        wr.pos(x + width, y, 0.0D).tex((textureX + width) * f, textureY * f).endVertex();
        wr.pos(x, y, 0.0D).tex(textureX * f, textureY * f).endVertex();
        tessellator.draw();
    }

    public static void enableScissor(Minecraft mc, int scaleFactor, int x, int y, int w, int h) {
        int sx = x * scaleFactor;
        int sy = mc.displayHeight - (y + h) * scaleFactor;
        int sw = Math.max(0, w * scaleFactor);
        int sh = Math.max(0, h * scaleFactor);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(sx, sy, sw, sh);
    }

    public static void disableScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public static int physLine(int guiCoord, int guiScale, int physExtent) {
        int p = guiCoord * Math.max(1, guiScale);
        return Math.max(0, Math.min(physExtent - 1, p));
    }

    public static int nextInPalette(int[] palette, int current) {
        int cur = current | 0xFF000000;
        for (int i = 0; i < palette.length; i++) {
            if ((palette[i] | 0xFF000000) == cur) {
                return palette[(i + 1) % palette.length];
            }
        }
        return palette[0];
    }
}
