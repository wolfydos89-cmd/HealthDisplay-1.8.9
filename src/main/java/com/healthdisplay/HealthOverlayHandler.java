package com.healthdisplay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class HealthOverlayHandler {
    private final HealthRenderer.Metrics metrics = new HealthRenderer.Metrics();

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!HealthDisplayMod.CONFIG.enabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.gameSettings.hideGUI) return;
        if (mc.currentScreen instanceof HealthHudEditorScreen) return;
        if (HealthDisplayMod.CONFIG.onlySurvivalAdventure) {
            if (mc.thePlayer.isSpectator()) return;
            if (mc.playerController != null && !mc.playerController.gameIsSurvivalOrAdventure()) return;
        }

        ScaledResolution sr = event.resolution != null ? event.resolution : new ScaledResolution(mc);
        HealthRenderer.draw(mc, HealthDisplayMod.CONFIG, sr.getScaledWidth(), sr.getScaledHeight(), false, metrics);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) return;

        if (HealthDisplayMod.keyConfig != null && HealthDisplayMod.keyConfig.isPressed()) {
            mc.displayGuiScreen(new HealthConfigScreen(null));
        } else if (HealthDisplayMod.keyEditHud != null && HealthDisplayMod.keyEditHud.isPressed()) {
            mc.displayGuiScreen(new HealthHudEditorScreen(null));
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        HealthDisplayMod.flushPendingScreen();
    }
}
