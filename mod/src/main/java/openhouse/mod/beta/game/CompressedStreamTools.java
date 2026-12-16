package openhouse.mod.beta.game;

import com.mojang.nbt.NbtIo;
import com.mojang.nbt.tags.CompoundTag;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class CompressedStreamTools {
    public CompressedStreamTools() { }

    public static CompoundTag method_338(InputStream in) throws IOException { return NbtIo.readCompressed(in); }
    public static void writeGzippedCompoundToOutputStream(CompoundTag t, OutputStream out) throws IOException { NbtIo.writeCompressed(t, out); }
    public static CompoundTag method_337(DataInput in) throws IOException { return NbtIo.read(in); }
    public static void method_335(CompoundTag t, DataOutput out) throws IOException { NbtIo.write(t, out); }
}
