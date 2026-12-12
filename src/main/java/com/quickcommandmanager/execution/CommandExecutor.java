package com.quickcommandmanager.execution;

import com.quickcommandmanager.data.CommandText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Runs commands exactly as if the player typed them in chat. They go through
 * the vanilla command packet, so the server applies its normal permission
 * checks. Nothing here can bypass those restrictions.
 */
public final class CommandExecutor {
    private CommandExecutor() {}

    /** @return true if the command was handed to the game. */
    public static boolean execute(String rawCommand) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.connection == null) {
            return false;
        }
        if (!CommandText.isValidCommand(rawCommand)) {
            player.displayClientMessage(
                    Component.translatable("quickcommandmanager.message.empty_command")
                            .withStyle(ChatFormatting.RED), true);
            return false;
        }
        player.connection.sendCommand(CommandText.toServerCommand(rawCommand));
        return true;
    }
}
