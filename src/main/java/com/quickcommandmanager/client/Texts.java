package com.quickcommandmanager.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class Texts {
    private Texts() {}

    static MutableComponent tr(String key, Object... args) {
        return Component.translatable("quickcommandmanager." + key, args);
    }
}
