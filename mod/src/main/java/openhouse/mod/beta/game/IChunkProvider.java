package openhouse.mod.beta.game;

import openhouse.mod.beta.SWorld;

public interface IChunkProvider {
    boolean chunkExists(int x, int z);
    Chunk provideChunk(int x, int z);
    Chunk prepareChunk(int x, int z);
    void populate(IChunkProvider p, int x, int z);
    boolean saveChunks(boolean all, IProgressUpdate u);
    boolean unload100OldestChunks();
    boolean canSave();
    String makeString();

    static IChunkProvider of(net.minecraft.core.world.World w) {
        net.minecraft.core.world.chunk.provider.ChunkProvider p = w.getChunkProvider();
        return new IChunkProvider() {
            @Override public boolean chunkExists(int x, int z) { return p.isChunkLoaded(x, z); }
            @Override public Chunk provideChunk(int x, int z) { SWorld.load(w, x << 4, z << 4); return Chunk.of(p.provideChunk(x, z)); }
            @Override public Chunk prepareChunk(int x, int z) { return Chunk.of(p.prepareChunk(x, z)); }

            @Override public void populate(IChunkProvider q, int x, int z) { }
            @Override public boolean saveChunks(boolean all, IProgressUpdate u) { return p.saveChunks(all, null); }
            @Override public boolean unload100OldestChunks() { return false; }
            @Override public boolean canSave() { return p.canSave(); }
            @Override public String makeString() { return p.getInfoString(); }
        };
    }
}
