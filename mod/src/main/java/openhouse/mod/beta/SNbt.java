package openhouse.mod.beta;

import com.mojang.nbt.tags.*;

import java.io.DataInput;
import java.io.DataOutput;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class SNbt {
    private SNbt() { }

    public static byte getType(Tag<?> t) { return t.getId(); }
    public static String getKey(Tag<?> t) { String n = t.getTagName(); return n == null ? "" : n; }
    public static Tag<?> setKey(Tag<?> t, String k) { t.setName(k); return t; }
    public static String get_key(Tag<?> t) { return getKey(t); }
    public static void set_key(Tag<?> t, String k) { t.setName(k); }
    public static Tag<?> readTag(DataInput in) throws java.io.IOException { return Tag.readNamedTag(in); }
    public static void writeTag(Tag<?> t, DataOutput out) throws java.io.IOException { Tag.writeNamedTag(t, out); }
    public static Tag<?> createTagOfType(byte id) {
        switch (id) {
            case 0: return new EndTag();
            case 1: return new ByteTag();
            case 2: return new ShortTag();
            case 3: return new IntTag();
            case 4: return new LongTag();
            case 5: return new FloatTag();
            case 6: return new DoubleTag();
            case 7: return new ByteArrayTag();
            case 8: return new StringTag();
            case 9: return new ListTag();
            case 10: return new CompoundTag();
            default: return null;
        }
    }
    public static String getTagName(byte id) {
        switch (id) {
            case 0: return "TAG_End"; case 1: return "TAG_Byte"; case 2: return "TAG_Short"; case 3: return "TAG_Int";
            case 4: return "TAG_Long"; case 5: return "TAG_Float"; case 6: return "TAG_Double"; case 7: return "TAG_Byte_Array";
            case 8: return "TAG_String"; case 9: return "TAG_List"; case 10: return "TAG_Compound"; default: return "UNKNOWN";
        }
    }

    static Method rd, wr;
    public static void writeTagContents(Tag<?> t, DataOutput out) {
        try { if (wr == null) { wr = Tag.class.getDeclaredMethod("write", DataOutput.class); wr.setAccessible(true); } wr.invoke(t, out); } catch (Throwable e) { Beta.gap("NBT write: " + e); }
    }
    public static void readTagContents(Tag<?> t, DataInput in) {
        try { if (rd == null) { rd = Tag.class.getDeclaredMethod("read", DataInput.class); rd.setAccessible(true); } rd.invoke(t, in); } catch (Throwable e) { Beta.gap("NBT read: " + e); }
    }

    public static CompoundTag make() { return new CompoundTag(); }
    public static Map<String, Tag<?>> get_tagMap(CompoundTag t) { return t.getValue(); }
    public static Collection<Tag<?>> method_1024(CompoundTag t) { return t.getValues(); }
    public static void setTag(CompoundTag t, String k, Tag<?> v) { if (v != null) t.put(k, v); }
    public static void setByte(CompoundTag t, String k, byte v) { t.putByte(k, v); }
    public static void setShort(CompoundTag t, String k, short v) { t.putShort(k, v); }
    public static void setInteger(CompoundTag t, String k, int v) { t.putInt(k, v); }
    public static void setLong(CompoundTag t, String k, long v) { t.putLong(k, v); }
    public static void setFloat(CompoundTag t, String k, float v) { t.putFloat(k, v); }
    public static void setDouble(CompoundTag t, String k, double v) { t.putDouble(k, v); }
    public static void setString(CompoundTag t, String k, String v) { t.putString(k, v == null ? "" : v); }
    public static void setByteArray(CompoundTag t, String k, byte[] v) { t.putByteArray(k, v == null ? new byte[0] : v); }
    public static void setCompoundTag(CompoundTag t, String k, CompoundTag v) { if (v != null) t.putCompound(k, v); }
    public static void setBoolean(CompoundTag t, String k, boolean v) { t.putBoolean(k, v); }
    public static CompoundTag copy(CompoundTag t) { return t.clone(); }
    public static boolean hasKey(CompoundTag t, String k) { return t.containsKey(k); }

    static Tag<?> tag(CompoundTag t, String k) { return t.getTag(k); }
    static Number num(CompoundTag t, String k) { Tag<?> g = tag(t, k); Object v = g == null ? null : g.getValue(); return v instanceof Number ? (Number) v : null; }
    public static byte getByte(CompoundTag t, String k) { Tag<?> g = tag(t, k); if (g != null && g.getValue() instanceof Boolean) return (byte) ((Boolean) g.getValue() ? 1 : 0); Number n = num(t, k); return n == null ? 0 : n.byteValue(); }
    public static short getShort(CompoundTag t, String k) { Number n = num(t, k); return n == null ? 0 : n.shortValue(); }
    public static int getInteger(CompoundTag t, String k) { Number n = num(t, k); return n == null ? 0 : n.intValue(); }
    public static long getLong(CompoundTag t, String k) { Number n = num(t, k); return n == null ? 0 : n.longValue(); }
    public static float getFloat(CompoundTag t, String k) { Number n = num(t, k); return n == null ? 0 : n.floatValue(); }
    public static double getDouble(CompoundTag t, String k) { Number n = num(t, k); return n == null ? 0 : n.doubleValue(); }
    public static String getString(CompoundTag t, String k) { Tag<?> g = tag(t, k); return g != null && g.getValue() instanceof String ? (String) g.getValue() : ""; }
    public static byte[] getByteArray(CompoundTag t, String k) { Tag<?> g = tag(t, k); return g != null && g.getValue() instanceof byte[] ? (byte[]) g.getValue() : new byte[0]; }
    public static CompoundTag getCompoundTag(CompoundTag t, String k) { Tag<?> g = tag(t, k); return g instanceof CompoundTag ? (CompoundTag) g : new CompoundTag(); }
    public static ListTag getTagList(CompoundTag t, String k) { Tag<?> g = tag(t, k); return g instanceof ListTag ? (ListTag) g : new ListTag(); }
    public static boolean getBoolean(CompoundTag t, String k) { return getByte(t, k) != 0; }

    public static final class List_ {
        private List_() { }
        public static ListTag make() { return new ListTag(); }
        public static void setTag(ListTag t, Tag<?> v) { if (v != null) t.addTag(v); }
        public static Tag<?> tagAt(ListTag t, int i) { return t.tagAt(i); }
        public static int tagCount(ListTag t) { return t.tagCount(); }
        public static List<Tag<?>> get_tagList(ListTag t) { return t.getValue(); }
        public static byte get_tagType(ListTag t) { return t.tagCount() > 0 ? t.tagAt(0).getId() : 1; }
    }
    public static final class Byte_ {
        private Byte_() { }
        public static ByteTag make() { return new ByteTag(); }
        public static ByteTag make(byte v) { return new ByteTag(v); }
        public static byte get_byteValue(ByteTag t) { Object v = t.getValue(); return v instanceof Number ? ((Number) v).byteValue() : v instanceof Boolean ? (byte) ((Boolean) v ? 1 : 0) : 0; }
        public static void set_byteValue(ByteTag t, byte v) { t.setValue(v); }
    }
    public static final class Short_ {
        private Short_() { }
        public static ShortTag make() { return new ShortTag(); }
        public static ShortTag make(short v) { return new ShortTag(v); }
        public static short get_shortValue(ShortTag t) { return t.getValue() == null ? 0 : t.getValue(); }
        public static void set_shortValue(ShortTag t, short v) { t.setValue(v); }
    }
    public static final class Int_ {
        private Int_() { }
        public static IntTag make() { return new IntTag(); }
        public static IntTag make(int v) { return new IntTag(v); }
        public static int get_intValue(IntTag t) { return t.getValue() == null ? 0 : t.getValue(); }
        public static void set_intValue(IntTag t, int v) { t.setValue(v); }
    }
    public static final class Long_ {
        private Long_() { }
        public static LongTag make() { return new LongTag(); }
        public static LongTag make(long v) { return new LongTag(v); }
        public static long get_longValue(LongTag t) { return t.getValue() == null ? 0 : t.getValue(); }
        public static void set_longValue(LongTag t, long v) { t.setValue(v); }
    }
    public static final class Float_ {
        private Float_() { }
        public static FloatTag make() { return new FloatTag(); }
        public static FloatTag make(float v) { return new FloatTag(v); }
        public static float get_floatValue(FloatTag t) { return t.getValue() == null ? 0 : t.getValue(); }
        public static void set_floatValue(FloatTag t, float v) { t.setValue(v); }
    }
    public static final class Double_ {
        private Double_() { }
        public static DoubleTag make() { return new DoubleTag(); }
        public static DoubleTag make(double v) { return new DoubleTag(v); }
        public static double get_doubleValue(DoubleTag t) { return t.getValue() == null ? 0 : t.getValue(); }
        public static void set_doubleValue(DoubleTag t, double v) { t.setValue(v); }
    }
    public static final class String_ {
        private String_() { }
        public static StringTag make() { return new StringTag(); }
        public static StringTag make(String v) { return new StringTag(v == null ? "" : v); }
        public static String get_stringValue(StringTag t) { return t.getValue() == null ? "" : t.getValue(); }
        public static void set_stringValue(StringTag t, String v) { t.setValue(v == null ? "" : v); }
    }
    public static final class Bytes_ {
        private Bytes_() { }
        public static ByteArrayTag make() { return new ByteArrayTag(); }
        public static ByteArrayTag make(byte[] v) { return new ByteArrayTag(v == null ? new byte[0] : v); }
        public static byte[] get_byteArray(ByteArrayTag t) { return t.getValue() == null ? new byte[0] : t.getValue(); }
        public static void set_byteArray(ByteArrayTag t, byte[] v) { t.setValue(v); }
    }
    public static final class End_ {
        private End_() { }
        public static EndTag make() { return new EndTag(); }
    }
}
