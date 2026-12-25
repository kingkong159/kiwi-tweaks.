package de.kiwi.modules;

import de.kiwi.util.Mc;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

/**
 * Cosmetics: Partikel-Effekte um den eigenen Spieler. Rein optisch – nur du siehst sie,
 * es gibt keinen Spielvorteil.
 */
public final class CosmeticsModule extends Module {
    public final Setting.Mode effect = add(new Setting.Mode("effect", "Effekt", "Welche Form die Partikel haben", 0,
            "Heiligenschein", "Aura", "Spirale", "Spur", "Flügel", "Orbit"));
    public final Setting.Mode particle = add(new Setting.Mode("particle", "Partikel", "Art der Partikel", 0,
            "Farbstaub", "Endstab", "Herzen", "Funken", "Schneeflocken", "Glut"));
    public final Setting.Color color = add(new Setting.Color("color", "Farbe", "Farbe des Farbstaubs", 0xFF7ED957, false));
    public final Setting.Slider strength = add(new Setting.Slider("strength", "Stärke", "Wie viele Partikel", 0.5f, 0.1f, 1f, 0.05f, ""));
    public final Setting.Slider size = add(new Setting.Slider("size", "Größe", "Größe des Farbstaubs", 1f, 0.4f, 2.5f, 0.1f, ""));
    public final Setting.Slider speed = add(new Setting.Slider("speed", "Tempo", "Wie schnell sich die Effekte drehen", 1f, 0.2f, 3f, 0.1f, "×"));
    public final Setting.Bool thirdOnly = add(new Setting.Bool("third_only", "Nur in 3. Person", "In der Ich-Ansicht ausblenden, damit nichts die Sicht stört", true));

    private int t;

    public CosmeticsModule() { super("cosmetics", "Partikel-Effekte", "Leuchtende Effekte um deinen Spieler – nur für dich sichtbar.", Category.COSMETICS, false); }

    private ParticleOptions options() {
        switch (particle.get()) {
            case "Endstab": return ParticleTypes.END_ROD;
            case "Herzen": return ParticleTypes.HEART;
            case "Funken": return ParticleTypes.ELECTRIC_SPARK;
            case "Schneeflocken": return ParticleTypes.SNOWFLAKE;
            case "Glut": return ParticleTypes.SMALL_FLAME;
            default: return new DustParticleOptions(color.get() & 0xFFFFFF, size.value);
        }
    }

    @Override
    public void tick() {
        Minecraft mc = Mc.mc();
        Player p = mc.player;
        if (p == null || mc.level == null) return;
        if (thirdOnly.value && mc.options.getCameraType() == CameraType.FIRST_PERSON) return;
        t++;
        int every = Math.max(1, Math.round(4 - strength.value * 3));
        if (t % every != 0) return;
        double x = p.getX(), y = p.getY(), z = p.getZ();
        double a = t * 0.15 * speed.value;
        int n = 1 + Math.round(strength.value * 3);
        ParticleOptions o = options();
        switch (effect.get()) {
            case "Heiligenschein": {
                for (int i = 0; i < n * 2; i++) {
                    double b = a + i * Math.PI * 2 / (n * 2);
                    spawn(o, x + Math.cos(b) * 0.4, y + p.getBbHeight() + 0.35, z + Math.sin(b) * 0.4);
                }
                break;
            }
            case "Aura": {
                for (int i = 0; i < n; i++) {
                    double b = Math.random() * Math.PI * 2, h = Math.random() * p.getBbHeight();
                    spawn(o, x + Math.cos(b) * 0.6, y + h, z + Math.sin(b) * 0.6);
                }
                break;
            }
            case "Spirale": {
                for (int i = 0; i < n; i++) {
                    double h = ((t * 0.05 * speed.value + i * 0.3) % 1.0) * p.getBbHeight();
                    double b = a * 2 + i * Math.PI;
                    spawn(o, x + Math.cos(b) * 0.55, y + h, z + Math.sin(b) * 0.55);
                }
                break;
            }
            case "Spur": {
                if (p.getDeltaMovement().horizontalDistanceSqr() < 0.001) break;
                for (int i = 0; i < n; i++) spawn(o, x + (Math.random() - 0.5) * 0.3, y + 0.1, z + (Math.random() - 0.5) * 0.3);
                break;
            }
            case "Flügel": {
                double yaw = Math.toRadians(p.yBodyRot);
                double bx = -Math.sin(yaw), bz = Math.cos(yaw);           // Blickrichtung
                double sx = Math.cos(yaw), sz = Math.sin(yaw);            // seitlich
                double flap = Math.sin(t * 0.25 * speed.value) * 0.15;
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 1; k <= 4; k++) {
                        double w = k * 0.18;
                        double hy = y + 1.2 + Math.sin(k * 0.7) * 0.25 + flap * k;
                        spawn(o, x - bx * (0.3 + flap) + sx * side * w, hy, z - bz * (0.3 + flap) + sz * side * w);
                    }
                }
                break;
            }
            default: { // Orbit: zwei Punkte kreisen schräg um dich
                for (int i = 0; i < 2; i++) {
                    double b = a * 1.5 + i * Math.PI;
                    spawn(o, x + Math.cos(b) * 0.8, y + 1 + Math.sin(b) * 0.5, z + Math.sin(b) * 0.8);
                }
            }
        }
    }

    private void spawn(ParticleOptions o, double x, double y, double z) {
        Mc.mc().level.addParticle(o, x, y, z, 0, 0, 0);
    }
}
