package de.kiwi.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * Alle Stellen, an denen die Mod einfache Minecraft-Methoden benutzt, gesammelt an einem Ort.
 * (Bei einem neuen Minecraft-Update muss man meist nur hier etwas anpassen.)
 */
public final class Mc {
    private Mc() {}

    public static Minecraft mc() { return Minecraft.getInstance(); }
    public static void setScreen(Screen s) { mc().gui.setScreen(s); }
    public static Screen screen() { return mc().gui.screen(); }
    public static boolean inWorld() { return mc().player != null && mc().level != null; }

    public static void actionbar(String msg) {
        if (mc().player != null) mc().player.sendOverlayMessage(Component.literal(msg));
    }
    public static void chat(String msg) {
        if (mc().player != null) mc().player.sendSystemMessage(Component.literal(msg));
    }

    public static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    public static String id(ItemStack s) { return s.isEmpty() ? "minecraft:air" : id(s.getItem()); }

    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    public static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, k -> {
            try { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(k))); } catch (Exception e) { return ItemStack.EMPTY; }
        });
    }
    private static final Map<String, String> NAMES = new HashMap<>();
    public static String name(String id) {
        return NAMES.computeIfAbsent(id, k -> {
            ItemStack s = stack(k);
            return s.isEmpty() ? k.substring(k.indexOf(':') + 1) : s.getHoverName().getString();
        });
    }

    /** Ganzzahliges Feld per Name lesen (26.x ist nicht mehr verschleiert, die Namen stimmen also). */
    public static int intField(Object o, String name, int def) {
        Class<?> c = o.getClass();
        while (c != null) {
            try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.getInt(o); }
            catch (NoSuchFieldException e) { c = c.getSuperclass(); }
            catch (Throwable t) { return def; }
        }
        return def;
    }

    // ---------- Linke Maustaste direkt abfragen (für Schieberegler, falls Loslassen-Ereignisse fehlen) ----------
    private static java.lang.reflect.Method glfwGet, mhLeft;
    private static long windowHandle;
    private static boolean glfwTried, mhTried;
    /** null = nicht abfragbar, sonst true/false */
    public static Boolean leftDown() {
        Boolean r = null;
        try {
            if (!mhTried) { mhTried = true; try { mhLeft = mc().mouseHandler.getClass().getMethod("isLeftPressed"); } catch (Throwable t) { mhLeft = null; } }
            if (mhLeft != null) r = (Boolean) mhLeft.invoke(mc().mouseHandler);
        } catch (Throwable ignored) { }
        try {
            if (!glfwTried) {
                glfwTried = true;
                Class<?> c = Class.forName("org.lwjgl.glfw.GLFW");
                glfwGet = c.getMethod("glfwGetMouseButton", long.class, int.class);
                windowHandle = findWindowHandle();
                if (windowHandle == 0) glfwGet = null;
            }
            if (glfwGet != null) {
                boolean g = ((Integer) glfwGet.invoke(null, windowHandle, 0)) == 1;
                r = (r != null && r) || g;
            }
        } catch (Throwable t) { glfwGet = null; }
        return r;
    }

    private static long findWindowHandle() {
        try {
            Object win = null;
            for (String n : new String[]{"getWindow", "window"}) {
                try { win = mc().getClass().getMethod(n).invoke(mc()); if (win != null) break; } catch (Throwable ignored) { }
            }
            if (win == null) return 0;
            for (String n : new String[]{"handle", "getWindow", "getHandle", "window"}) {
                try {
                    java.lang.reflect.Method m = win.getClass().getMethod(n);
                    if (m.getReturnType() == long.class) return (Long) m.invoke(win);
                } catch (Throwable ignored) { }
            }
            for (java.lang.reflect.Field f : win.getClass().getDeclaredFields()) {
                if (f.getType() == long.class && f.getName().toLowerCase().contains("handle")) { f.setAccessible(true); return f.getLong(win); }
            }
        } catch (Throwable ignored) { }
        return 0;
    }

    /** Feld per Name lesen/schreiben (beliebiger Typ). */
    public static java.lang.reflect.Field field(Class<?> c, String name) {
        while (c != null) {
            try { java.lang.reflect.Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
            catch (NoSuchFieldException e) { c = c.getSuperclass(); }
            catch (Throwable t) { return null; }
        }
        return null;
    }

    /** Eine Videoeinstellung (OptionInstance) per Name setzen, z. B. "glintSpeed". */
    public static void setOption(String name, Object value) {
        try {
            Object opt = mc().options.getClass().getMethod(name).invoke(mc().options);
            for (java.lang.reflect.Method m : opt.getClass().getMethods())
                if (m.getName().equals("set") && m.getParameterCount() == 1) { m.invoke(opt, value); return; }
        } catch (Throwable ignored) { }
    }
    public static Object getOption(String name) {
        try {
            Object opt = mc().options.getClass().getMethod(name).invoke(mc().options);
            return opt.getClass().getMethod("get").invoke(opt);
        } catch (Throwable t) { return null; }
    }

    public static Identifier kiwi(String path) { return Identifier.fromNamespaceAndPath("kiwi_tweaks", path); }
}
