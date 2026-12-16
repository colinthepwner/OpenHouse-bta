package openhouse.mod.beta.game;

public class Session {
    public static java.util.List<Block> registeredBlocksList = new java.util.ArrayList<>();
    public String username;
    public String sessionId;
    public String mpPassParameter;

    public Session(String name, String id) { username = name; sessionId = id; }
    public static Session of(net.minecraft.core.player.Session s) { return s == null ? null : new Session(s.username, s.sessionId); }
}
