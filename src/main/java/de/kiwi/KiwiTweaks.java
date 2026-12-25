package de.kiwi;

import com.mojang.blaze3d.platform.InputConstants;
import de.kiwi.config.Config;
import de.kiwi.gui.KiwiScreen;
import de.kiwi.gui.MissingItemsScreen;
import de.kiwi.gui.Ui;
import de.kiwi.inventory.KitSorter;
import de.kiwi.modules.Module;
import de.kiwi.modules.Modules;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Keys;
import de.kiwi.util.Mc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Einstieg der Mod: Tasten, Ereignisse, HUD. */
public final class KiwiTweaks implements ClientModInitializer {
    public static String VERSION = "1.0.0";
    public static KeyMapping OPEN_KEY;

    @Override
    public void onInitializeClient() {
        FabricLoader.getInstance().getModContainer("kiwi_tweaks").ifPresent(c -> VERSION = c.getMetadata().getVersion().getFriendlyString());
        Modules.init();
        Config.load();

        // ---------------- Tasten (änderbar im Kiwi-Menü und unter Optionen → Steuerung)
        KeyMapping.Category cat = KeyMapping.Category.register(Mc.kiwi("main"));
        OPEN_KEY = key("open", Keys.RIGHT_SHIFT, cat);
        for (Module m : Modules.ALL) {
            if (m == Modules.GENERAL) continue;
            int def = m == Modules.INVSEE ? Keys.I : m == Modules.KITS ? Keys.K : Keys.UNKNOWN;
            m.key = key(m.id, def, cat);
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_KEY.consumeClick()) if (Mc.screen() == null) Mc.setScreen(new KiwiScreen());
            for (Module m : Modules.ALL) {
                if (m.key == null) continue;
                while (m.key.consumeClick()) if (Mc.screen() == null) m.onKeyPressed();
            }
            for (Module m : Modules.ALL) {
                if (!m.enabled) continue;
                try { m.tick(); } catch (Throwable e) { System.err.println("[Kiwi Tweaks] Fehler in " + m.id + ": " + e); }
            }
            KitSorter.tick();
            Config.tick();
        });

        // ---------------- HUD
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Mc.kiwi("hud"), (g, delta) -> {
            for (Module m : Modules.ALL) {
                if (!m.enabled) continue;
                try { m.renderHud(g); } catch (Throwable e) { /* HUD-Fehler sollen das Spiel nicht stören */ }
            }
            Draw.alpha = 1f;
        });

        // ---------------- Inventare: Highlight + „Missing Items“-Knopf
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof AbstractContainerScreen<?> acs) {
                ScreenEvents.afterExtract(screen).register((scr, g, mouseX, mouseY, delta) -> {
                    try { Modules.HIGHLIGHT.renderScreen(acs, g); } catch (Throwable ignored) { }
                });
            }
            if (screen instanceof InventoryScreen inv && Modules.KITS.enabled && Modules.KITS.button.value) {
                int bw = 52, bh = 16;
                final int left = Mc.intField(inv, "leftPos", (w - 176) / 2), top = Mc.intField(inv, "topPos", (h - 166) / 2);
                final int bx = Math.min(left + 176 + 4, w - bw - 2), by = top + 166 - bh;
                Screens.getWidgets(screen).add(Button.builder(Component.literal("Kit ✓"), b -> Mc.setScreen(new MissingItemsScreen(screen)))
                        .bounds(bx, by, bw, bh).build());
                ScreenEvents.afterExtract(screen).register((scr, g, mouseX, mouseY, delta) -> {
                    boolean hover = mouseX >= bx && mouseY >= by && mouseX < bx + bw && mouseY < by + bh;
                    int acc = Modules.GENERAL.accent();
                    Draw.alpha = 1f;
                    Draw.round(g, bx, by, bx + bw, by + bh, 4, Colors.lighten(Ui.PANEL_HI, hover ? 0.15f : 0.05f), Ui.BG2);
                    Draw.roundBorder(g, bx, by, bx + bw, by + bh, 4, hover ? acc : Colors.withAlpha(acc, 150));
                    Ui.kiwiLogo(g, bx + 9, by + 8, 5);
                    Draw.textFlat(g, "Kit", bx + 18, by + 4, Ui.TEXT);
                    var cmp = Mc.mc().player != null && !Modules.KITS.activeKit().isEmpty()
                            ? new de.kiwi.inventory.KitCompare(Modules.KITS.activeKit(), Mc.mc().player.getInventory()) : null;
                    if (cmp != null) {
                        String s = cmp.missing > 0 ? "✕" + cmp.missing : cmp.wrongPlace > 0 ? "↕" + cmp.wrongPlace : "✔";
                        int c = cmp.missing > 0 ? Ui.RED : cmp.wrongPlace > 0 ? Ui.YELLOW : acc;
                        Draw.textFlat(g, s, bx + bw - 4 - Draw.width(s), by + 4, c);
                    }
                });
            }
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiwi_tweaks." + name, InputConstants.Type.KEYBOARD, code, cat));
    }
}
