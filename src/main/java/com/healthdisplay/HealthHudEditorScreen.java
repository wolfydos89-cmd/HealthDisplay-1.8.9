package com.healthdisplay;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class HealthHudEditorScreen extends GuiScreen {
    private final GuiScreen parent;
    private final HealthRenderer.Metrics metrics = new HealthRenderer.Metrics();
    private final List<Row> rows = new ArrayList<Row>();

    private boolean draggingBox;
    private double offX, offY;
    private int scaleFactor = 2;

    private final float[] guidesX = new float[5];
    private final float[] guidesY = new float[5];
    private final float[] hitsX = new float[8];
    private final float[] hitsY = new float[8];
    private int hitCountX, hitCountY;

    private final String[] tbLabels = new String[5];
    private final int[] tbX = new int[5];
    private final int[] tbW = new int[5];
    private int lastGrid = -1;
    private boolean lastGuides;
    private boolean labelsReady;

    private int panelX, panelY, panelW, panelH, listY, listH, contentH, scroll;
    private Row draggingRow;
    private int dragRowX, dragRowW;

    private int boxX, boxY, boxW, boxH;

    public HealthHudEditorScreen(GuiScreen parent) {
        this.parent = parent;
        buildRows();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        scaleFactor = Math.max(1, new ScaledResolution(mc).getScaleFactor());
        labelsReady = false;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        HealthDisplayMod.CONFIG.save();
    }

    private float pui() {
        return Math.max(0.65f, Math.min(1.0f, width / 640f));
    }

    private int cw() {
        return Math.round(width / pui());
    }

    private int ch() {
        return Math.round(height / pui());
    }

    private void updateBox() {
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        HealthRenderer.measure(mc, cfg, true, metrics);
        float bw = metrics.unscaledW * cfg.scale;
        float bh = metrics.unscaledH * cfg.scale;
        boxW = Math.round(bw);
        boxH = Math.round(bh);
        boxX = Math.round(cfg.computeX(width, bw));
        boxY = Math.round(cfg.computeY(height, bh));
    }

    private void refreshToolbar() {
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        if (labelsReady && lastGrid == cfg.gridSize && lastGuides == cfg.snapToGuides) return;
        labelsReady = true;
        lastGrid = cfg.gridSize;
        lastGuides = cfg.snapToGuides;

        tbLabels[0] = "Grid: " + (cfg.gridSize > 0 ? cfg.gridSize + " px" : "OFF");
        tbLabels[1] = "Guías: " + (cfg.snapToGuides ? "ON" : "OFF");
        tbLabels[2] = "Restablecer";
        tbLabels[3] = "Config";
        tbLabels[4] = "Listo";

        int total = -4;
        for (int i = 0; i < 5; i++) {
            tbW[i] = fontRendererObj.getStringWidth(tbLabels[i]) + 14;
            total += tbW[i] + 4;
        }
        int x = (cw() - total) / 2;
        for (int i = 0; i < 5; i++) {
            tbX[i] = x;
            x += tbW[i] + 4;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        scaleFactor = Math.max(1, new ScaledResolution(mc).getScaleFactor());
        refreshToolbar();
        updateBox();

        GuiUtil.fill(0, 0, width, height, 0x66000000);

        drawGridAndGuides(cfg);

        if (mc.thePlayer == null) {
            int cx = width / 2;
            int cy = height / 2;
            GuiUtil.fill(cx - 5, cy, cx + 6, cy + 1, 0xAAFFFFFF);
            GuiUtil.fill(cx, cy - 5, cx + 1, cy + 6, 0xAAFFFFFF);
        }

        HealthRenderer.drawAt(mc, cfg, boxX, boxY, metrics);

        boolean hovBox = GuiUtil.inside(mouseX, mouseY, boxX - 2, boxY - 2, boxW + 4, boxH + 4);
        int outlineCol = draggingBox ? GuiUtil.ACCENT : (hovBox ? 0xFFFFFFFF : 0xCCFFFFFF);
        GuiUtil.outline(boxX - 2, boxY - 2, boxW + 4, boxH + 4, outlineCol);

        String badge = "Vida  " + Math.round(cfg.scale * 100f) + "%";
        int badgeW = fontRendererObj.getStringWidth(badge) + 6;
        int by = boxY > 14 ? boxY - 13 : boxY + boxH + 4;
        int bx = Math.max(2, Math.min(width - badgeW - 2, boxX - 2));
        GuiUtil.fill(bx, by, bx + badgeW, by + 10, 0xCC161619);
        fontRendererObj.drawString(badge, (float) (bx + 3), (float) (by + 1), GuiUtil.ACCENT, false);

        if (draggingBox && (hitCountX > 0 || hitCountY > 0)) {
            drawHitLines();
        }

        float pu = pui();
        int cW = cw();
        int cH = ch();
        int cmx = Math.round(mouseX / pu);
        int cmy = Math.round(mouseY / pu);

        GlStateManager.pushMatrix();
        GlStateManager.scale(pu, pu, 1.0F);

        String title = "Editor de HUD";
        String hint = "Arrastra para mover  ·  Rueda para tamaño  ·  Flechas ajustar";
        int hdrW = Math.max(fontRendererObj.getStringWidth(title), fontRendererObj.getStringWidth(hint)) + 20;
        GuiUtil.box(cW / 2 - hdrW / 2, 5, hdrW, 27, GuiUtil.PANEL_SOFT, GuiUtil.BORDER);
        GuiUtil.drawCentered(fontRendererObj, title, cW / 2, 9, GuiUtil.TEXT, true);
        GuiUtil.drawCentered(fontRendererObj, hint, cW / 2, 20, GuiUtil.MUTED, false);

        drawSidePanel(cW, cH, cmx, cmy);

        int ty = cH - 25;
        int barLeft = tbX[0] - 6;
        int barRight = tbX[4] + tbW[4] + 6;
        GuiUtil.box(barLeft, ty - 4, barRight - barLeft, 24, GuiUtil.PANEL_SOFT, GuiUtil.BORDER);
        for (int i = 0; i < 5; i++) {
            int bx0 = tbX[i];
            int bw0 = tbW[i];
            boolean hov = GuiUtil.inside(cmx, cmy, bx0, ty, bw0, 16);
            boolean primary = (i == 4);
            int fill = primary ? (hov ? GuiUtil.ACCENT_HOVER : GuiUtil.ACCENT)
                    : (hov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG);
            int border = primary ? 0x33FFFFFF : GuiUtil.BORDER;
            GuiUtil.box(bx0, ty, bw0, 16, fill, border);
            GuiUtil.drawCentered(fontRendererObj, tbLabels[i], bx0 + bw0 / 2, ty + 4,
                    primary ? GuiUtil.DARK_TEXT : GuiUtil.TEXT, false);
        }

        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawGridAndGuides(HealthConfig cfg) {
        int fw = Math.max(1, mc.displayWidth);
        int fh = Math.max(1, mc.displayHeight);
        GlStateManager.pushMatrix();
        GlStateManager.scale(1.0F / scaleFactor, 1.0F / scaleFactor, 1.0F);

        if (cfg.gridSize >= 4) {
            int gs = cfg.gridSize;
            int ox = width / 2;
            int oy = height / 2;
            for (int k = -(ox / gs); k <= (width - ox) / gs; k++) {
                int x = ox + k * gs;
                if (x < 0 || x > width) continue;
                int p = GuiUtil.physLine(x, scaleFactor, fw);
                int col = (k == 0) ? 0x90E0A950 : (k % 4 == 0 ? 0x32FFFFFF : 0x1AFFFFFF);
                GuiUtil.fill(p, 0, p + 1, fh, col);
            }
            for (int k = -(oy / gs); k <= (height - oy) / gs; k++) {
                int y = oy + k * gs;
                if (y < 0 || y > height) continue;
                int p = GuiUtil.physLine(y, scaleFactor, fh);
                int col = (k == 0) ? 0x90E0A950 : (k % 4 == 0 ? 0x32FFFFFF : 0x1AFFFFFF);
                GuiUtil.fill(0, p, fw, p + 1, col);
            }
        }

        if (cfg.snapToGuides) {
            fillGuides(width, guidesX);
            fillGuides(height, guidesY);
            for (int i = 0; i < 5; i++) {
                int col = (i == 2) ? 0x95E0A950 : (i == 0 || i == 4 ? 0x45E0A950 : 0x55E0A950);
                int px = GuiUtil.physLine(Math.round(guidesX[i]), scaleFactor, fw);
                GuiUtil.fill(px, 0, px + 1, fh, col);
                int py = GuiUtil.physLine(Math.round(guidesY[i]), scaleFactor, fh);
                GuiUtil.fill(0, py, fw, py + 1, col);
            }
        }

        GlStateManager.popMatrix();
    }

    private void drawHitLines() {
        int fw = Math.max(1, mc.displayWidth);
        int fh = Math.max(1, mc.displayHeight);
        GlStateManager.pushMatrix();
        GlStateManager.scale(1.0F / scaleFactor, 1.0F / scaleFactor, 1.0F);
        for (int i = 0; i < hitCountX; i++) {
            int p = GuiUtil.physLine(Math.round(hitsX[i]), scaleFactor, fw);
            GuiUtil.fill(p, 0, p + 1, fh, 0xE8F59E0B);
        }
        for (int i = 0; i < hitCountY; i++) {
            int p = GuiUtil.physLine(Math.round(hitsY[i]), scaleFactor, fh);
            GuiUtil.fill(0, p, fw, p + 1, 0xE8F59E0B);
        }
        GlStateManager.popMatrix();
    }

    private void fillGuides(int extent, float[] out) {
        out[0] = 0;
        out[1] = Math.round(extent / 3f);
        out[2] = extent / 2f;
        out[3] = Math.round(extent * 2f / 3f);
        out[4] = extent;
    }

    private float snapAxis(float rawPos, int size, int extent, int gridSize, boolean useGuides,
                           float[] guides, float[] outHits, boolean isX) {
        float p = rawPos;
        if (gridSize >= 4) {
            int o = extent / 2;
            float a = o + Math.round((rawPos - o) / gridSize) * (float) gridSize;
            float b = o + Math.round((rawPos + size - o) / gridSize) * (float) gridSize - size;
            p = Math.abs(a - rawPos) <= Math.abs(b - rawPos) ? a : b;
        }
        float thr = Math.max(2f, 8f / Math.max(1, scaleFactor));
        if (useGuides) {
            float best = p;
            float bestD = thr + 0.001f;
            for (int i = 0; i < guides.length; i++) {
                float g = guides[i];
                float d0 = g - rawPos;
                float d1 = g - size / 2f - rawPos;
                float d2 = g - size - rawPos;
                if (Math.abs(d0) < bestD) { bestD = Math.abs(d0); best = rawPos + d0; }
                if (Math.abs(d1) < bestD) { bestD = Math.abs(d1); best = rawPos + d1; }
                if (Math.abs(d2) < bestD) { bestD = Math.abs(d2); best = rawPos + d2; }
            }
            p = best;
        }

        int ip = Math.max(0, Math.min(Math.max(0, extent - size), Math.round(p)));
        int hc = 0;
        if (useGuides) {
            for (int i = 0; i < guides.length && hc < outHits.length; i++) {
                float g = guides[i];
                if (Math.abs(g - ip) <= 0.5f || Math.abs(g - size - ip) <= 0.5f || Math.abs(g - size / 2f - ip) <= 0.5f) {
                    outHits[hc++] = g;
                }
            }
        }
        if (isX) hitCountX = hc;
        else hitCountY = hc;
        return ip;
    }

    private void buildRows() {
        rows.clear();
        final HealthConfig cfg = HealthDisplayMod.CONFIG;

        rows.add(sectionRow("POSICIÓN"));
        rows.add(new AnchorRow());
        rows.add(new SliderRow("Tamaño",
                new DoubleGetter() { public double get() { return cfg.scale * 100.0; } },
                new DoubleSetter() { public void set(double v) { setScaleKeepingAnchor((float) (v / 100.0)); } },
                50, 300, 5, "%"));

        rows.add(sectionRow("ESTILO"));
        rows.add(cycleRow("Corazón",
                new StrGetter() { public String get() { return cfg.heartStyle.label; } },
                new Runnable() { public void run() { cfg.heartStyle = cfg.heartStyle.next(); } }));

        rows.add(cycleRow("Absorción",
                new StrGetter() { public String get() { return cfg.absorptionMode.label; } },
                new Runnable() { public void run() { cfg.absorptionMode = cfg.absorptionMode.next(); } }));

        rows.add(cycleRow("Icono",
                new StrGetter() { public String get() { return cfg.iconFirst ? "Izquierda" : "Derecha"; } },
                new Runnable() { public void run() { cfg.iconFirst = !cfg.iconFirst; } }));

        rows.add(toggleRow("Color dinámico",
                new BoolGetter() { public boolean get() { return cfg.dynamicColor; } },
                new BoolSetter() { public void set(boolean v) { cfg.dynamicColor = v; } }));

        Row textColorRow = colorRow("Color texto",
                new IntGetter() { public int get() { return cfg.textColor; } },
                new IntSetter() { public void set(int c) { cfg.textColor = c; } },
                HealthConfig.TEXT_PALETTE);
        textColorRow.visible = new BoolGetter() { public boolean get() { return !cfg.dynamicColor; } };
        rows.add(textColorRow);

        Row absColorRow = colorRow("Color absorción",
                new IntGetter() { public int get() { return cfg.absorptionColor; } },
                new IntSetter() { public void set(int c) { cfg.absorptionColor = c; } },
                HealthConfig.TEXT_PALETTE);
        absColorRow.visible = new BoolGetter() {
            public boolean get() { return cfg.absorptionMode == HealthConfig.AbsorptionMode.SEPARATE; }
        };
        rows.add(absColorRow);

        rows.add(toggleRow("Sombra texto",
                new BoolGetter() { public boolean get() { return cfg.shadow; } },
                new BoolSetter() { public void set(boolean v) { cfg.shadow = v; } }));

        rows.add(toggleRow("Solo survival/aventura",
                new BoolGetter() { public boolean get() { return cfg.onlySurvivalAdventure; } },
                new BoolSetter() { public void set(boolean v) { cfg.onlySurvivalAdventure = v; } }));

        rows.add(toggleRow("Fondo",
                new BoolGetter() { public boolean get() { return cfg.background; } },
                new BoolSetter() { public void set(boolean v) { cfg.background = v; } }));

        Row opacityRow = new SliderRow("Opacidad fondo",
                new DoubleGetter() { public double get() { return cfg.bgOpacity; } },
                new DoubleSetter() { public void set(double v) { cfg.bgOpacity = (int) Math.round(v); } },
                0, 100, 5, "%");
        opacityRow.visible = new BoolGetter() { public boolean get() { return cfg.background; } };
        rows.add(opacityRow);

        Row bgColorRow = colorRow("Color fondo",
                new IntGetter() { public int get() { return cfg.bgColor; } },
                new IntSetter() { public void set(int c) { cfg.bgColor = c; } },
                HealthConfig.BG_PALETTE);
        bgColorRow.visible = new BoolGetter() { public boolean get() { return cfg.background; } };
        rows.add(bgColorRow);

        rows.add(buttonRow("Restablecer posición", new Runnable() {
            public void run() {
                cfg.resetPosition();
            }
        }));
    }

    private int preferredPanelHeight() {
        int total = 0;
        for (Row r : rows) {
            if (r.visible.get()) total += r.h;
        }
        return 14 + total + 6;
    }

    private void drawSidePanel(int cW, int cH, int cmx, int cmy) {
        panelW = 186;

        boolean hudOnRight = (boxX + boxW / 2f) >= (width / 2f);
        panelX = hudOnRight ? 10 : (cW - panelW - 10);
        panelY = 38;
        int maxH = Math.max(80, cH - panelY - 36);
        panelH = Math.min(maxH, preferredPanelHeight());

        GuiUtil.box(panelX - 6, panelY - 5, panelW + 12, panelH + 10, GuiUtil.PANEL_BG, GuiUtil.BORDER);
        fontRendererObj.drawString("Health Display", (float) panelX, (float) panelY, GuiUtil.TEXT, true);

        listY = panelY + 13;
        listH = panelY + panelH - listY;

        float pu = pui();
        int sx = Math.round(panelX * pu);
        int sy = Math.round(listY * pu);
        int sw = Math.round(panelW * pu);
        int sh = Math.round(listH * pu);
        GuiUtil.enableScissor(mc, scaleFactor, sx, sy, sw, sh);

        int cy = listY - scroll;
        int total = 0;
        for (Row r : rows) {
            if (!r.visible.get()) continue;
            if (cy + r.h > listY && cy < listY + listH) {
                r.draw(panelX, cy, panelW - 6, cmx, cmy);
            }
            cy += r.h;
            total += r.h;
        }
        GuiUtil.disableScissor();

        contentH = total;
        int maxScroll = Math.max(0, total - listH);
        if (scroll > maxScroll) scroll = maxScroll;
        if (maxScroll > 0) {
            int trackX = panelX + panelW - 2;
            int thumbH = Math.max(12, listH * listH / Math.max(listH, total));
            int thumbY = listY + Math.round((listH - thumbH) * (scroll / (float) maxScroll));
            GuiUtil.fill(trackX, listY, trackX + 2, listY + listH, 0xFF292A30);
            GuiUtil.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, GuiUtil.MUTED);
        }
    }

    private void setScaleKeepingAnchor(float newScale) {
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        float old = cfg.scale;
        cfg.setScale(newScale);
        if (old <= 0f) return;
        float k = cfg.scale / old;
        float newW = Math.round(boxW * k);
        float newH = Math.round(boxH * k);
        float nx = Math.round(boxX + (boxW - newW) * cfg.anchor.fx);
        float ny = Math.round(boxY + (boxH - newH) * cfg.anchor.fy);
        nx = Math.max(0, Math.min(Math.max(0, width - newW), nx));
        ny = Math.max(0, Math.min(Math.max(0, height - newH), ny));
        cfg.setFromPosition(nx, ny, newW, newH, width, height);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        float pu = pui();
        double cx = mouseX / pu;
        double cy = mouseY / pu;

        int ty = ch() - 25;
        for (int i = 0; i < 5; i++) {
            if (GuiUtil.inside(cx, cy, tbX[i], ty, tbW[i], 16)) {
                onToolbar(i);
                return;
            }
        }

        if (GuiUtil.inside(cx, cy, panelX - 6, panelY - 5, panelW + 12, panelH + 10)) {
            if (cy >= listY && cy < listY + listH) {
                int ry = listY - scroll;
                for (Row r : rows) {
                    if (!r.visible.get()) continue;
                    if (cy >= ry && cy < ry + r.h) {
                        dragRowX = panelX;
                        dragRowW = panelW - 6;
                        if (r.press(cx, cy - ry, panelX, panelW - 6)) {
                            if (r instanceof SliderRow) draggingRow = r;
                            HealthDisplayMod.CONFIG.save();
                        }
                        return;
                    }
                    ry += r.h;
                }
            }
            return;
        }

        updateBox();
        if (button == 0 && GuiUtil.inside(mouseX, mouseY, boxX - 4, boxY - 4, boxW + 8, boxH + 8)) {
            draggingBox = true;
            offX = mouseX - boxX;
            offY = mouseY - boxY;
        }
    }

    private void onToolbar(int idx) {
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        switch (idx) {
            case 0:
                cfg.cycleGrid();
                break;
            case 1:
                cfg.snapToGuides = !cfg.snapToGuides;
                break;
            case 2:
                cfg.resetPosition();
                break;
            case 3:
                cfg.save();
                mc.displayGuiScreen(new HealthConfigScreen(parent instanceof HealthConfigScreen ? null : parent));
                return;
            default:
                close();
                return;
        }
        cfg.save();
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        float pu = pui();
        if (draggingRow != null) {
            draggingRow.drag(mouseX / pu, dragRowX, dragRowW);
            return;
        }
        if (!draggingBox) return;

        HealthConfig cfg = HealthDisplayMod.CONFIG;
        updateBox();
        fillGuides(width, guidesX);
        fillGuides(height, guidesY);

        float rawX = (float) (mouseX - offX);
        float rawY = (float) (mouseY - offY);
        float sx = snapAxis(rawX, boxW, width, cfg.gridSize, cfg.snapToGuides, guidesX, hitsX, true);
        float sy = snapAxis(rawY, boxH, height, cfg.gridSize, cfg.snapToGuides, guidesY, hitsY, false);

        cfg.setFromPosition(sx, sy, boxW, boxH, width, height);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (draggingRow != null) {
            draggingRow = null;
            HealthDisplayMod.CONFIG.save();
            return;
        }
        if (draggingBox) {
            draggingBox = false;
            hitCountX = 0;
            hitCountY = 0;
            HealthDisplayMod.CONFIG.save();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;

        int mx = Mouse.getEventX() * width / Math.max(1, mc.displayWidth);
        int my = height - Mouse.getEventY() * height / Math.max(1, mc.displayHeight) - 1;
        float pu = pui();
        double cx = mx / pu;
        double cy = my / pu;

        if (GuiUtil.inside(cx, cy, panelX - 6, panelY - 5, panelW + 12, panelH + 10) && contentH > listH) {
            int maxScroll = Math.max(0, contentH - listH);
            scroll = Math.max(0, Math.min(maxScroll, scroll - (wheel > 0 ? 14 : -14)));
            return;
        }

        updateBox();
        HealthConfig cfg = HealthDisplayMod.CONFIG;
        float step = wheel > 0 ? 0.05f : -0.05f;
        float next = Math.round((cfg.scale + step) * 20f) / 20f;
        setScaleKeepingAnchor(next);
        cfg.save();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }

        HealthConfig cfg = HealthDisplayMod.CONFIG;
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        int step = shift ? (cfg.gridSize >= 4 ? cfg.gridSize : 8) : 1;
        int dx = (keyCode == Keyboard.KEY_LEFT) ? -step : (keyCode == Keyboard.KEY_RIGHT ? step : 0);
        int dy = (keyCode == Keyboard.KEY_UP) ? -step : (keyCode == Keyboard.KEY_DOWN ? step : 0);
        if (dx != 0 || dy != 0) {
            updateBox();
            float nx = Math.max(0, Math.min(Math.max(0, width - boxW), boxX + dx));
            float ny = Math.max(0, Math.min(Math.max(0, height - boxH), boxY + dy));
            cfg.setFromPosition(nx, ny, boxW, boxH, width, height);
            cfg.save();
        }
    }

    private void close() {
        HealthDisplayMod.CONFIG.save();
        mc.displayGuiScreen(parent);
    }

    private abstract static class Row {
        int h = 17;
        BoolGetter visible = new BoolGetter() { public boolean get() { return true; } };
        abstract void draw(int x, int y, int w, int mx, int my);
        boolean press(double mx, double my, int x, int w) { return false; }
        void drag(double mx, int x, int w) {}
    }

    private Row sectionRow(final String label) {
        Row r = new Row() {
            @Override
            void draw(int x, int y, int w, int mx, int my) {
                fontRendererObj.drawString(label, (float) x, (float) (y + 5), GuiUtil.ACCENT, false);
                GuiUtil.fill(x + fontRendererObj.getStringWidth(label) + 4, y + 9, x + w, y + 10, GuiUtil.BORDER);
            }
        };
        r.h = 16;
        return r;
    }

    private Row toggleRow(final String label, final BoolGetter get, final BoolSetter set) {
        return new Row() {
            @Override
            void draw(int x, int y, int w, int mx, int my) {
                fontRendererObj.drawString(GuiUtil.trim(fontRendererObj, label, w - 34),
                        (float) x, (float) (y + 5), GuiUtil.TEXT, false);
                GuiUtil.drawToggle(x + w - 26, y + 2, get.get());
            }

            @Override
            boolean press(double mx, double my, int x, int w) {
                set.set(!get.get());
                return true;
            }
        };
    }

    private Row cycleRow(final String label, final StrGetter val, final Runnable cycle) {
        return new Row() {
            @Override
            void draw(int x, int y, int w, int mx, int my) {
                fontRendererObj.drawString(GuiUtil.trim(fontRendererObj, label, w / 2 - 2),
                        (float) x, (float) (y + 5), GuiUtil.TEXT, false);
                String t = "< " + val.get() + " >";
                int bw = Math.min(w / 2 + 8, fontRendererObj.getStringWidth(t) + 8);
                boolean hov = GuiUtil.inside(mx, my, x + w - bw, y + 1, bw, 15);
                GuiUtil.box(x + w - bw, y + 1, bw, 15, hov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG, GuiUtil.BORDER);
                String shown = GuiUtil.trim(fontRendererObj, t, bw - 4);
                GuiUtil.drawCentered(fontRendererObj, shown, x + w - bw / 2, y + 5, GuiUtil.ACCENT, false);
            }

            @Override
            boolean press(double mx, double my, int x, int w) {
                cycle.run();
                return true;
            }
        };
    }

    private Row colorRow(final String label, final IntGetter get, final IntSetter set, final int[] palette) {
        return new Row() {
            @Override
            void draw(int x, int y, int w, int mx, int my) {
                fontRendererObj.drawString(GuiUtil.trim(fontRendererObj, label, w - 36),
                        (float) x, (float) (y + 5), GuiUtil.TEXT, false);
                GuiUtil.box(x + w - 26, y + 2, 26, 13, get.get() | 0xFF000000, GuiUtil.MUTED);
            }

            @Override
            boolean press(double mx, double my, int x, int w) {
                set.set(GuiUtil.nextInPalette(palette, get.get()));
                return true;
            }
        };
    }

    private Row buttonRow(final String label, final Runnable action) {
        Row r = new Row() {
            @Override
            void draw(int x, int y, int w, int mx, int my) {
                boolean hov = GuiUtil.inside(mx, my, x, y + 2, w, 15);
                GuiUtil.box(x, y + 2, w, 15, hov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG, GuiUtil.BORDER);
                GuiUtil.drawCentered(fontRendererObj, GuiUtil.trim(fontRendererObj, label, w - 8),
                        x + w / 2, y + 6, GuiUtil.TEXT, false);
            }

            @Override
            boolean press(double mx, double my, int x, int w) {
                action.run();
                return true;
            }
        };
        r.h = 20;
        return r;
    }

    private final class SliderRow extends Row {
        final String label;
        final DoubleGetter get;
        final DoubleSetter set;
        final double min, max, step;
        final String suffix;

        SliderRow(String label, DoubleGetter get, DoubleSetter set, double min, double max, double step, String suffix) {
            this.label = label;
            this.get = get;
            this.set = set;
            this.min = min;
            this.max = max;
            this.step = step;
            this.suffix = suffix;
            this.h = 23;
        }

        @Override
        void draw(int x, int y, int w, int mx, int my) {
            fontRendererObj.drawString(GuiUtil.trim(fontRendererObj, label, w - 38),
                    (float) x, (float) (y + 2), GuiUtil.TEXT, false);
            double v0 = get.get();
            String valStr = Math.round(v0) + suffix;
            fontRendererObj.drawString(valStr, (float) (x + w - fontRendererObj.getStringWidth(valStr)),
                    (float) (y + 2), GuiUtil.ACCENT, false);

            double frac = Math.max(0.0, Math.min(1.0, (v0 - min) / (max - min)));
            GuiUtil.fill(x, y + 15, x + w, y + 17, 0xFF292A30);
            GuiUtil.fill(x, y + 15, x + (int) Math.round(w * frac), y + 17, GuiUtil.ACCENT);
            int kx = x + (int) Math.round((w - 4) * frac);
            boolean hov = GuiUtil.inside(mx, my, x, y + 10, w, 11) || draggingRow == this;
            GuiUtil.fill(kx, y + 12, kx + 4, y + 20, hov ? 0xFFFFFFFF : 0xFFD4D5D8);
        }

        @Override
        boolean press(double mx, double my, int x, int w) {
            drag(mx, x, w);
            return true;
        }

        @Override
        void drag(double mx, int x, int w) {
            double frac = Math.max(0.0, Math.min(1.0, (mx - x) / Math.max(1.0, w)));
            double raw = min + frac * (max - min);
            double snapped = step > 0 ? min + Math.round((raw - min) / step) * step : raw;
            set.set(Math.max(min, Math.min(max, snapped)));
        }
    }

    private final class AnchorRow extends Row {
        AnchorRow() {
            this.h = 44;
        }

        @Override
        void draw(int x, int y, int w, int mx, int my) {
            HealthConfig cfg = HealthDisplayMod.CONFIG;
            fontRendererObj.drawString("Anclaje", (float) x, (float) (y + 4), GuiUtil.TEXT, false);
            fontRendererObj.drawString(cfg.anchor.name().replace('_', ' ').toLowerCase(),
                    (float) x, (float) (y + 18), GuiUtil.ACCENT, false);

            int gx0 = x + w - 40;
            for (HealthConfig.Anchor a : HealthConfig.Anchor.values()) {
                int cx = gx0 + (int) (a.fx * 2) * 14;
                int cy = y + 1 + (int) (a.fy * 2) * 14;
                boolean sel = (a == cfg.anchor);
                boolean hov = GuiUtil.inside(mx, my, cx, cy, 12, 12);
                GuiUtil.box(cx, cy, 12, 12,
                        sel ? GuiUtil.ACCENT : (hov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG),
                        sel ? 0xFFFFFFFF : GuiUtil.BORDER);
            }
        }

        @Override
        boolean press(double mx, double my, int x, int w) {
            int gx0 = x + w - 40;
            for (HealthConfig.Anchor a : HealthConfig.Anchor.values()) {
                int cx = gx0 + (int) (a.fx * 2) * 14;
                int cyRel = 1 + (int) (a.fy * 2) * 14;
                if (mx >= cx && mx < cx + 12 && my >= cyRel && my < cyRel + 12) {
                    HealthDisplayMod.CONFIG.setAnchorWithDefaultMargin(a);
                    return true;
                }
            }
            return false;
        }
    }

    private interface BoolGetter { boolean get(); }
    private interface BoolSetter { void set(boolean v); }
    private interface StrGetter { String get(); }
    private interface IntGetter { int get(); }
    private interface IntSetter { void set(int v); }
    private interface DoubleGetter { double get(); }
    private interface DoubleSetter { void set(double v); }
}
