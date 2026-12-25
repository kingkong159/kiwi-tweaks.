package de.kiwi.modules;

import java.util.ArrayList;
import java.util.List;

/** Liste aller Module. */
public final class Modules {
    private Modules() {}

    public static final List<Module> ALL = new ArrayList<>();

    public static GeneralModule GENERAL;
    public static CosmeticsModule COSMETICS;
    public static HitEffectModule HIT_EFFECT;
    public static ItemModelModule ITEM_MODEL;
    public static TotemModule TOTEM;
    public static GlintModule GLINT;
    public static InvSeeModule INVSEE;
    public static PvpModules.ArmorHud ARMOR_HUD;
    public static PvpModules.TotemCounter TOTEM_COUNTER;
    public static PvpModules.Cps CPS;
    public static PvpModules.LowHealth LOW_HEALTH;
    public static KitModule KITS;
    public static HighlightModule HIGHLIGHT;

    public static void init() {
        GENERAL = reg(new GeneralModule());
        COSMETICS = reg(new CosmeticsModule());
        HIT_EFFECT = reg(new HitEffectModule());
        ITEM_MODEL = reg(new ItemModelModule());
        TOTEM = reg(new TotemModule());
        GLINT = reg(new GlintModule());
        INVSEE = reg(new InvSeeModule());
        ARMOR_HUD = reg(new PvpModules.ArmorHud());
        TOTEM_COUNTER = reg(new PvpModules.TotemCounter());
        CPS = reg(new PvpModules.Cps());
        LOW_HEALTH = reg(new PvpModules.LowHealth());
        KITS = reg(new KitModule());
        HIGHLIGHT = reg(new HighlightModule());
    }

    private static <T extends Module> T reg(T m) { ALL.add(m); return m; }

    public static List<Module> of(Category c) {
        List<Module> l = new ArrayList<>();
        for (Module m : ALL) if (m.category == c) l.add(m);
        return l;
    }

    public static Module byId(String id) { for (Module m : ALL) if (m.id.equals(id)) return m; return null; }
}
