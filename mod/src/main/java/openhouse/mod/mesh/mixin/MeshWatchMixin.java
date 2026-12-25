package openhouse.mod.mesh.mixin;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = {
        "net.minecraft.core.block.Blocks",
        "net.minecraft.core.block.Block",
        "net.minecraft.core.block.BlockLogic",
        "net.minecraft.core.world.chunk.ChunkCache",
        "net.minecraft.core.world.chunk.Chunk",
        "net.minecraft.core.world.chunk.ChunkSection",
        "net.minecraft.client.render.block.model.RenderBlocks",
        "net.minecraft.client.render.LightingCache",
        "net.minecraft.client.render.tessellator.TessellatorTerrainImpl",
        "net.minecraft.client.render.block.model.BlockModelDispatcher",
        "net.minecraft.client.render.block.color.BlockColorDispatcher",
        "net.minecraft.client.render.texture.stitcher.IconCoordinate",
        "net.minecraft.client.render.terrain.ChunkRendererMultiDraw",
        "net.minecraft.client.render.terrain.ChunkRenderer"
}, priority = Integer.MAX_VALUE, remap = false)
public abstract class MeshWatchMixin { }
