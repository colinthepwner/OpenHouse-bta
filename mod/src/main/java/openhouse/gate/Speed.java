package openhouse.gate;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class Speed {
    public static final List<String> KEYS = Arrays.asList("zipshare", "quickwait", "biomelater", "earlyjoin", "steadygc", "classarchive", "handoff",
            "dirtyfast", "nospin", "cavecull", "frustumfast", "rainfast", "chunksettle", "particlefast", "preload", "threadmesh", "lod", "savelock", "meshbudget", "farlod", "decospread", "tickedge", "fargen", "loadedfast");

    static final Map<String, String> MIXIN = new HashMap<>();
    static {
        for (String m : new String[] { "ZipShareTexMixin", "ZipSharePackMixin", "ZipShareLangMixin" }) MIXIN.put(m, "zipshare");
        MIXIN.put("SoundWakeMixin", "quickwait");
        MIXIN.put("BiomeLaterMixin", "biomelater"); MIXIN.put("BiomeLaterMapMixin", "biomelater");
        MIXIN.put("DirtyFastMixin", "dirtyfast"); MIXIN.put("DirtyFastChunkMixin", "dirtyfast");
        MIXIN.put("NoSpinMixin", "nospin");
        for (String m : new String[] { "CaveCullMixin", "CaveCullChunkMixin", "CaveCullBuildMixin" }) MIXIN.put(m, "cavecull");
        MIXIN.put("FrustumFastMixin", "frustumfast"); MIXIN.put("FrustumFastCullMixin", "frustumfast");
        MIXIN.put("RainFastMixin", "rainfast");
        MIXIN.put("ChunkSettleMixin", "chunksettle"); MIXIN.put("ChunkSettleMpMixin", "chunksettle");
        MIXIN.put("ParticleFastMixin", "particlefast");
        MIXIN.put("PreLoadMixin", "preload"); MIXIN.put("PreLoadKeepMixin", "preload");
        for (String m : new String[] { "SaveLockMixin", "SaveLockThreadMixin", "SaveLockAccess" }) MIXIN.put(m, "savelock");
        MIXIN.put("MeshBudgetMixin", "meshbudget"); MIXIN.put("MeshBudgetFrameMixin", "meshbudget");
        MIXIN.put("DecoSpreadMixin", "decospread");
        MIXIN.put("TickEdgeMixin", "tickedge"); MIXIN.put("TickEdgeValidMixin", "tickedge"); MIXIN.put("TickEdgeQueueMixin", "tickedge");
        MIXIN.put("FarGenMixin", "fargen"); MIXIN.put("FarGenValidMixin", "fargen"); MIXIN.put("FarGenQueueMixin", "fargen"); MIXIN.put("LoadedFastMixin", "loadedfast");
        MIXIN.put("FarDrawMixin", "farlod"); MIXIN.put("FarFogMixin", "farlod"); MIXIN.put("FarCullMixin", "farlod");
    }

    static final Map<String, String> NEEDS = new HashMap<>();
    static { NEEDS.put("nospin", "dirtyfast"); NEEDS.put("cavecull", "dirtyfast"); NEEDS.put("frustumfast", "cavecull"); }

    static Map<String, Boolean> on;
    static final Map<String, String> why = new LinkedHashMap<>();

    public static boolean on(String key) {
        Map<String, Boolean> m = on;
        if (m == null) m = decide();
        Boolean b = m.get(key);
        return b != null && b;
    }

    public static synchronized String why(String key) { if (on == null) decide(); return why.get(key); }

    public static String key_of(String mixin) { return MIXIN.get(mixin.substring(mixin.lastIndexOf('.') + 1)); }

    static synchronized Map<String, Boolean> decide() {
        if (on != null) return on;
        Map<String, Boolean> m = new HashMap<>();
        Properties f = file();
        boolean v7;
        try { v7 = Gate.v7(); } catch (Throwable t) { v7 = false; }
        for (String k : KEYS) {

            boolean b = !(v7 && (k.equals("threadmesh") || k.equals("preload") || k.equals("savelock") || k.equals("meshbudget") || k.equals("farlod") || k.equals("decospread") || k.equals("tickedge") || k.equals("fargen") || k.equals("loadedfast")));
            String fv = f.getProperty(k);
            if (fv != null) { fv = fv.trim(); if (fv.equalsIgnoreCase("false")) b = false; else if (fv.equalsIgnoreCase("true")) b = true; }
            String sv = System.getProperty("openhouse." + k);
            if ("0".equals(sv)) b = false; else if ("1".equals(sv)) b = true;
            if (!b) why.put(k, "switched off");
            m.put(k, b);
        }

        try {
            for (Map.Entry<String, String> e : Clash.check(m).entrySet())
                if (m.get(e.getKey())) { m.put(e.getKey(), false); why.put(e.getKey(), e.getValue()); }
        } catch (Throwable t) {
            System.out.println("[openhouse] clash check failed, render speed bits off to be safe: " + t);
            for (String k : Clash.RENDER) if (m.get(k)) { m.put(k, false); why.put(k, "clash check failed"); }
        }
        for (boolean again = true; again; ) {
            again = false;
            for (Map.Entry<String, String> e : NEEDS.entrySet())
                if (m.get(e.getKey()) && !m.get(e.getValue())) { m.put(e.getKey(), false); why.put(e.getKey(), "needs " + e.getValue()); again = true; }
        }
        for (Map.Entry<String, String> e : why.entrySet())
            if (!e.getValue().equals("switched off")) System.out.println("[openhouse] " + e.getKey() + " off for this run: " + e.getValue());
        on = m;
        return m;
    }

    static Properties file() {
        Properties p = new Properties();
        try {
            Adopt.run();
            File f = new File(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile(), "openhouse/openhouse.properties");
            if (f.isFile()) try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(r); }
        } catch (Throwable t) { }
        return p;
    }
}
