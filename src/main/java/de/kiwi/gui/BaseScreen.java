package de.kiwi.gui;

import de.kiwi.modules.Modules;
import de.kiwi.util.Anim;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Keys;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Gemeinsame Grundlage für kleinere Kiwi-Fenster (InvSee, Missing Items). */
public abstract class BaseScreen extends Screen {
    protected final Ui ui = new Ui();
    protected final Screen parent;
    private final long openedAt = System.currentTimeMillis();
    private int curMx, curMy;
    protected int W, H;
    protected float scroll, scrollTarget;

    protected BaseScreen(String title, Screen parent) { super(Component.literal(title)); this.parent = parent; }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        super.init();
        addWidget(Button.builder(Component.empty(), b -> ui.pendingLeft = true).bounds(0, 0, width, height).build());
    }

    /** Fenstergröße (lokal, unskaliert). */
    protected abstract int[] size();
    protected abstract void body(GuiGraphicsExtractor g);

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        if (mx >= 0 && my >= 0 && mx < width && my < height) { curMx = mx; curMy = my; }
        float openP = Modules.GENERAL.animations.value ? Anim.easeOut((System.currentTimeMillis() - openedAt) / 200f) : 1f;
        float S = Modules.GENERAL.scale.value * (0.95f + 0.05f * openP);
        int[] sz = size();
        W = (int) Math.min(sz[0], width / S - 10);
        H = (int) Math.min(sz[1], height / S - 10);
        float ox = (width - W * S) / 2f, oy = (height - H * S) / 2f;
        Draw.alpha = openP;
        Draw.rect(g, 0, 0, width, height, Colors.withAlpha(0, (int) (255 * Modules.GENERAL.dim.value)));
        Draw.push(g);
        Draw.translate(g, ox, oy);
        Draw.scale(g, S);
        ui.begin(g, (curMx - ox) / S, (curMy - oy) / S);
        Draw.alpha = openP * Modules.GENERAL.opacity.value;
        Draw.glow(g, 0, 0, W, H, 8, ui.accent(), 6);
        Draw.round(g, 0, 0, W, H, 8, Ui.BG, Ui.BG2);
        Draw.roundBorder(g, 0, 0, W, H, 8, Ui.LINE);
        Draw.alpha = openP;
        Draw.round(g, 1, 1, W - 1, 26, 8, 0xFF1A1E23, 0xFF15181C);
        Draw.rect(g, 1, 26, W - 1, 27, Ui.LINE);
        Ui.kiwiLogo(g, 14, 13, 7);
        Draw.text(g, title.getString(), 26, 9, Ui.TEXT);
        ui.icon(W - 20, 6, "✕", "Schließen (Esc)", this::onClose);
        body(g);
        if (ui.tooltip != null) { Draw.layer(g); ui.drawTooltip(W, H); }
        ui.end();
        Draw.pop(g);
        Draw.alpha = 1f;
    }

    @Override public void onClose() { Mc.setScreen(parent); }

    @Override public boolean isMouseOver(double mx, double my) { return true; }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        ui.eventDown = true;
        if (e.button() == 1) ui.pendingRight = true; else ui.pendingLeft = true;
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) { ui.eventDown = false; return true; }

    @Override
    public boolean mouseScrolled(double rawX, double rawY, double sx, double sy) { scrollTarget -= (float) sy * 24; return true; }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == Keys.ESCAPE) { onClose(); return true; }
        if (Mc.mc().options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
