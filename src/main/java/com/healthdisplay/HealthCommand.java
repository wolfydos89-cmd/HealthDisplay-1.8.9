package com.healthdisplay;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

import java.util.Arrays;
import java.util.List;

public class HealthCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "healthdisplay";
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("hd", "hdisplay");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/healthdisplay [edit]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length > 0 && (args[0].equalsIgnoreCase("edit") || args[0].equalsIgnoreCase("hud") || args[0].equalsIgnoreCase("pos"))) {
            HealthDisplayMod.queueScreen(new HealthHudEditorScreen(null));
        } else {
            HealthDisplayMod.queueScreen(new HealthConfigScreen(null));
        }
    }
}
