// Mouse Tweaks by Ivan Molodetskikh (YaLTeR), BSD-3-Clause (resources/licenses/mouse-tweaks-BSD-3-Clause.txt).
package com.astra.mousetweaks;

public class Logger {

    public static void Log(String text) {
        com.astra.AstraClient.LOGGER.info("[Mouse Tweaks] {}", text);
    }

    public static void DebugLog(String text) {
        if (Config.debug)
            com.astra.AstraClient.LOGGER.info("[Mouse Tweaks] {}", text);
    }

}
