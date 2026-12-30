package com.healthdisplay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;

@Mod(
        modid = HealthDisplayMod.MODID,
        name = HealthDisplayMod.NAME,
        version = HealthDisplayMod.VERSION,
        clientSideOnly = true,
        acceptedMinecraftVersions = "[1.8.9]",
        guiFactory = "com.healthdisplay.HealthGuiFactory"
)
public class HealthDisplayMod {
    public static final String MODID = "healthdisplay";
    public static final String NAME = "Health Display";
    public static final String VERSION = "1.0.0";

    public static final HealthConfig CONFIG = new HealthConfig();
    public static KeyBinding keyConfig;
    public static KeyBinding keyEditHud;

    private static GuiScreen pendingScreen;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        File cfgDir = event.getModConfigurationDirectory();
        CONFIG.setFile(new File(cfgDir, "healthdisplay.properties"));
        CONFIG.load();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        keyConfig = new KeyBinding("key.healthdisplay.config", Keyboard.KEY_NONE, "Health Display");
        keyEditHud = new KeyBinding("key.healthdisplay.edit_hud", Keyboard.KEY_NONE, "Health Display");
        ClientRegistry.registerKeyBinding(keyConfig);
        ClientRegistry.registerKeyBinding(keyEditHud);

        MinecraftForge.EVENT_BUS.register(new HealthOverlayHandler());
        ClientCommandHandler.instance.registerCommand(new HealthCommand());
    }

    public static void queueScreen(GuiScreen screen) {
        pendingScreen = screen;
    }

    static void flushPendingScreen() {
        if (pendingScreen != null) {
            GuiScreen s = pendingScreen;
            pendingScreen = null;
            Minecraft.getMinecraft().displayGuiScreen(s);
        }
    }
}
