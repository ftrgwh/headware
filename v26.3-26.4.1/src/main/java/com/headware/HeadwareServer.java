package com.headware;

import com.headware.network.HeadwareNetwork;
import net.fabricmc.api.ModInitializer;

public final class HeadwareServer implements ModInitializer {
    @Override
    public void onInitialize() {
        HeadwareNetwork.registerPayloads();
        HeadwareNetwork.registerServer();
    }
}
