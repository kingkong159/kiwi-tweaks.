package de.kiwi.modules;

import de.kiwi.util.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;

/** Treffer-Effekt: Wenn du etwas schlägst, sprühen bunte Partikel. Rein optisch und nur für dich sichtbar. */
public final class HitEffectModule extends Module {
    public final Setting.Color color = add(new Setting.Color("color", "Farbe", "Farbe der Treffer-Partikel", 0xFF7ED957, false));
    public final Setting.Slider amount = add(new Setting.Slider("amount", "Menge", "Partikel pro Treffer", 12, 4, 40, 1, ""));
    private boolean wasDown;

    public HitEffectModule() { super("hit_effect", "Treffer-Effekt", "Bunte Partikel, wenn du einen Gegner triffst.", Category.COSMETICS, false); }

    @Override
    public void tick() {
        Minecraft mc = Mc.mc();
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasDown && mc.hitResult instanceof EntityHitResult eh && mc.level != null) {
            Entity e = eh.getEntity();
            DustParticleOptions o = new DustParticleOptions(color.get() & 0xFFFFFF, 1.2f);
            for (int i = 0; i < amount.value; i++) {
                double a = Math.random() * Math.PI * 2, r = 0.3 + Math.random() * 0.4;
                mc.level.addParticle(o, e.getX() + Math.cos(a) * r, e.getY() + Math.random() * e.getBbHeight(), e.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        }
        wasDown = down;
    }
}
