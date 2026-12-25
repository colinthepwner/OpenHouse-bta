package openhouse.mod.mesh;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class MeshPlugin implements IMixinConfigPlugin {
    boolean go;
    public static final Set<String> done = ConcurrentHashMap.newKeySet();

    public static final Set<String> TARGETS = Set.of(
            "net.minecraft.client.render.block.model.BlockModelAxisAligned", "net.minecraft.client.render.block.model.BlockModelCrossedSquares",
            "net.minecraft.client.render.block.model.BlockModelCrossedSquaresRotatable", "net.minecraft.client.render.block.model.BlockModelDoor",
            "net.minecraft.client.render.block.model.BlockModelFence", "net.minecraft.client.render.block.model.BlockModelFenceGate",
            "net.minecraft.client.render.block.model.BlockModelFenceThin", "net.minecraft.client.render.block.model.BlockModelFire",
            "net.minecraft.client.render.block.model.BlockModelFluid", "net.minecraft.client.render.block.model.BlockModelFullyRotatable",
            "net.minecraft.client.render.block.model.BlockModelGlass", "net.minecraft.client.render.block.model.BlockModelLeaves",
            "net.minecraft.client.render.block.model.BlockModelRail", "net.minecraft.client.render.block.model.BlockModelStairs",
            "net.minecraft.client.render.block.model.BlockModelStandard", "net.minecraft.client.render.block.model.BlockModelTrapDoor",
            "net.minecraft.client.render.block.model.BlockModelVeryRotatable", "net.minecraft.client.render.block.model.BlockModelWireRedstone",
            "net.minecraft.client.render.block.model.generic.BlockModelGenericPlanksPainted", "net.minecraft.client.render.block.model.generic.BlockModelGenericPortal",
            "org.useless.dragonfly.models.block.mojang.StaticBlockModelMojang", "net.minecraft.client.render.block.model.RenderBlocks");
    public static int rewrites;

    @Override public void onLoad(String pkg) {
        boolean eight;
        try { eight = openhouse.gate.Gate.copy().isEmpty(); } catch (Throwable t) { eight = false; }
        go = openhouse.gate.Speed.on("threadmesh") && eight;
    }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return go && !openhouse.gate.Gate.off() && !openhouse.gate.Mixins.in_way(target, mixin); }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".MeshWatchMixin")) { watch(target, node); return; }
        if (!mixin.endsWith(".MeshRewriteMixin")) return;
        rewrite(node);
        done.add(target);
    }

    public static final java.util.Map<String, String> watched = new ConcurrentHashMap<>();

    static final java.util.Map<String, Set<String>> HOT = java.util.Map.of(
            "net.minecraft.core.block.Blocks", Set.of("getBlock", "hasTag"),
            "net.minecraft.core.block.Block", Set.of("getAmbientOcclusionStrength", "getAttachedSide", "getBounds", "getBoundsFromState", "getLightIndex",
                    "getLogic", "getMaterial", "hasLogicClass", "hasTag", "id", "isEmittingDirectSignal", "isEmittingSignal", "isSignalSource", "solid",
                    "isSolidRender", "renderAsNormalBlockOnCondition", "getIsLitInteriorSurface", "getKey", "isEntityTile", "getBrightness"),
            "net.minecraft.core.block.BlockLogic", Set.of("getAmbientOcclusionStrength", "getAttachedSide", "getBounds", "getBoundsFromState", "getLightIndex",
                    "getMaterial", "isEmittingDirectSignal", "isEmittingSignal", "isSignalSource", "isSolidRender", "renderAsNormalBlockOnCondition",
                    "getBrightness", "isLitInteriorSurface"),
            "net.minecraft.client.render.block.model.BlockModelDispatcher", Set.of("getInstance", "getDispatch", "getDefault"),
            "net.minecraft.client.render.block.color.BlockColorDispatcher", Set.of("getInstance", "getDispatch", "getDefault"),

            "net.minecraft.client.render.terrain.ChunkRendererMultiDraw", Set.of("rebuild", "renderBlock"));

    static final java.util.Map<String, Set<String>> COLD = java.util.Map.of(
            "net.minecraft.core.world.chunk.ChunkSection", Set.of("getBiome", "setBiome", "setSectionBiome", "makeBiomeIndex"));
    static final String MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";
    static boolean hot(String cls, String method) {
        if (method.equals("<init>") || method.equals("<clinit>")) return false;
        Set<String> c = COLD.get(cls);
        if (c != null && c.contains(method)) return false;
        Set<String> h = HOT.get(cls);
        return h == null || h.contains(method);
    }
    static void watch(String target, ClassNode n) {
        Set<String> own = new java.util.HashSet<>(), foreign = new java.util.HashSet<>(), stood = new java.util.HashSet<>();
        try (java.io.InputStream in = MeshPlugin.class.getClassLoader().getResourceAsStream(n.name + ".class")) {
            if (in == null) { watched.put(target, "no class file"); return; }
            new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
                @Override public org.objectweb.asm.MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) { own.add(name + desc); return null; }
            }, org.objectweb.asm.ClassReader.SKIP_CODE);
        } catch (Throwable t) { watched.put(target, String.valueOf(t)); return; }
        for (MethodNode m : n.methods) {
            if (m.visibleAnnotations == null) continue;
            for (org.objectweb.asm.tree.AnnotationNode a : m.visibleAnnotations) {
                if (!a.desc.equals(MERGED) || a.values == null) continue;
                String mix = null;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if ("mixin".equals(a.values.get(i))) mix = String.valueOf(a.values.get(i + 1));
                if (mix != null && mix.startsWith("openhouse.")) continue;
                String k = m.name + m.desc;
                if (own.contains(k) && hot(target, m.name)) { watched.put(target, "overwrite " + m.name + " (" + mix + ")"); return; }
                foreign.add(k);
                if (mix != null && openhouse.gate.Clash.stood_in(mix, m.name)) stood.add(k);
            }
        }
        for (MethodNode m : n.methods) {

            if (!hot(target, m.name) || foreign.contains(m.name + m.desc) || !own.contains(m.name + m.desc)) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext())
                if (in instanceof MethodInsnNode mi && mi.owner.equals(n.name) && foreign.contains(mi.name + mi.desc) && !(m.name.equals("rebuild") && stood.contains(mi.name + mi.desc))) {
                    watched.put(target, "hook in " + m.name + " -> " + mi.name);
                    return;
                }
        }
        watched.put(target, "");
    }

    static final String TL = "openhouse/mod/mesh/MeshTL", BC = "net/minecraft/client/render/block/color/BlockColor";
    static final String RB = "Lnet/minecraft/client/render/block/model/RenderBlocks;", LC = "Lnet/minecraft/client/render/LightingCache;", TP = "Lnet/minecraft/core/world/pos/TilePos;";
    static void rewrite(ClassNode n) {
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof FieldInsnNode f && in.getOpcode() == Opcodes.GETSTATIC) {
                    String to = null, d = null;
                    if (f.name.equals("renderBlocks") && f.desc.equals(RB)) { to = "rb"; d = RB; }
                    else if (f.name.equals("LIGHTING_CACHE") && f.desc.equals(LC) && f.owner.equals("org/useless/dragonfly/models/block/mojang/StaticBlockModelMojang")) { to = "lc"; d = LC; }
                    else if (f.name.equals("queryPos") && f.desc.equals(TP) && f.owner.startsWith("net/minecraft/client/render/block/model/generic/BlockModelGenericPortal$")) { to = "portal"; d = TP; }
                    if (to != null) {
                        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, TL, to, "(" + d + ")" + d, false);
                        m.instructions.insert(in, call);
                        in = call;
                        rewrites++;
                    }
                } else if (in instanceof MethodInsnNode mi && in.getOpcode() == Opcodes.INVOKESTATIC) {
                    if (mi.owner.equals("net/minecraft/core/util/phys/Vec3") && mi.name.equals("getTempVec3") && mi.desc.equals("(DDD)Lnet/minecraft/core/util/phys/Vec3;")) {
                        mi.owner = TL; mi.name = "vec3"; rewrites++;
                    } else if (mi.owner.equals("net/minecraft/client/render/texture/stitcher/TextureRegistry") && mi.name.equals("getTexture") && mi.desc.equals("(Ljava/lang/String;)Lnet/minecraft/client/render/texture/stitcher/IconCoordinate;")) {
                        mi.owner = TL; mi.name = "tex"; rewrites++;
                    }
                } else if (in instanceof MethodInsnNode mi && in.getOpcode() == Opcodes.INVOKEVIRTUAL && mi.owner.equals(BC)) {

                    if (mi.name.equals("getWorldColor") && mi.desc.equals("(Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;I)I")) {
                        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, TL, "color", "(L" + BC + ";Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;I)I", false);
                        m.instructions.set(in, call); in = call; rewrites++;
                    } else if (mi.name.equals("getFallbackColor") && mi.desc.equals("(II)I")) {
                        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, TL, "fallback", "(L" + BC + ";II)I", false);
                        m.instructions.set(in, call); in = call; rewrites++;
                    }
                }
            }
        }
    }
}
