package openhouse.gate;

import net.fabricmc.api.ClientModInitializer;

public final class GateClient implements ClientModInitializer {
    @Override public void onInitializeClient() { Gate.client_started = true; ((ClientModInitializer) Gate.make("openhouse.mod.OpenHouseMod")).onInitializeClient(); }
}
