package com.astra;

import com.google.common.collect.Ordering;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/** Status Effect Bars: a thin bar under each effect icon at the top right shows how much time is left. */
public final class EffectBars {
   private static final Map<Holder<MobEffect>, Integer> LONGEST = new HashMap<>();

   private EffectBars() {
   }

   /** How full the bar is (0..1), or -1 for effects without an end. */
   public static float fill(MobEffectInstance e) {
      if (e.isInfiniteDuration()) {
         return -1.0F;
      }

      int now = e.getDuration();
      Integer max = LONGEST.get(e.getEffect());
      if (max == null || now > max) {
         LONGEST.put(e.getEffect(), now);
         max = now;
      }

      return max <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, now / (float)max));
   }

   /** Drawn right after the game's effect icons, with the same layout. */
   public static void render(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.effectBars || mc.player == null || mc.screen != null && mc.screen.showsActiveEffects()) {
         return;
      }

      var active = mc.player.getActiveEffects();
      LONGEST.keySet().removeIf(h -> !mc.player.hasEffect(h));
      if (active.isEmpty()) {
         return;
      }

      int good = 0;
      int bad = 0;
      for (MobEffectInstance e : Ordering.natural().reverse().sortedCopy(active)) {
         if (!e.showIcon()) {
            continue;
         }

         int x = ctx.guiWidth();
         int y = mc.isDemo() ? 16 : 1;
         if (e.getEffect().value().isBeneficial()) {
            x -= 25 * ++good;
         } else {
            x -= 25 * ++bad;
            y += 26;
         }

         float f = fill(e);
         if (f < 0.0F) {
            continue;
         }

         int colour = Effects.effectBarsEffectColour ? 0xFF000000 | e.getEffect().value().getColor() : 0xFF000000 | MenuTheme.accent() & 0xFFFFFF;
         if (f < 0.2F && e.getDuration() < 200 && (System.currentTimeMillis() / 250L) % 2L == 0L) {
            colour = 0xFFFF5555;
         }

         ctx.fill(x + 3, y + 20, x + 21, y + 22, 0xA0000000);
         ctx.fill(x + 3, y + 20, x + 3 + Math.max(1, Math.round(18 * f)), y + 22, colour);
      }
   }
}
