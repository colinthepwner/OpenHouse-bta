package openhouse.mod.beta.client;

import openhouse.mod.beta.game.Minecraft;

import java.awt.Canvas;
import java.awt.Container;

public final class Pane extends Canvas {
    private final Container frame = new Container() {
        @Override public int getWidth() { return Pane.this.getWidth(); }
        @Override public int getHeight() { return Pane.this.getHeight(); }
    };
    @Override public int getWidth() { return Minecraft.theMinecraft.field_2802; }
    @Override public int getHeight() { return Minecraft.theMinecraft.field_2803; }
    @Override public Container getParent() { return frame; }

    public static Canvas make() { return System.getProperty("os.name", "").toLowerCase().contains("mac") ? null : new Pane(); }
}
