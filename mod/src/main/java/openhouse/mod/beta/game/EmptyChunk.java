package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EmptyChunk extends Chunk {
    public EmptyChunk(World w, byte[] blocks, int x, int z) { super(new net.minecraft.core.world.chunk.EmptyChunk(w, x, z)); }
    EmptyChunk(net.minecraft.core.world.chunk.Chunk c) { super(c); }
}
