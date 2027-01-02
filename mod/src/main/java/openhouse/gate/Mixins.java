package openhouse.gate;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class Mixins implements IMixinConfigPlugin {
    boolean mine;

    static boolean handler;
    @Override public void onLoad(String pkg) {
        if (Gate.off()) { mine = false; return; }
        Adopt.run();

        if (!handler) { handler = true; try { org.spongepowered.asm.mixin.Mixins.registerErrorHandlerClass("openhouse.gate.MixinErrors"); } catch (Throwable ignored) { } }
        MixinPrecheck.run();

        if (Gate.copy().isEmpty()) openhouse.vt.PassesLive.hook();
        String c = Gate.copy();
        mine = c.isEmpty() ? pkg.startsWith("openhouse.mod.") : pkg.startsWith("openhouse.mod" + c + ".") || pkg.startsWith("openhouse.v" + c + ".");
    }
    @Override public String getRefMapperConfig() { return null; }

    static final String[] SOCIAL = { ".Voice", ".E4Voice", ".ScreenPauseMixin", ".ScreenSelectServerMixin", ".ScreenSelectServerRoomMixin",
        ".ScreenRightClickMixin", ".RichPresenceMixin" };
    static boolean social(String mixin) { for (String x : SOCIAL) if (mixin.contains(x)) return true; return false; }

    public static boolean in_way(String target, String mixin) {
        String w = MixinPrecheck.blocked(target, mixin);
        if (w == null) return false;
        if (MixinErrors.SKIPPED.add("openhouse " + mixin + " " + target))
            System.out.println("[openhouse] " + mixin.substring(mixin.lastIndexOf('.') + 1) + " left out of " + target.substring(target.lastIndexOf('.') + 1) + ": " + w);
        return true;
    }
    static final String[] MIXOFF = System.getProperty("openhouse.mixoff", "").split(",");
    static int guarded;
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (guarded < 64) { guarded++; PluginGuard.wrap_all(); }
        return fits(target, mixin) && !in_way(target, mixin);
    }
    boolean fits(String target, String mixin) {
        if (!mine) return false;
        if (Gate.rube() && social(mixin)) return false;
        for (String o : MIXOFF) if (!o.isEmpty() && mixin.contains(o)) return false;

        if (mixin.contains(".Sov") && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sovryncmds")) return false;

        if (mixin.endsWith(".ModMenuFaceMixin")) return Face.rube();
        if ((mixin.endsWith(".SovCommandsMixin") || mixin.endsWith(".SovAdminMixin")) && Gate.copy().matches("72|71|173")) return false;

        if (mixin.endsWith(".MeshCell71Mixin") && Gate.copy().matches("72|71|173")) return false;

        if ((mixin.endsWith(".BetaGuessAt") || mixin.endsWith(".BetaGuessMixin")) && !Gate.copy().isEmpty()) return false;
        boolean v7 = Gate.v7();
        if (mixin.endsWith(".NewerUnfinalMixin")) return !v7 && Unfinal.newer();
        if (v7 && (mixin.endsWith(".WorldSlotMixin") || mixin.endsWith(".StreamerChatMixin") || mixin.endsWith(".PlayerListNamesMixin"))) return false;

        if (v7 && mixin.endsWith(".ParticleFastMixin")) return false;

        if ("71".equals(Gate.copy()) && (mixin.endsWith(".ItemModelsMixin") || mixin.endsWith(".ItemModels8Mixin"))) return false;
        if (v7 && (mixin.endsWith(".AfkHold8Mixin") || mixin.endsWith(".AfkShadow8Mixin") || mixin.endsWith(".AfkLate8Mixin"))) return false;
        if (v7 && (mixin.endsWith(".Bucket7Mixin") || mixin.endsWith(".Bucket7KeepMixin") || mixin.endsWith(".Bucket7GroupMixin"))) return false;
        if (v7 && mixin.endsWith(".ArmorSlotsMixin")) return false;
        if (!"7".equals(Gate.copy()) && mixin.endsWith(".BetaMenu7Mixin")) return false;
        if (v7 && mixin.endsWith(".OlderCreativeMixin")) return false;
        if (v7 && (mixin.endsWith(".Terrain71Mixin") || mixin.endsWith(".FarDrawMixin") || mixin.endsWith(".FarFogMixin") || mixin.endsWith(".FarCullMixin") || mixin.contains(".FarGen") || mixin.endsWith(".LoadedFastMixin") || mixin.endsWith(".ChunkWakeMixin") || mixin.contains(".WorldThread"))) return false;
        if (v7 && (mixin.endsWith(".BlockLogicKeepMixin") || mixin.endsWith(".OldMeshMixin"))) return false;
        if (v7 && (mixin.contains(".Solo") || mixin.endsWith(".NetFastMixin"))) return false;
        if (v7 && (mixin.endsWith(".BlockFlags7Mixin") || mixin.endsWith(".PistonFlag7Mixin") || mixin.endsWith(".BlockDrop7Mixin") || mixin.endsWith(".Swim7Mixin") || mixin.endsWith(".Piston7Mixin") || mixin.endsWith(".DimOrderMixin"))) return false;
        if (v7 && (mixin.endsWith(".Settings7EarlyMixin") || mixin.endsWith(".TexNewMixin"))) return false;
        if (v7 && mixin.contains(".Splash") && !Gate.glfw()) return false;
        if (v7 && mixin.endsWith(".DimGapMixin")) return false;
        if (v7 && mixin.endsWith(".BlastKeysMixin")) return false;
        if (v7 && mixin.contains(".BetaDrawPack")) return false;
        if (v7 && !"7".equals(Gate.copy()) && mixin.contains(".Beta") && !mixin.endsWith(".BetaGamemodeMixin")) return false;

        if (!"71".equals(Gate.copy()) && (mixin.endsWith(".PaintingSheetMixin") || mixin.endsWith(".OptionsRegistry71Mixin")
                || mixin.endsWith(".OptionsPagesLate71Mixin") || mixin.endsWith(".DispatcherEarlyMixin") || mixin.endsWith(".MobSkin71Mixin"))) return false;

        if (mixin.endsWith(".PayloadFullMixin") && (!v7 || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("halplibe"))) return false;

        if (!"71".equals(Gate.copy()) && mixin.endsWith(".ItemStackTagMixin")) return false;

        if ((mixin.endsWith(".PayloadReadMixin") || mixin.endsWith(".PayloadBigMixin")) && !Gate.copy().matches("|7|731")) return false;

        if (mixin.endsWith(".ClientStartLate71Mixin") && (!Gate.copy().matches("7|731|730") || !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("halplibe"))) return false;
        if ("173".equals(Gate.copy()) && (mixin.endsWith(".WorldWeatherMixin") || mixin.endsWith(".PlayerLabelMixin") || mixin.endsWith(".AfkLateMixin") || mixin.endsWith(".WorldTypeSunMixin") || mixin.endsWith(".MobRendererAfkMixin") || mixin.endsWith(".ChatCodesMixin") || mixin.endsWith(".TextureFormatMixin") || mixin.endsWith(".EntityShadowMixin") || mixin.endsWith(".EntityFactoryMixin") || mixin.endsWith(".AfkShadowMixin") || mixin.endsWith(".RespawnIdMixin") || mixin.endsWith(".VoiceKeyMixin"))) return false;
        if (!"71".equals(Gate.copy()) && !"72".equals(Gate.copy()) && (mixin.endsWith(".TessVboOffMixin") || mixin.endsWith(".MobSkinVariantMixin") || mixin.endsWith(".PacketCap7xMixin") || mixin.endsWith(".WaterColorClampMixin"))) return false;

        if (("71".equals(Gate.copy()) || "72".equals(Gate.copy())) && (mixin.endsWith(".v" + Gate.copy() + ".mixin.BlocksMixin")
                || mixin.endsWith(".v" + Gate.copy() + ".mixin.FluidsMixin") || mixin.endsWith(".v" + Gate.copy() + ".mixin.FluidFlowMixin"))) return false;

        if (Gate.copy().matches("72|71|173") && mixin.endsWith(".LitNormalMixin")) return false;
        if (Gate.copy().matches("71|173") && mixin.endsWith(".LowLightMixin")) return false;
        if (v7 && (mixin.endsWith(".PreLoadMixin") || mixin.endsWith(".PreLoadKeepMixin"))) return false;

        if (Gate.copy().equals("173") && mixin.endsWith(".ScreenSelectServerRoomMixin")) return false;

        if (Gate.copy().equals("173") && (mixin.endsWith(".TreeDropMixin") || mixin.endsWith(".BlockDropMixin"))) return false;
        if (Gate.copy().equals("173") && mixin.endsWith(".OldConnectMixin")) return false;

        String k = Speed.key_of(mixin);
        if (k != null && !Speed.on(k)) return false;
        return v7 || !(mixin.endsWith(".StreamerChatOldMixin") || mixin.endsWith(".PlayerListNamesOldMixin"));
    }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }

    @Override public List<String> getMixins() { PluginGuard.wrap_all(); return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".WidenMixin")) Widen.apply(node);
        if (mixin.endsWith(".NewerUnfinalMixin")) Unfinal.apply(node);
    }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".WorldThreadHooksMixin")) TickHooks.apply(node);
    }
}
