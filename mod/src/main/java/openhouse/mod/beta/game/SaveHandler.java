package openhouse.mod.beta.game;

import java.io.File;
import net.minecraft.core.world.save.LevelStorage;

public class SaveHandler implements ISaveHandler {
    public final LevelStorage ls;
    public File saveDirectory;
    public SaveHandler(LevelStorage ls) { this.ls = ls; saveDirectory = getSaveDirectory(); }
    public File getMapFileFromName(String n) {
        File f = ls == null ? null : ls.getDataFile(n);
        return f != null ? f : new File(remote(), "data/" + n + ".dat");
    }

    public File getSaveDirectory() {
        File f = ls == null ? null : ls.getDataFile("x");
        return f != null && f.getParentFile() != null && f.getParentFile().getParentFile() != null ? f.getParentFile().getParentFile() : remote();
    }

    static File remote() {
        File d = new File(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile(), "openhouse/beta-remote");
        d.mkdirs();
        return d;
    }
}
