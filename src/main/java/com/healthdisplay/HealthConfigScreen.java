package com.healthdisplay;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class HealthConfigScreen extends GuiScreen {
    private final GuiScreen parent;
    private final HealthRenderer.Metrics previewMetrics = new HealthRenderer.Metrics();
    private final List<Entry> entries = new ArrayList<Entry>();

    private int cardX, cardY, cardW, cardH;
    private int editBtnX, editBtnY, editBtnW, editBtnH;
    private int resetBtnX, resetBtnY, resetBtnW, resetBtnH;
    private int doneBtnX, doneBtnY, doneBtnW, doneBtnH;

    private interface Entry {
        void draw(int x, int y, int w, int h, int mx, int my);
        void click();
    }

    public HealthConfigScreen(GuiScreen parent) {
        this.parent = parent;
        buildEntries();
    }

    private void buildEntries() {
        entries.clear();
        final HealthConfig cfg = HealthDisplayMod.CONFIG;

        entries.add(toggleEntry("Mostrar HUD",
                new BoolGetter() { public boolean get() { return cfg.enabled; } },
                new BoolSetter() { public void set(boolean v) { cfg.enabled = v; } }));

        entries.add(toggleEntry("Solo survival/aventura",
                new BoolGetter() { public boolean get() { return cfg.onlySurvivalAdventure; } },
                new BoolSetter() { public void set(boolean v) { cfg.onlySurvivalAdventure = v; } }));

        entries.add(cycleEntry("Textura corazón",
                new StrGetter() { public String get() { return cfg.heartStyle.label; } },
                new Runnable() { public void run() { cfg.heartStyle = cfg.heartStyle.next(); } }));

        entries.add(cycleEntry("Absorción",
                new StrGetter() { public String get() { return cfg.absorptionMode.label; } },
                new Runnable() { public void run() { cfg.absorptionMode = cfg.absorptionMode.next(); } }));

        entries.add(cycleEntry("Posición corazón",
                new StrGetter() { public String get() { return cfg.iconFirst ? "Izquierda" : "Derecha"; } },
                new Runnable() { public void run() { cfg.iconFirst = !cfg.iconFirst; } }));

        entries.add(toggleEntry("Color según vida",
                new BoolGetter() { public boolean get() { return cfg.dynamicColor; } },
                new BoolSetter() { public void set(boolean v) { cfg.dynamicColor = v; } }));

        entries.add(toggleEntry("Sombra texto",
                new BoolGetter() { public boolean get() { return cfg.shadow; } },
                new BoolSetter() { public void set(boolean v) { cfg.shadow = v; } }));

        entries.add(toggleEntry("Fondo",
                new BoolGetter() { public boolean get() { return cfg.background; } },
                new BoolSetter() { public void set(boolean v) { cfg.background = v; } }));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        layout();
    }

    @Override
    public void onGuiClosed() {
        HealthDisplayMod.CONFIG.save();
    }

    private void layout() {
        cardW = Math.min(264, width - 20);
        int rowH = 19;
        int listH = entries.size() * rowH;
        cardH = 66 + 24 + 8 + listH + 10 + 22 + 12;
        cardX = (width - cardW) / 2;
        cardY = Math.max(8, (height - cardH) / 2);

        editBtnW = cardW - 24;
        editBtnH = 20;
        editBtnX = cardX + 12;
        editBtnY = cardY + 66;

        int footY = cardY + cardH - 30;
        int gap = 6;
        int halfW = (cardW - 24 - gap) / 2;
        resetBtnX = cardX + 12;
        resetBtnY = footY;
        resetBtnW = halfW;
        resetBtnH = 18;

        doneBtnX = resetBtnX + halfW + gap;
        doneBtnY = footY;
        doneBtnW = cardW - 24 - halfW - gap;
        doneBtnH = 18;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        layout();
        GuiUtil.fill(0, 0, width, height, 0x78000000);

        GuiUtil.box(cardX, cardY, cardW, cardH, GuiUtil.PANEL_BG, GuiUtil.BORDER);

        GuiUtil.drawCentered(fontRendererObj, "Health Display", width / 2, cardY + 11, GuiUtil.TEXT, true);

        HealthConfig cfg = HealthDisplayMod.CONFIG;
        HealthRenderer.measure(mc, cfg, true, previewMetrics);
        int prevBoxW = Math.max(76, previewMetrics.unscaledW + 24);
        int prevBoxH = 22;
        int prevBoxX = width / 2 - prevBoxW / 2;
        int prevBoxY = cardY + 28;
        GuiUtil.box(prevBoxX, prevBoxY, prevBoxW, prevBoxH, 0xAA0E0E11, GuiUtil.BORDER);

        float oldScale = cfg.scale;
        cfg.scale = 1.0f;
        int px = prevBoxX + (prevBoxW - previewMetrics.unscaledW) / 2;
        int py = prevBoxY + (prevBoxH - previewMetrics.unscaledH) / 2;
        HealthRenderer.drawAt(mc, cfg, px, py, previewMetrics);
        cfg.scale = oldScale;

        boolean editHov = GuiUtil.inside(mouseX, mouseY, editBtnX, editBtnY, editBtnW, editBtnH);
        GuiUtil.box(editBtnX, editBtnY, editBtnW, editBtnH,
                editHov ? GuiUtil.ACCENT_HOVER : GuiUtil.ACCENT, 0x33FFFFFF);
        GuiUtil.drawCentered(fontRendererObj, "Editar HUD (Posición / Tamaño)",
                editBtnX + editBtnW / 2, editBtnY + 6, GuiUtil.DARK_TEXT, false);

        int listTop = editBtnY + editBtnH + 10;
        GuiUtil.fill(cardX + 12, listTop - 4, cardX + cardW - 12, listTop - 3, GuiUtil.BORDER);

        int rowH = 19;
        int rowW = cardW - 24;
        for (int i = 0; i < entries.size(); i++) {
            int ry = listTop + i * rowH;
            entries.get(i).draw(cardX + 12, ry, rowW, rowH, mouseX, mouseY);
        }

        boolean resetHov = GuiUtil.inside(mouseX, mouseY, resetBtnX, resetBtnY, resetBtnW, resetBtnH);
        GuiUtil.box(resetBtnX, resetBtnY, resetBtnW, resetBtnH,
                resetHov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG, GuiUtil.BORDER);
        GuiUtil.drawCentered(fontRendererObj, "Restablecer",
                resetBtnX + resetBtnW / 2, resetBtnY + 5, GuiUtil.TEXT, false);

        boolean doneHov = GuiUtil.inside(mouseX, mouseY, doneBtnX, doneBtnY, doneBtnW, doneBtnH);
        GuiUtil.box(doneBtnX, doneBtnY, doneBtnW, doneBtnH,
                doneHov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG, GuiUtil.ACCENT);
        GuiUtil.drawCentered(fontRendererObj, "Listo",
                doneBtnX + doneBtnW / 2, doneBtnY + 5, GuiUtil.ACCENT, false);

        String hint = "Escala actual: " + Math.round(cfg.scale * 100f) + "%  ·  Comando: /hd";
        GuiUtil.drawCentered(fontRendererObj, hint, width / 2, cardY + cardH + 6, GuiUtil.MUTED, true);

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) return;

        if (GuiUtil.inside(mouseX, mouseY, editBtnX, editBtnY, editBtnW, editBtnH)) {
            HealthDisplayMod.CONFIG.save();
            mc.displayGuiScreen(new HealthHudEditorScreen(this));
            return;
        }

        if (GuiUtil.inside(mouseX, mouseY, resetBtnX, resetBtnY, resetBtnW, resetBtnH)) {
            HealthDisplayMod.CONFIG.resetAll();
            HealthDisplayMod.CONFIG.save();
            return;
        }

        if (GuiUtil.inside(mouseX, mouseY, doneBtnX, doneBtnY, doneBtnW, doneBtnH)) {
            close();
            return;
        }

        int listTop = editBtnY + editBtnH + 10;
        int rowH = 19;
        int rowW = cardW - 24;
        for (int i = 0; i < entries.size(); i++) {
            int ry = listTop + i * rowH;
            if (GuiUtil.inside(mouseX, mouseY, cardX + 12, ry, rowW, rowH)) {
                entries.get(i).click();
                HealthDisplayMod.CONFIG.save();
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
        }
    }

    private void close() {
        HealthDisplayMod.CONFIG.save();
        mc.displayGuiScreen(parent);
    }

    private Entry toggleEntry(final String label, final BoolGetter get, final BoolSetter set) {
        return new Entry() {
            @Override
            public void draw(int x, int y, int w, int h, int mx, int my) {
                boolean hov = GuiUtil.inside(mx, my, x, y, w, h);
                if (hov) GuiUtil.fill(x - 2, y, x + w + 2, y + h - 1, 0x18FFFFFF);
                fontRendererObj.drawString(label, (float) x, (float) (y + 5), GuiUtil.TEXT, false);
                GuiUtil.drawToggle(x + w - 26, y + 3, get.get());
            }

            @Override
            public void click() {
                set.set(!get.get());
            }
        };
    }

    private Entry cycleEntry(final String label, final StrGetter val, final Runnable cycle) {
        return new Entry() {
            @Override
            public void draw(int x, int y, int w, int h, int mx, int my) {
                boolean hov = GuiUtil.inside(mx, my, x, y, w, h);
                if (hov) GuiUtil.fill(x - 2, y, x + w + 2, y + h - 1, 0x18FFFFFF);
                fontRendererObj.drawString(label, (float) x, (float) (y + 5), GuiUtil.TEXT, false);
                String t = "< " + val.get() + " >";
                int bw = Math.min(w / 2, fontRendererObj.getStringWidth(t) + 10);
                GuiUtil.box(x + w - bw, y + 1, bw, 15, hov ? GuiUtil.CTRL_HOV : GuiUtil.CTRL_BG, GuiUtil.BORDER);
                String shown = GuiUtil.trim(fontRendererObj, t, bw - 6);
                GuiUtil.drawCentered(fontRendererObj, shown, x + w - bw / 2, y + 5, GuiUtil.ACCENT, false);
            }

            @Override
            public void click() {
                cycle.run();
            }
        };
    }

    private interface BoolGetter { boolean get(); }
    private interface BoolSetter { void set(boolean v); }
    private interface StrGetter { String get(); }
}
