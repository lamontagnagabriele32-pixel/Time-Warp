package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.network.RallentamentoKeyPacket;

final class RecallAnimationHandler {
    private RecallAnimationHandler() {}

    static void requestRecall() {
        TimeWarp.NETWORK.sendToServer(new RallentamentoKeyPacket(PlayerAnimationSetup.available()));
    }
}
