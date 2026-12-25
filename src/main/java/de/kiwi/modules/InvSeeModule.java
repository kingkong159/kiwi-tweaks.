package de.kiwi.modules;

import de.kiwi.gui.InvSeeScreen;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * InvSee (legale Version).
 * 1. Tastendruck: Spieler anvisieren → wird markiert (dezente Partikel + Name oben am Bildschirm).
 * 2. Tastendruck: Fenster mit Name, Rüstung, Haupt- und Nebenhand des Spielers.
 *
 * Wichtig: Auf Servern schickt Minecraft nur die SICHTBARE Ausrüstung anderer Spieler an deinen PC
 * (Rüstung + Hände). Das restliche Inventar kennt dein PC gar nicht – das zu „lesen“ wäre ein Exploit.
 * In deiner eigenen Einzelspielerwelt (und als LAN-Gastgeber) darf die Mod das volle Inventar zeigen,
 * weil der Server dort auf deinem eigenen PC läuft.
 */
public final class InvSeeModule extends Module {
    public final Setting.Slider range = add(new Setting.Slider("range", "Reichweite", "Wie weit du Spieler auswählen kannst", 40, 5, 100, 1, " Blöcke"));
    public final Setting.Color markColor = add(new Setting.Color("mark_color", "Markierungsfarbe", "Farbe der Markierung", 0xFF7ED957, false));
    public final Setting.Mode markStyle = add(new Setting.Mode("mark_style", "Markierung", "Wie der Spieler markiert wird", 0, "Ring", "Pfeil", "Nur Name"));
    public final Setting.Slider timeout = add(new Setting.Slider("timeout", "Auswahl-Dauer", "Nach wie vielen Sekunden die Markierung verschwindet", 30, 5, 120, 5, " s"));

    public UUID target;
    public String targetName = "";
    private long markedAt;
    private int t;

    public InvSeeModule() { super("invsee", "InvSee", "Spieler markieren und seine sichtbare Ausrüstung ansehen.", Category.PVP, true); }

    @Override public boolean hasCustomPanel() { return true; }

    public Player targetPlayer() {
        Minecraft mc = Mc.mc();
        if (target == null || mc.level == null) return null;
        for (Player p : mc.level.players()) if (p.getUUID().equals(target)) return p;
        return null;
    }

    @Override public void onKeyPressed() { onKey(); }
    @Override public String keyHint() { return "1× drücken: angeschauten Spieler markieren, 2× drücken: Ausrüstung öffnen"; }

    /** Wird von der InvSee-Taste aufgerufen. */
    public void onKey() {
        if (!enabled) return;
        Minecraft mc = Mc.mc();
        if (mc.player == null) return;
        Player looked = lookedAt();
        Player cur = targetPlayer();
        if (cur != null && (looked == null || looked == cur)) {
            Mc.setScreen(new InvSeeScreen(cur));
            return;
        }
        if (looked != null) {
            target = looked.getUUID();
            targetName = looked.getName().getString();
            markedAt = System.currentTimeMillis();
            Mc.actionbar("§a✔ §f" + targetName + " §7markiert – Taste nochmal drücken zum Öffnen");
        } else {
            Mc.actionbar("§7Schau einen Spieler an, um ihn zu markieren");
        }
    }

    private Player lookedAt() {
        Minecraft mc = Mc.mc();
        if (mc.hitResult instanceof EntityHitResult eh && eh.getEntity() instanceof Player p && p != mc.player) return p;
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        Player best = null; double bestDist = range.value;
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.isSpectator() || p.isInvisible()) continue;
            AABB box = p.getBoundingBox().inflate(0.3);
            Vec3 end = eye.add(look.scale(range.value));
            var hit = box.clip(eye, end);
            if (hit.isPresent()) {
                double d = hit.get().distanceTo(eye);
                if (d < bestDist && mc.player.hasLineOfSight(p)) { bestDist = d; best = p; }
            }
        }
        return best;
    }

    @Override
    public void tick() {
        if (target == null) return;
        Player p = targetPlayer();
        long age = System.currentTimeMillis() - markedAt;
        if (p == null) { if (age > 3000) clear(); return; }
        if (age > timeout.value * 1000) { clear(); return; }
        if (markStyle.is("Nur Name")) return;
        t++;
        if (t % 2 != 0) return;
        DustParticleOptions o = new DustParticleOptions(markColor.get() & 0xFFFFFF, 0.7f);
        double top = p.getY() + p.getBbHeight() + 0.45;
        if (markStyle.is("Ring")) {
            for (int i = 0; i < 3; i++) {
                double a = t * 0.2 + i * Math.PI * 2 / 3;
                Mc.mc().level.addParticle(o, p.getX() + Math.cos(a) * 0.35, top, p.getZ() + Math.sin(a) * 0.35, 0, 0, 0);
            }
        } else {
            double bob = Math.sin(t * 0.15) * 0.1;
            Mc.mc().level.addParticle(o, p.getX(), top + 0.25 + bob, p.getZ(), 0, 0, 0);
            Mc.mc().level.addParticle(o, p.getX(), top + 0.1 + bob, p.getZ(), 0, 0, 0);
        }
    }

    public void clear() { target = null; targetName = ""; }

    @Override
    public void renderHud(GuiGraphicsExtractor g) {
        Player p = targetPlayer();
        if (p == null) return;
        int w = g.guiWidth();
        String s = "◎ " + targetName + "  " + Math.round(p.distanceTo(Mc.mc().player)) + "m";
        int tw = Draw.width(s) + 12, x = w / 2 - tw / 2, y = 4;
        Draw.round(g, x, y, x + tw, y + 14, 4, 0xA0101410);
        Draw.roundBorder(g, x, y, x + tw, y + 14, 4, Colors.withAlpha(markColor.opaque(), 150));
        Draw.text(g, s, x + 6, y + 3, markColor.opaque());
    }

    public static boolean isOwnWorld() { return Mc.mc().hasSingleplayerServer() && Mc.mc().getSingleplayerServer() != null; }
}
