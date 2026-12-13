package openhouse.mod.mesh.mixin;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = {
        "net.minecraft.client.render.block.model.BlockModelAxisAligned",
        "net.minecraft.client.render.block.model.BlockModelCrossedSquares",
        "net.minecraft.client.render.block.model.BlockModelCrossedSquaresRotatable",
        "net.minecraft.client.render.block.model.BlockModelDoor",
        "net.minecraft.client.render.block.model.BlockModelFence",
        "net.minecraft.client.render.block.model.BlockModelFenceGate",
        "net.minecraft.client.render.block.model.BlockModelFenceThin",
        "net.minecraft.client.render.block.model.BlockModelFire",
        "net.minecraft.client.render.block.model.BlockModelFluid",
        "net.minecraft.client.render.block.model.BlockModelFullyRotatable",
        "net.minecraft.client.render.block.model.BlockModelGlass",
        "net.minecraft.client.render.block.model.BlockModelLeaves",
        "net.minecraft.client.render.block.model.BlockModelRail",
        "net.minecraft.client.render.block.model.BlockModelStairs",
        "net.minecraft.client.render.block.model.BlockModelStandard",
        "net.minecraft.client.render.block.model.BlockModelTrapDoor",
        "net.minecraft.client.render.block.model.BlockModelVeryRotatable",
        "net.minecraft.client.render.block.model.BlockModelWireRedstone",
        "net.minecraft.client.render.block.model.generic.BlockModelGenericPlanksPainted",
        "net.minecraft.client.render.block.model.generic.BlockModelGenericPortal",
        "org.useless.dragonfly.models.block.mojang.StaticBlockModelMojang",
        "net.minecraft.client.render.block.model.RenderBlocks"
}, remap = false)
public abstract class MeshRewriteMixin { }
