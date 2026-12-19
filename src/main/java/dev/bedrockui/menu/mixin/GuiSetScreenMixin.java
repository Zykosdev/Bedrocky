package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZPause;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swap the vanilla pause menu for the Bedrock style one. */
@Mixin(targets = "net.minecraft.client.gui.Gui", remap = false)
public abstract class GuiSetScreenMixin {
    // Bedrock's menu animations: remember which screen we leave (runs before the swaps below)
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), remap = false, require = 0)
    private void orevista$animFrom(Screen screen, CallbackInfo ci) {
        try { dev.bedrockui.menu.ZAnim.beforeSet(((Gui) (Object) this).screen()); } catch (Throwable ignored) {}
    }

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("RETURN"), remap = false, require = 0)
    private void orevista$animTo(Screen screen, CallbackInfo ci) {
        try { dev.bedrockui.menu.ZAnim.afterSet(((Gui) (Object) this).screen()); } catch (Throwable ignored) {}
    }

    // the same size on every monitor: Bedrock's GUI scale while a Bedrocky screen is open (ZScale)
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("RETURN"), remap = false, require = 0)
    private void orevista$scale(Screen screen, CallbackInfo ci) {
        dev.bedrockui.menu.ZScale.check();
    }

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bedrockui$pause(Screen screen, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZGuard.building > 0) { ci.cancel(); return; }
        // while the Marketplace installs a mod through Hotwire, Hotwire's own pages (its error report) stay closed
        // the settings' preview asked the game for a "Create a new world" screen: keep it there, show nothing meanwhile
        if (screen != null && dev.bedrockui.menu.ZOrevista.captureCreateUntil > System.currentTimeMillis()) {
            if (screen.getClass().getName().equals("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen")) { dev.bedrockui.menu.ZOrevista.capturedCreate = screen; dev.bedrockui.menu.ZOrevista.captureCreateUntil = 0; }
            String cn = screen.getClass().getName();
            if (cn.endsWith(".CreateWorldScreen") || cn.endsWith(".GenericMessageScreen")) { ci.cancel(); return; }
        }
        if (screen != null && dev.bedrockui.menu.ZStore.captureHotwire && screen.getClass().getName().startsWith("dev.moon.hotwire")) { dev.bedrockui.menu.ZStore.capturedHotwire = screen; ci.cancel(); return; }
        if (screen != null && System.currentTimeMillis() < dev.bedrockui.menu.ZStore.hideHotwireUntil && screen.getClass().getName().startsWith("dev.moon.hotwire")) { ci.cancel(); return; }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && dev.bedrockui.menu.ZPrefs.modStyle && dev.bedrockui.menu.ZLibIpn.isLibIpnConfig(screen)
                && !("," + dev.bedrockui.menu.ZPrefs.modStyleExclude.replace(" ", "") + ",").toLowerCase(java.util.Locale.ROOT).contains(",libipn,")) {
            try {
                Screen z = new dev.bedrockui.menu.ZLibIpn(screen);
                ci.cancel();
                ((Gui) (Object) this).setScreen(z);
                return;
            } catch (Throwable t) { System.out.println("[Orevista/libIPN] " + t); }
        }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && screen.getClass().getName().equals("net.irisshaders.iris.gui.screen.ShaderPackScreen")) {
            // Iris' shader packs: Orevista's Bedrock style screen instead (its pack settings stay Iris' own)
            Screen z = dev.bedrockui.menu.ZIrisShaders.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && screen.getClass().getName().equals("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen")) {
            // Sodium's video settings (and the pages Iris / Sodium Extra add): Orevista's Bedrock style screen
            Screen z = dev.bedrockui.menu.ZSodium.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && screen.getClass().getName().equals("net.minecraft.client.gui.screens.DeathScreen")) {
            // Bedrock's death screen (its buttons press Java's own)
            Screen z = dev.bedrockui.menu.ZDeath.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && screen.getClass().getName().equals("net.minecraft.client.gui.screens.packs.PackSelectionScreen")) {
            // the game's resource packs: Bedrock's "Global Resources" instead (data packs keep the vanilla screen)
            Screen z = dev.bedrockui.menu.ZResourcePacks.replace(screen, ((Gui) (Object) this).screen());
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (screen != null && !dev.bedrockui.menu.ZLock.ON && screen.getClass().getName().startsWith("com.viaversion.viafabricplus.screen.impl.")) {
            // ViaFabricPlus' version lists (opened from anywhere, e.g. Mod Menu): Orevista's Bedrock style one instead
            Screen z = dev.bedrockui.menu.ZViaVersions.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (screen != null && screen.getClass().getName().equals("dev.bedrockui.BedrockPauseScreen")) {
            // bedrock-ui's own pause menu: show ours instead
            for (java.lang.reflect.Field f : screen.getClass().getDeclaredFields()) {
                if (PauseScreen.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        PauseScreen ps = (PauseScreen) f.get(screen);
                        if (ps != null) {
                            ci.cancel();
                            if (dev.bedrockui.menu.ZPrefs.pauseMenu()) { ((Gui) (Object) this).setScreen(new ZPause(ps)); return; }
                            // Orevista's pause menu off: Java's own, with its buttons (that inner one has none)
                            Screen java = ps;
                            try { java = PauseScreen.class.getConstructor(boolean.class).newInstance(true); } catch (Throwable ignored) {}
                            ((Gui) (Object) this).setScreen(java);
                            return;
                        }
                    } catch (Throwable ignored) {}
                }
            }
        }
        // Immersive Interfaces is on: the screens it redraws stay Java's
        if (dev.bedrockui.menu.ZImmersive.skip(screen)) return;
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.enchantMenu && screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.EnchantmentScreen")) {
            try {
                Object menu = screen.getClass().getMethod("getMenu").invoke(screen);
                if (menu instanceof net.minecraft.world.inventory.AbstractContainerMenu m) {
                    ci.cancel();
                    ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZEnchant(screen, m));
                    return;
                }
            } catch (Throwable t) { System.out.println("[Orevista/Enchant] " + t); }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.worldMenu
                && screen.getClass().getName().equals("net.minecraft.client.gui.screens.WorldOptionsScreen")) {
            // Bedrock's world settings while playing
            Screen z = dev.bedrockui.menu.ZWorldOptions.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.bedMenu
                && screen.getClass().getName().equals("net.minecraft.client.gui.screens.InBedChatScreen")) {
            // Bedrock's bed screen
            Screen z = dev.bedrockui.menu.ZBed.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.structureMenu
                && screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen")) {
            // Bedrock's structure block screen
            Screen z = dev.bedrockui.menu.ZStructure.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.commandMenu
                && (screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.CommandBlockEditScreen") || screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.MinecartCommandBlockEditScreen"))) {
            // Bedrock's command block screen
            Screen z = dev.bedrockui.menu.ZCommand.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.bookMenu
                && (screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.BookViewScreen") || screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.LecternScreen")
                    || screen.getClass().getName().equals("net.minecraft.client.gui.screens.inventory.BookEditScreen"))) {
            // Bedrock's open book (written books and the lectern)
            Screen z = dev.bedrockui.menu.ZBook.replace(screen);
            if (z != null) { ci.cancel(); ((Gui) (Object) this).setScreen(z); return; }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null) {
            // Bedrock's hopper, dispenser / dropper, horse / llama, beacon and villager trading screens
            String n = screen.getClass().getName(), pre = "net.minecraft.client.gui.screens.inventory.";
            int mode = -1;
            if (dev.bedrockui.menu.ZPrefs.hopperMenu && n.equals(pre + "HopperScreen")) mode = dev.bedrockui.menu.ZChest.HOPPER;
            if (dev.bedrockui.menu.ZPrefs.dispenserMenu && n.equals(pre + "DispenserScreen")) mode = dev.bedrockui.menu.ZChest.DISPENSER;
            if (dev.bedrockui.menu.ZPrefs.mountMenu && (n.equals(pre + "HorseInventoryScreen") || n.equals(pre + "NautilusInventoryScreen"))) mode = dev.bedrockui.menu.ZChest.MOUNT;
            if (dev.bedrockui.menu.ZPrefs.beaconMenu && n.equals(pre + "BeaconScreen")) mode = dev.bedrockui.menu.ZChest.BEACON;
            if (dev.bedrockui.menu.ZPrefs.tradeMenu && n.equals(pre + "MerchantScreen")) mode = dev.bedrockui.menu.ZChest.TRADE;
            if (mode >= 0) {
                try {
                    Object menu = screen.getClass().getMethod("getMenu").invoke(screen);
                    Object mount = null;
                    if (mode == dev.bedrockui.menu.ZChest.MOUNT)
                        for (Class<?> k = screen.getClass(); k != null && mount == null; k = k.getSuperclass())
                            try { java.lang.reflect.Field f = k.getDeclaredField("mount"); f.setAccessible(true); mount = f.get(screen); } catch (NoSuchFieldException ignored) {}
                    if (menu instanceof net.minecraft.world.inventory.AbstractContainerMenu m && m.slots.size() >= 36) {
                        ci.cancel();
                        ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZChest(m, screen.getTitle(), mode, mount));
                        return;
                    }
                } catch (Throwable t) { System.out.println("[Orevista/Container] " + t); }
            }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && dev.bedrockui.menu.ZPrefs.chestMenu) {
            String n = screen.getClass().getName();
            if (n.equals("net.minecraft.client.gui.screens.inventory.ContainerScreen") || n.equals("net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen")) {
                try {
                    Object menu = screen.getClass().getMethod("getMenu").invoke(screen);
                    if (menu instanceof net.minecraft.world.inventory.AbstractContainerMenu m && dev.bedrockui.menu.ZChest.fits(m)) {
                        ci.cancel();
                        ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZChest(m, screen.getTitle()));
                        return;
                    }
                } catch (Throwable t) { System.out.println("[Orevista/Chest] " + t); }
            }
        }
        if (!dev.bedrockui.menu.ZLock.ON && screen != null && (dev.bedrockui.menu.ZPrefs.invMenu || dev.bedrockui.menu.ZPrefs.tableMenu || dev.bedrockui.menu.ZPrefs.furnaceMenu || dev.bedrockui.menu.ZPrefs.anvilMenu || dev.bedrockui.menu.ZPrefs.loomMenu || dev.bedrockui.menu.ZPrefs.brewMenu || dev.bedrockui.menu.ZPrefs.smithMenu
                || dev.bedrockui.menu.ZPrefs.crafterMenu || dev.bedrockui.menu.ZPrefs.cutterMenu || dev.bedrockui.menu.ZPrefs.grindMenu || dev.bedrockui.menu.ZPrefs.cartoMenu)) {
            String n = screen.getClass().getName();
            if (dev.bedrockui.menu.ZPrefs.invMenu && (n.equals("net.minecraft.client.gui.screens.inventory.InventoryScreen") || n.equals("net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen"))) {
                ci.cancel();
                ((Gui) (Object) this).setScreen(dev.bedrockui.menu.ZPrefs.uiPocket ? new dev.bedrockui.menu.ZInventoryPocket() : new dev.bedrockui.menu.ZInventory());
                return;
            }
            // Bedrock's furnace, blast furnace and smoker (classic layout only; the pocket layout keeps Java's)
            int fk = n.equals("net.minecraft.client.gui.screens.inventory.FurnaceScreen") ? 1 : n.equals("net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen") ? 2 : n.equals("net.minecraft.client.gui.screens.inventory.SmokerScreen") ? 3 : 0;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.anvilMenu && n.equals("net.minecraft.client.gui.screens.inventory.AnvilScreen")) fk = 4;   // the anvil (same screen class)
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.loomMenu && n.equals("net.minecraft.client.gui.screens.inventory.LoomScreen")) fk = 5;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.brewMenu && n.equals("net.minecraft.client.gui.screens.inventory.BrewingStandScreen")) fk = 6;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.smithMenu && n.equals("net.minecraft.client.gui.screens.inventory.SmithingScreen")) fk = 7;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.crafterMenu && n.equals("net.minecraft.client.gui.screens.inventory.CrafterScreen")) fk = 8;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.cutterMenu && n.equals("net.minecraft.client.gui.screens.inventory.StonecutterScreen")) fk = 9;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.grindMenu && n.equals("net.minecraft.client.gui.screens.inventory.GrindstoneScreen")) fk = 10;
            if (fk == 0 && dev.bedrockui.menu.ZPrefs.cartoMenu && n.equals("net.minecraft.client.gui.screens.inventory.CartographyTableScreen")) fk = 11;
            if (fk > 0 && (fk >= 4 || dev.bedrockui.menu.ZPrefs.furnaceMenu) && !dev.bedrockui.menu.ZPrefs.uiPocket) {
                try {
                    Object menu = screen.getClass().getMethod("getMenu").invoke(screen);
                    if (menu instanceof net.minecraft.world.inventory.AbstractContainerMenu m) {
                        ci.cancel();
                        ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZInventory(m, fk));
                        return;
                    }
                } catch (Throwable t) { System.out.println("[Orevista/Furnace] " + t); }
            }
            if (dev.bedrockui.menu.ZPrefs.tableMenu && n.equals("net.minecraft.client.gui.screens.inventory.CraftingScreen")) {
                try {
                    Object menu = screen.getClass().getMethod("getMenu").invoke(screen);
                    if (menu instanceof net.minecraft.world.inventory.AbstractContainerMenu m) {
                        ci.cancel();
                        ((Gui) (Object) this).setScreen(dev.bedrockui.menu.ZPrefs.uiPocket ? new dev.bedrockui.menu.ZInventoryPocket(m) : new dev.bedrockui.menu.ZInventory(m));
                        return;
                    }
                } catch (Throwable t) { System.out.println("[Orevista/Inventory] crafting table " + t); }
            }
        }
        if (screen != null && !dev.bedrockui.menu.ZPlay.classic && dev.bedrockui.menu.ZPrefs.menuPlay && screen.getClass().getName().endsWith(".SelectWorldScreen")) {
            Screen parent = null;
            for (Class<?> k = screen.getClass(); k != null && parent == null; k = k.getSuperclass()) {
                for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                    if (Screen.class.isAssignableFrom(f.getType())) {
                        try { f.setAccessible(true); parent = (Screen) f.get(screen); break; } catch (Throwable ignored) {}
                    }
                }
            }
            ci.cancel();
            ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZPlay(parent, screen));
            return;
        }
        if (screen != null && !dev.bedrockui.menu.ZServers.classic && dev.bedrockui.menu.ZPrefs.menuServers && screen.getClass().getName().equals("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen")) {
            ci.cancel();
            ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZServers(dev.bedrockui.menu.ZServers.parentOf(screen), screen));
            return;
        }
        if (screen != null && dev.bedrockui.menu.ZPrefs.menuRealms && screen.getClass().getName().equals("com.mojang.realmsclient.gui.screens.configuration.RealmsConfigureWorldScreen")) {
            ci.cancel();
            ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZRealmHub(screen));
            return;
        }
        if (screen != null && dev.bedrockui.menu.ZPrefs.menuRealms && screen.getClass().getName().equals("com.mojang.realmsclient.RealmsMainScreen")) {
            ci.cancel();
            ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZRealms(dev.bedrockui.menu.ZRealms.parentOf(screen), screen));
            return;
        }
        if (screen != null && !dev.bedrockui.menu.ZCreate.classic && dev.bedrockui.menu.ZPrefs.menuCreate && screen.getClass().getName().equals("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen")) {
            Screen wrapped = dev.bedrockui.menu.ZCreate.wrap(screen);
            if (wrapped != screen) {
                ci.cancel();
                ((Gui) (Object) this).setScreen(wrapped);
                return;
            }
        }
        if (screen != null && !dev.bedrockui.menu.ZSettings.classic && dev.bedrockui.menu.ZPrefs.menuSettings && screen.getClass().getName().equals("net.minecraft.client.gui.screens.options.OptionsScreen")) {
            Screen parent = null;
            try {
                java.lang.reflect.Field f = screen.getClass().getDeclaredField("lastScreen");
                f.setAccessible(true);
                parent = (Screen) f.get(screen);
            } catch (Throwable ignored) {}
            ci.cancel();
            ((Gui) (Object) this).setScreen(parent instanceof dev.bedrockui.menu.ZSettings z ? z : new dev.bedrockui.menu.ZSettings(parent));
            return;
        }
        if (screen != null && !dev.bedrockui.menu.ZPrefs.titleScreen() && screen.getClass().getName().equals("dev.bedrockui.BedrockTitleScreen")) {
            // Orevista's title is off: show the real Java one, not the first version's
            Screen v = null;
            try { java.lang.reflect.Field f = screen.getClass().getDeclaredField("vanilla"); f.setAccessible(true); v = (Screen) f.get(screen); } catch (Throwable ignored) {}
            if (v == null) try { v = (Screen) Class.forName("net.minecraft.client.gui.screens.TitleScreen").getConstructor().newInstance(); } catch (Throwable ignored) {}
            if (v != null) { ci.cancel(); ((Gui) (Object) this).setScreen(v); return; }
        }
        if (screen != null && !dev.bedrockui.menu.ZTitle.classic && dev.bedrockui.menu.ZPrefs.titleScreen()) {
            String n = screen.getClass().getName();
            Screen vanillaTitle = null;
            boolean isTitle = false;
            for (Class<?> k = screen.getClass(); k != null; k = k.getSuperclass())
                if (k.getName().equals("net.minecraft.client.gui.screens.TitleScreen")) { isTitle = true; break; }
            if (isTitle) vanillaTitle = screen;
            else if (n.equals("dev.bedrockui.BedrockTitleScreen")) {
                try { java.lang.reflect.Field f = screen.getClass().getDeclaredField("vanilla"); f.setAccessible(true); vanillaTitle = (Screen) f.get(screen); } catch (Throwable ignored) {}
                if (vanillaTitle == null) try { vanillaTitle = (Screen) Class.forName("net.minecraft.client.gui.screens.TitleScreen").getConstructor().newInstance(); } catch (Throwable ignored) {}
            }
            if (vanillaTitle != null) {
                ci.cancel();
                ((Gui) (Object) this).setScreen(new dev.bedrockui.menu.ZTitle(vanillaTitle));
                return;
            }
        }
        if (screen == null || screen.getClass() != PauseScreen.class || !dev.bedrockui.menu.ZPrefs.pauseMenu()) return;
        try {
            java.lang.reflect.Field f = PauseScreen.class.getDeclaredField("showPauseMenu");
            f.setAccessible(true);
            if (!f.getBoolean(screen)) return;
        } catch (Throwable ignored) {}
        ci.cancel();
        ((Gui) (Object) this).setScreen(new ZPause((PauseScreen) screen));
    }
}
