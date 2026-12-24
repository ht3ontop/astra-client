// Mouse Tweaks by Ivan Molodetskikh (YaLTeR), BSD-3-Clause (resources/licenses/mouse-tweaks-BSD-3-Clause.txt).
package com.astra.mousetweaks.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put this on your GuiScreen to disable the wheel tweak.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface MouseTweaksDisableWheelTweak {
}
