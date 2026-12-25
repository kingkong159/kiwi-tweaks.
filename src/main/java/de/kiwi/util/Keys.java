package de.kiwi.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Tasten-Codes (wie GLFW) und Hilfen zum Umbelegen von Tasten mit Konflikt-Erkennung. */
public final class Keys {
    private Keys() {}

    public static final int UNKNOWN = -1, SPACE = 32, ESCAPE = 256, ENTER = 257, TAB = 258, BACKSPACE = 259, DELETE = 261,
            RIGHT = 262, LEFT = 263, DOWN = 264, UP = 265, RIGHT_SHIFT = 344, LEFT_SHIFT = 340, I = 73, K = 75, F = 70, A = 65, Z = 90;

    /** Buchstabe/Zahl für Texteingaben aus einem Tasten-Code (ohne Umlaute). */
    public static String chr(int key, int mods) {
        boolean shift = (mods & 1) != 0;
        if (key >= 65 && key <= 90) { char c = (char) key; return String.valueOf(shift ? c : Character.toLowerCase(c)); }
        if (key >= 48 && key <= 57) {
            if (!shift) return String.valueOf((char) key);
            return key == 49 ? "!" : key == 55 ? "/" : key == 56 ? "(" : key == 57 ? ")" : "";
        }
        if (key >= 320 && key <= 329) return String.valueOf((char) ('0' + key - 320)); // Ziffernblock
        switch (key) {
            case 32: return " ";
            case 45: return shift ? "_" : "-";
            case 46: return shift ? ":" : ".";
            case 44: return shift ? ";" : ",";
            case 47: return shift ? "_" : "-";   // deutsche Tastatur: -/_ liegt hier
            case 39: return "#";
            default: return "";
        }
    }

    // ------------------------------------------------------------------ Umbelegen
    public static String name(KeyMapping k) {
        if (k == null) return "?";
        if (unbound(k)) return "—";
        String s = k.getTranslatedKeyMessage().getString();
        return s.length() > 10 ? s.substring(0, 10) : s;
    }

    public static boolean unbound(KeyMapping k) {
        try { return (Boolean) k.getClass().getMethod("isUnbound").invoke(k); } catch (Throwable t) { return false; }
    }

    public static void set(KeyMapping k, int code) {
        try {
            InputConstants.Key key = InputConstants.Type.KEYBOARD.getOrCreate(code);
            Method m = null;
            for (Method mm : KeyMapping.class.getMethods())
                if (mm.getName().equals("setKey") && mm.getParameterCount() == 1) m = mm;
            if (m != null) m.invoke(k, key);
            for (Method mm : KeyMapping.class.getMethods())
                if (mm.getName().equals("resetMapping") && mm.getParameterCount() == 0) mm.invoke(null);
            Mc.mc().options.save();
        } catch (Throwable e) {
            System.err.println("[Kiwi Tweaks] Taste konnte nicht gesetzt werden: " + e);
        }
    }

    public static void reset(KeyMapping k) {
        try {
            Object def = KeyMapping.class.getMethod("getDefaultKey").invoke(k);
            for (Method mm : KeyMapping.class.getMethods())
                if (mm.getName().equals("setKey") && mm.getParameterCount() == 1) mm.invoke(k, def);
            for (Method mm : KeyMapping.class.getMethods())
                if (mm.getName().equals("resetMapping") && mm.getParameterCount() == 0) mm.invoke(null);
            Mc.mc().options.save();
        } catch (Throwable e) {
            System.err.println("[Kiwi Tweaks] Taste konnte nicht zurückgesetzt werden: " + e);
        }
    }

    /** Andere Tasten-Belegungen (Minecraft + Mods), die dieselbe Taste benutzen. */
    public static List<String> conflicts(KeyMapping k) {
        List<String> out = new ArrayList<>();
        if (k == null || unbound(k)) return out;
        String mine = k.getTranslatedKeyMessage().getString();
        for (KeyMapping o : Mc.mc().options.keyMappings) {
            if (o == k || unbound(o)) continue;
            if (o.getTranslatedKeyMessage().getString().equals(mine)) {
                String n;
                try { n = net.minecraft.network.chat.Component.translatable(o.getName()).getString(); } catch (Throwable t) { n = "?"; }
                out.add(n);
            }
        }
        return out;
    }
}
