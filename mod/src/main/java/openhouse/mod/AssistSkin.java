package openhouse.mod;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class AssistSkin {
    private AssistSkin() { }

    public static final String URL = "https://openhouse.invalid/assist/skin.png";
    static final String RES = "/assets/openhouse/assist/skin.png";

    public static UUID id(String name) { return UUID.nameUUIDFromBytes(("OpenHouseAssist:" + name).getBytes(StandardCharsets.UTF_8)); }

    public static boolean is(UUID u, String name) { return u != null && name != null && u.equals(id(name)); }

    public static java.awt.image.BufferedImage image() throws java.io.IOException {
        try (java.io.InputStream in = AssistSkin.class.getResourceAsStream(RES)) {
            if (in == null) throw new java.io.IOException("no " + RES);
            return javax.imageio.ImageIO.read(in);
        }
    }
}
