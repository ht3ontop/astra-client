// Mouse Tweaks by Ivan Molodetskikh (YaLTeR), BSD-3-Clause (resources/licenses/mouse-tweaks-BSD-3-Clause.txt).
package com.astra.mousetweaks;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Astra's Mouse Tweaks module (what MouseTweaksFabric did): right-drag puts one item in every slot you
 * cross, left-drag picks up / shift-moves stacks, the scroll wheel moves items. Off while the real
 * Mouse Tweaks mod is installed (it would do everything twice).
 */
public final class MouseTweaks {
   private MouseTweaks() {
   }

   public static boolean modInstalled() {
      return FabricLoader.getInstance().isModLoaded("mousetweaks");
   }

   public static boolean on() {
      return com.astra.Effects.mouseTweaks && !modInstalled() && com.astra.Ranks.mouseTweaks();
   }

   public static void register() {
      if (modInstalled()) {
         return;
      }

      Main.initialize();
      ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
         ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
            MouseButton button = MouseButton.fromEventButton(click.button());
            return button == null || !on() || !Main.onMouseClicked(screen, click.x(), click.y(), button);
         });
         ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) -> {
            MouseButton button = MouseButton.fromEventButton(click.button());
            return button == null || !on() || !Main.onMouseDrag(screen, click.x(), click.y(), button);
         });
         ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
            MouseButton button = MouseButton.fromEventButton(click.button());
            return button == null || !on() || !Main.onMouseReleased(screen, click.x(), click.y(), button);
         });
         ScreenMouseEvents.afterMouseScroll(screen).register((s, x, y, horiz, vert, consumed) -> !consumed && on() && Main.onMouseScrolled(screen, x, y, vert));
      });
   }
}
