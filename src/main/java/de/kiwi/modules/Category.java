package de.kiwi.modules;

public enum Category {
    COSMETICS("Cosmetics", "✦"),
    ITEM("Item Settings", "⚔"),
    TOTEM("Totem Settings", "✚"),
    GLINT("Enchanting Glint", "✧"),
    PVP("PvP Modules", "☠"),
    INVENTORY("Inventory Manager", "▦"),
    HIGHLIGHT("Inventory Highlight", "◈"),
    GENERAL("General Settings", "⚙");

    public final String label, icon;
    Category(String label, String icon) { this.label = label; this.icon = icon; }
}
