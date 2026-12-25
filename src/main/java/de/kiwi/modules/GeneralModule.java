package de.kiwi.modules;

/** Allgemeine Einstellungen des Kiwi-Menüs. Kann nicht ausgeschaltet werden. */
public final class GeneralModule extends Module {
    public final Setting.Slider scale = add(new Setting.Slider("gui_scale", "Menü-Größe", "Wie groß das Kiwi-Menü ist", 1f, 0.6f, 1.6f, 0.05f, "×"));
    public final Setting.Slider opacity = add(new Setting.Slider("opacity", "Menü-Deckkraft", "Wie durchsichtig das Menü ist", 0.94f, 0.4f, 1f, 0.02f, ""));
    public final Setting.Slider dim = add(new Setting.Slider("dim", "Hintergrund abdunkeln", "Wie stark das Spiel hinter dem Menü abgedunkelt wird", 0.45f, 0f, 0.9f, 0.05f, ""));
    public final Setting.Bool animations = add(new Setting.Bool("animations", "Animationen", "Weiche Übergänge im Menü", true));
    public final Setting.Color accent = add(new Setting.Color("accent", "Akzentfarbe", "Farbe für Knöpfe und Markierungen", 0xFF7ED957, false));
    public final Setting.Bool pause = add(new Setting.Bool("pause", "Spiel pausieren", "Einzelspieler pausiert, solange das Menü offen ist", false));
    public final Setting.Bool tooltips = add(new Setting.Bool("tooltips", "Beschreibungen", "Erklärungen beim Drüberfahren anzeigen", true));
    public final Setting.Action resetAll = add(new Setting.Action("reset_all", "Alles zurücksetzen", "Setzt ALLE Module auf Standard (Kits bleiben)", () -> {
        for (Module m : Modules.ALL) m.resetSettings();
        de.kiwi.config.Config.save();
    }));

    public GeneralModule() { super("general", "General Settings", "Größe, Transparenz, Farben und Animationen des Menüs.", Category.GENERAL, true); }

    public int accent() { return accent.opaque(); }

    @Override public void setEnabled(boolean on) { enabled = true; }
}
