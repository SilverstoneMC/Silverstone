package net.silverstonemc.silverstoneglobal.utils;

import net.silverstonemc.silverstoneglobal.SilverstoneGlobal;

import org.bukkit.generator.WorldInfo;

public class ChunkyUtil {
    public static boolean isRunning() {
        if (SilverstoneGlobal.getInstance().getChunky() == null) return false;

        for (String world : SilverstoneGlobal.getInstance().getServer().getWorlds().stream()
            .map(WorldInfo::getName).toList())
            if (SilverstoneGlobal.getInstance().getChunky().isRunning(world)) return true;

        return false;
    }
}
