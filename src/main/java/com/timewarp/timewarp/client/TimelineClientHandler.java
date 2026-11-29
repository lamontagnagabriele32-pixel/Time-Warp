package com.timewarp.timewarp.client;

import com.timewarp.timewarp.client.gui.TimeWarpTimelineGUI;
import com.timewarp.timewarp.network.TimelineDataPacket.SnapshotEntry;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public final class TimelineClientHandler {
    private TimelineClientHandler() {
    }

    public static void open(UUID playerId, List<SnapshotEntry> snapshots) {
        Minecraft.getInstance().setScreen(new TimeWarpTimelineGUI(playerId, snapshots));
    }
}
