package com.quickcommandmanager;

import com.mojang.logging.LogUtils;
import com.quickcommandmanager.client.ClientEvents;
import com.quickcommandmanager.data.CommandStore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Client-only mod. Commands are sent through the vanilla command packet, so
 * the server decides whether the player may run them.
 */
@Mod(value = QuickCommandManager.MOD_ID, dist = Dist.CLIENT)
public class QuickCommandManager {
    public static final String MOD_ID = "quickcommandmanager";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QuickCommandManager(IEventBus modEventBus, ModContainer container) {
        CommandStore.get().load();
        modEventBus.addListener(ClientEvents::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(ClientEvents::onClientTick);
    }
}
