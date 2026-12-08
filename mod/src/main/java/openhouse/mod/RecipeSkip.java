package openhouse.mod;

import java.util.Set;

public final class RecipeSkip {
    private RecipeSkip() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");
    private static final Set<String> TOLD = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void unreadable(com.google.gson.JsonElement json, Throwable e) {
        Throwable c = e;
        while (c.getCause() != null && c.getCause() != c) c = c.getCause();
        String why = String.valueOf(c.getMessage());
        if (why.length() > 160) why = why.substring(0, 160) + "..";
        String name = "?";
        try { if (json != null && json.isJsonObject() && json.getAsJsonObject().has("name")) name = json.getAsJsonObject().get("name").getAsString(); } catch (RuntimeException ignored) { }
        if (TOLD.size() < 200 && TOLD.add(why)) LOG.warn("left out a recipe this game can't read ({}): {}", name, why);
    }
}
