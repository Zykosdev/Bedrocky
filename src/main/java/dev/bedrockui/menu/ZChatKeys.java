package dev.bedrockui.menu;

import net.minecraft.client.gui.screens.Screen;

/** Small public bridge for the chat mixin. */
public final class ZChatKeys {
    private ZChatKeys() {}
    public static boolean blank(Screen s) { return ZChat.value(s).isBlank(); }
}
