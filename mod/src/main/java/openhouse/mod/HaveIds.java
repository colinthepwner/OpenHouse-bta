package openhouse.mod;

import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketCustomPayload;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

public final class HaveIds {
    private HaveIds() { }

    public static final String CHANNEL = "OH|have";
    private static PacketHandlerClient sent_to;
    private static long at;
    private static int tries;

    public static void frame(PacketHandlerClient l) {
        if (l == null || !OpenHouseMod.connectingToRoom()) { sent_to = null; tries = 0; return; }
        long now = System.currentTimeMillis();

        if (l == sent_to && (tries >= 2 || now - at < 3000)) return;
        if (l != sent_to) tries = 0;
        sent_to = l; at = now; tries++;
        try { l.addToSendQueue(new PacketCustomPayload(CHANNEL, ids())); } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't tell the room our ids: {}", t.toString()); }
    }

    static Object[] blocks() {
        for (String c : new String[] { "net.minecraft.core.block.Blocks", "net.minecraft.core.block.Block" }) {
            try {
                Object v = Class.forName(c).getField("blocksList").get(null);
                if (v instanceof Object[]) return (Object[]) v;
            } catch (Throwable ignored) { }
        }
        return new Object[0];
    }

    static String key(Object o) {
        for (String m : new String[] { "oh_key", "namespaceId" }) {
            try { Object v = o.getClass().getMethod(m).invoke(o); if (v != null) return v.toString(); } catch (Throwable ignored) { }
        }
        try { Object v = o.getClass().getField("namespaceID").get(o); if (v != null) return v.toString(); } catch (Throwable ignored) { }
        return "";
    }

    static byte[] ids() throws java.io.IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(b);

        OpenHouseMod.layer_install();
        java.util.List<Integer> l = new java.util.ArrayList<>();
        java.util.List<String> k = new java.util.ArrayList<>();

        Object[] bl = blocks();
        for (int i = 1; i < bl.length; i++) if (bl[i] != null) { l.add(i); k.add(key(bl[i])); }
        net.minecraft.core.item.Item[] it = net.minecraft.core.item.Item.itemsList;
        for (int i = 16384; i < it.length; i++) if (it[i] != null) { l.add(i); k.add(key(it[i])); }
        o.writeInt(l.size());
        for (int i : l) o.writeShort(i);

        ByteArrayOutputStream kb = new ByteArrayOutputStream();
        try (DataOutputStream z = new DataOutputStream(new java.util.zip.GZIPOutputStream(kb))) { for (String s : k) z.writeUTF(s.length() > 200 ? "" : s); }
        if (b.size() + kb.size() + 4 < 32000) { o.writeInt(kb.size()); kb.writeTo(o); } else o.writeInt(0);

        ByteArrayOutputStream eb = new ByteArrayOutputStream();
        try (DataOutputStream z = new DataOutputStream(new java.util.zip.GZIPOutputStream(eb))) {
            java.util.List<String> e = ents();
            z.writeInt(e.size());
            for (String s : e) z.writeUTF(s);
        }
        if (b.size() + eb.size() + 4 < 32000) { o.writeInt(eb.size()); eb.writeTo(o); }
        return b.toByteArray();
    }

    static java.util.List<String> ents() {
        java.util.List<String> l = new java.util.ArrayList<>();
        try {
            Object m = Class.forName("net.minecraft.core.entity.EntityDispatcher").getField("idToClassMap").get(null);
            if (m instanceof java.util.Map) for (Object k : ((java.util.Map<?, ?>) m).keySet()) if (k != null && k.toString().length() <= 200) l.add(k.toString());
        } catch (Throwable ignored) { }
        if (!l.isEmpty() && l.get(0).indexOf(':') >= 0) return l;

        l.clear();
        try {
            Class<?> d = Class.forName("net.minecraft.core.entity.EntityDispatcher");
            java.util.Map<?, ?> keys = (java.util.Map<?, ?>) d.getField("classToKeyMap").get(null);
            java.lang.reflect.Field f = d.getDeclaredField("classToIdMap");
            f.setAccessible(true);
            java.util.Map<?, ?> nums = (java.util.Map<?, ?>) f.get(null);
            for (java.util.Map.Entry<?, ?> e : keys.entrySet()) {
                String k = String.valueOf(e.getValue());
                Object n = nums.get(e.getKey());
                if (k.indexOf(':') > 0 && n != null && k.length() <= 200 && drawable(e.getKey())) l.add(k + "\t" + n);
            }
        } catch (Throwable ignored) { }
        return l;
    }

    static boolean drawable(Object cls) {
        try {
            Object d = Class.forName("net.minecraft.client.render.EntityRenderDispatcher").getField("instance").get(null);
            if (d == null) return true;
            Object r = null;
            for (java.lang.reflect.Method m : d.getClass().getMethods()) if (m.getName().equals("getRenderer") && m.getParameterTypes()[0] == Class.class) { r = m.invoke(d, cls); break; }
            if (r == null) return false;

            for (Class<?> c = r.getClass(); c != null; c = c.getSuperclass())
                for (java.lang.reflect.Method m : c.getDeclaredMethods()) if (m.getName().equals("getAndSetupModelForLayer")) return true;
            for (Class<?> c = r.getClass(); c != null; c = c.getSuperclass()) {
                try { java.lang.reflect.Field f = c.getDeclaredField("mainModel"); f.setAccessible(true); return f.get(r) != null; } catch (NoSuchFieldException ignored) { }
            }
            return true;
        } catch (Throwable t) { return true; }
    }
}
