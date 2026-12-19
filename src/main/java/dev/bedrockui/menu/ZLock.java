package dev.bedrockui.menu;

/**
 * Crippled-build switch. In the normal mod this is false and nothing changes.
 * The "sample version" is compiled with ON = true: the Bedrock screens still appear, but the real actions
 * (create/import a world, equip skins and emotes, apply capes, the mod manager, the Bedrock inventory) do nothing,
 * so the build looks finished but is non-functional.
 */
public final class ZLock {
    private ZLock() {}
    public static final boolean ON = false;
}
