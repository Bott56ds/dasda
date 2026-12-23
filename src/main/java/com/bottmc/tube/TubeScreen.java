package com.bottmc.tube;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;

public class TubeScreen extends Screen {
    private boolean moving, resizing;
    private double grabX, grabY;
    public TubeScreen() { super(Component.literal("BottTube")); }

    private void button(String text, int slot, Runnable run) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> run.run()).bounds(2 + slot * 40, 4, 39, 20).build());
    }

    @Override protected void init() {
        button("Videos", 0, () -> Tube.load("https://www.youtube.com"));
        button("Shorts", 1, () -> Tube.load("https://www.youtube.com/shorts"));
        button("Live", 2, () -> Tube.load("https://www.youtube.com/live"));
        button("Paste", 3, () -> {
            String s = minecraft.keyboardHandler.getClipboard().trim();
            if (s.matches("https://(www\\.|m\\.)?(youtube\\.com|youtu\\.be)/\\S*")) Tube.load(s);
        });
        button("Vol -", 4, () -> Tube.volume = Math.max(0, Tube.volume - 10));
        button("Vol +", 5, () -> Tube.volume = Math.min(100, Tube.volume + 10));
        button("Pin", 6, () -> Tube.pinned = !Tube.pinned);
        button("Stop", 7, () -> { Tube.stop(); minecraft.gui.setScreen(null); });
        button("Out", 8, () -> { Tube.scale = Math.min(8, Tube.scale + 1); Tube.fit(); });
        button("In", 9, () -> { Tube.scale = Math.max(1, Tube.scale - 1); Tube.fit(); });
        Tube.ensure();
        if (Tube.browser != null) Tube.browser.setFocus(true);
    }

    @Override public void tick() { Tube.ensure(); }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(Tube.x, Tube.y - 12, Tube.x + Tube.w, Tube.y, 0xFF17181D);
        g.text(font, "Drag to move | Vol " + Tube.volume + "% | Pin " + (Tube.pinned ? "ON" : "OFF"), Tube.x + 3, Tube.y - 10, 0xFF2FE6D0);
        g.fill(Tube.x, Tube.y, Tube.x + Tube.w, Tube.y + Tube.h, 0xFF000000);
        if (Tube.browser == null) g.text(font, "Loading browser (first time downloads it)", Tube.x + 4, Tube.y + 4, 0xFFFFFFFF);
        Tube.draw(g);
        g.fill(Tube.x + Tube.w, Tube.y + Tube.h, Tube.x + Tube.w + 8, Tube.y + Tube.h + 8, 0xFF2FE6D0);
        super.extractRenderState(g);
    }

    private boolean inside(double mx, double my) {
        return mx >= Tube.x && my >= Tube.y && mx < Tube.x + Tube.w && my < Tube.y + Tube.h;
    }
    private MouseButtonEvent local(MouseButtonEvent e) {
        return new MouseButtonEvent((e.x() - Tube.x) * Tube.scale, (e.y() - Tube.y) * Tube.scale, e.buttonInfo());
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        boolean left = e.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if (left && e.x() >= Tube.x && e.x() < Tube.x + Tube.w && e.y() >= Tube.y - 12 && e.y() < Tube.y) {
            moving = true; grabX = e.x() - Tube.x; grabY = e.y() - Tube.y; return true;
        }
        if (left && e.x() >= Tube.x + Tube.w && e.x() < Tube.x + Tube.w + 8 && e.y() >= Tube.y + Tube.h && e.y() < Tube.y + Tube.h + 8) {
            resizing = true; return true;
        }
        if (Tube.browser != null && inside(e.x(), e.y())) { Tube.browser.onMouseClicked(local(e), doubled); return true; }
        return super.mouseClicked(e, doubled);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (moving) {
            Tube.x = (int) Math.max(0, Math.min(width - 40, e.x() - grabX));
            Tube.y = (int) Math.max(38, Math.min(height - 20, e.y() - grabY));
        } else if (resizing) {
            Tube.w = (int) Math.max(100, Math.min(width, e.x() - Tube.x));
            Tube.h = (int) Math.max(80, Math.min(height, e.y() - Tube.y));
        } else mouseMoved(e.x(), e.y());
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (resizing && Tube.browser != null) Tube.fit();
        else if (!moving && Tube.browser != null) Tube.browser.onMouseReleased(local(e));
        moving = resizing = false;
        return super.mouseReleased(e);
    }
    @Override public void mouseMoved(double mx, double my) {
        if (Tube.browser != null && inside(mx, my)) Tube.browser.onMouseMoved((int) ((mx - Tube.x) * Tube.scale), (int) ((my - Tube.y) * Tube.scale));
    }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (Tube.browser != null && inside(mx, my)) Tube.browser.onMouseScrolled((int) ((mx - Tube.x) * Tube.scale), (int) ((my - Tube.y) * Tube.scale), v);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_ESCAPE || Tube.browser == null) return super.keyPressed(e);
        Tube.browser.onKeyPressed(e);
        return true;
    }
    @Override public boolean keyReleased(KeyEvent e) {
        if (Tube.browser != null) Tube.browser.onKeyReleased(e);
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (Tube.browser != null) Tube.browser.onCharTyped(e);
        return true;
    }
    @Override public boolean isInputCaptured() { return true; }
    @Override public void removed() { Tube.save(); }
    @Override public boolean isPauseScreen() { return false; }
}
