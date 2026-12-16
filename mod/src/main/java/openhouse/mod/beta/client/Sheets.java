package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.texture.Texture;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

final class Sheets {
    private Sheets() { }
    static final Map<String, Texture> MADE = new HashMap<>();
    static Object packs;

    static boolean has(String p) { return p.equals("/gui/gui.png") || p.equals("/gui/icons.png") || p.equals("/font/default.png"); }
    static int id(String p) {
        Minecraft mc = Minecraft.getMinecraft();

        Object now = new java.util.ArrayList<>(mc.textureManager.texturePacks.selectedPacks);
        if (!now.equals(packs)) { packs = now; MADE.clear(); }
        return MADE.computeIfAbsent(p, k -> mc.textureManager.loadBufferedTexture(paint(k))).id();
    }

    static void put(Graphics2D g, String sprite, int x, int y) {
        try { g.drawImage(Minecraft.getMinecraft().textureManager.getImage("/assets/minecraft/textures/" + sprite + ".png"), x, y, null); } catch (Throwable ignored) { }
    }
    static BufferedImage paint(String p) {
        if (p.startsWith("/font/")) return font();
        BufferedImage b = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        if (p.equals("/gui/gui.png")) {
            put(g, "gui/sprites/hud/hotbar", 0, 0);
            put(g, "gui/sprites/hud/hotbar_selection", 0, 22);
            put(g, "gui/sprites/widgets/button/button_disabled", 0, 46);
            put(g, "gui/sprites/widgets/button/button", 0, 66);
            put(g, "gui/sprites/widgets/button/button_highlighted", 0, 86);
        } else {
            put(g, "gui/sprites/hud/crosshair", 0, 0);
            String h = "gui/sprites/hud/heart/";
            put(g, h + "container", 16, 0); put(g, h + "container_blinking", 25, 0);
            put(g, h + "survival/full", 52, 0); put(g, h + "survival/half", 61, 0);
            put(g, h + "survival/full_blinking", 70, 0); put(g, h + "survival/half_blinking", 79, 0);
            put(g, "gui/sprites/hud/armor_empty", 16, 9); put(g, "gui/sprites/hud/armor_half", 25, 9); put(g, "gui/sprites/hud/armor_full", 34, 9);
            put(g, "gui/sprites/hud/air", 16, 18); put(g, "gui/sprites/hud/air_pop", 25, 18);
        }
        g.dispose();
        return b;
    }

    static BufferedImage font() {
        BufferedImage b = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB), f = null;
        String s = openhouse.mod.beta.game.ChatAllowedCharacters.allowedCharacters;
        int page = -1;
        for (int i = 0; i < s.length(); i++) {
            int c = s.charAt(i), at = i + 32;
            if (c >> 8 != page) f = Minecraft.getMinecraft().textureManager.getImage(String.format("/assets/minecraft/textures/gui/font/default/font_%02X.png", page = c >> 8));
            if (f == null) continue;
            int w = f.getWidth() / 16;
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) b.setRGB(at % 16 * 8 + x, at / 16 * 8 + y, f.getRGB((c % 16) * w + x * w / 8, (c / 16 % 16) * w + y * w / 8));
        }
        return b;
    }
}
