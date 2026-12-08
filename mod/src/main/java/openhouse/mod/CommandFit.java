package openhouse.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class CommandFit {
    private CommandFit() { }

    static final int MAX = 65535, ROOM = 64;

    public static int utf(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            n += c >= 1 && c <= 0x7f ? 1 : c <= 0x7ff ? 2 : 3;
        }
        return n;
    }

    public static String fit(String s) {
        if (s == null || s.length() * 3 <= MAX || utf(s) <= MAX) return s;
        try {
            JsonObject o = JsonParser.parseString(s).getAsJsonObject();

            JsonArray all = o.has("m") && o.get("m").isJsonArray() ? o.getAsJsonArray("m") : new JsonArray();
            o.add("m", new JsonArray());
            int left = MAX - ROOM - utf(o.toString());
            JsonArray keep = new JsonArray();
            for (JsonElement e : all) {
                int n = utf(e.toString()) + 1;
                if (n > left) break;
                left -= n;
                keep.add(e);
            }
            o.add("m", keep);
            String out = o.toString();
            if (utf(out) <= MAX) return out;
        } catch (RuntimeException e) {  }
        return "{\"e\":{\"a\":false,\"b\":0,\"c\":0,\"d\":\"\"},\"p\":0,\"k\":{\"l\":[]},\"m\":[],\"n\":[],\"o\":[]}";
    }
}
