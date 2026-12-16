package openhouse.mod.beta.game;

import java.util.logging.Logger;
import net.minecraft.core.entity.player.Player;

public class NetServerHandler extends NetHandler {
    public static Logger logger = Logger.getLogger("Minecraft");
    public Object netManager;
    public boolean connectionClosed = false;
    public Object mcServer;
    public Player playerEntity;

    public NetServerHandler(Player p, Object server) { playerEntity = p; mcServer = server; }
    @Override public boolean isServerHandler() { return true; }
    public void sendPacket(Packet p) { openhouse.mod.beta.server.MpServer.send(playerEntity, p); }
}
