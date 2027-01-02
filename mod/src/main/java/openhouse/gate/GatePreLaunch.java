package openhouse.gate;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class GatePreLaunch implements PreLaunchEntrypoint {
    @Override public void onPreLaunch() {
        if (Gate.off()) return;
        Adopt.run();

        if (Gate.v7() && System.getProperty("java.locale.providers") == null) System.setProperty("java.locale.providers", "COMPAT,CLDR");

        if (Gate.copy().equals("71") && !System.getProperty("openhouse.pack", "").isEmpty()) {
            try { Class.forName("net.minecraft.core.Global").getField("TEXTURE_ATLAS_WIDTH_TILES").setInt(null, 64); }
            catch (Throwable t) { System.out.println("[openhouse] 7.1 atlas: couldn't widen it: " + t); }
        }
        ((PreLaunchEntrypoint) Gate.make("openhouse.mod.OpenHousePreLaunch")).onPreLaunch();
    }
}
