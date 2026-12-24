// Mouse Tweaks by Ivan Molodetskikh (YaLTeR), BSD-3-Clause (resources/licenses/mouse-tweaks-BSD-3-Clause.txt).
package com.astra.mousetweaks;

public enum ScrollHandling {
    SIMPLE(0), EVENT_BASED(1);

    private final int id;

    ScrollHandling(int id) {
        this.id = id;
    }

    public int getValue() {
        return id;
    }

    public static ScrollHandling fromId(int id) {
        if (id == EVENT_BASED.id) {
            return EVENT_BASED;
        } else {
            return SIMPLE;
        }
    }
}