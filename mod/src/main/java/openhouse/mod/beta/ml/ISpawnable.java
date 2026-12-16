package openhouse.mod.beta.ml;

public interface ISpawnable {
    default void spawn(Packet230ModLoader p) { }
    default Packet230ModLoader getSpawnPacket() { return null; }
}
