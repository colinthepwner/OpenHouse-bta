package openhouse.mod.cmds;

import net.minecraft.core.net.command.CommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Sovryn {
	private Sovryn() {}

	public static final Logger LOG = LoggerFactory.getLogger("openhouse cmds");

	public static boolean standalone() {
		try { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sovryncmds"); }
		catch (Throwable t) { return false; }
	}

	static boolean done;
	public static void register() {
		if (done || standalone()) return;
		done = true;
		CommandManager.registerCommand(new Cmds());
		CommandManager.registerCommand(new QolCmds());
		CommandManager.registerCommand(new FunCmds());
		CommandManager.registerCommand(new PowerCmds());
	}
}
