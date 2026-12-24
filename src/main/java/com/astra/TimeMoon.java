package com.astra;

import com.astra.compat.Gui;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Time Changer extras: real time (the sky follows your clock), a running day at your own speed, keys to
 * wind the time forward and back, and your own moon phase (or the real one). Only what you see changes.
 */
public final class TimeMoon {
   public static final String[] MODES = {"Fixed", "Real time", "Running"};
   public static final String[] MOONS = {"Normal", "Real moon", "Full", "Waning gibbous", "Last quarter", "Waning crescent", "New", "Waxing crescent", "First quarter", "Waxing gibbous"};
   private static KeyMapping forward;
   private static KeyMapping back;
   private static double running = -1.0;
   private static long lastNanos;

   private TimeMoon() {
   }

   public static void register() {
      forward = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.time_forward", -1));
      back = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.time_back", -1));
   }

   public static KeyMapping forwardKey() {
      return forward;
   }

   public static KeyMapping backKey() {
      return back;
   }

   /** Every client tick: keys and the running clock. */
   public static void tick(Minecraft mc) {
      long now = System.nanoTime();
      double secs = lastNanos == 0L ? 0.0 : Math.min(0.5, (now - lastNanos) / 1.0E9);
      lastNanos = now;
      if (!Effects.timeChanger || mc.level == null) {
         running = -1.0;
         return;
      }

      int dir = (forward != null && forward.isDown() ? 1 : 0) - (back != null && back.isDown() ? 1 : 0);
      if (dir != 0 && Effects.timeMode != 1) {
         // one in-game day in about 12 seconds while held
         Effects.timeValue = Math.floorMod(Effects.timeValue + (int)Math.round(dir * 2000.0 * secs), 24000);
         running = Effects.timeValue;
      }

      if (Effects.timeMode == 2) {
         if (running < 0.0) {
            running = Effects.timeValue;
         }

         // speed 1 = like vanilla (20 ticks per second)
         running = (running + secs * 20.0 * Effects.timeSpeed / 10.0) % 24000.0;
      } else {
         running = -1.0;
      }
   }

   /** Ticks of the day to show (0..23999) while the time changer is on. */
   public static long dayTime() {
      return switch (Effects.timeMode) {
         case 1 -> {
            LocalDateTime t = LocalDateTime.now();
            double h = t.getHour() + t.getMinute() / 60.0 + t.getSecond() / 3600.0;
            yield (long)(((h - 6.0 + 24.0) % 24.0) * 1000.0);
         }
         case 2 -> running >= 0.0 ? (long)running : Effects.timeValue;
         default -> Effects.timeValue;
      };
   }

   /** Moon phase to show (0 = full .. 4 = new), or -1 = leave it. */
   public static int moon() {
      int m = Effects.moonPhase;
      if (m <= 0) {
         return -1;
      }

      if (m == 1) {
         // days since a known new moon (2000-01-06 18:14 UTC), 29.53 days per cycle; 0 = new
         double days = (LocalDateTime.now(ZoneOffset.UTC).toEpochSecond(ZoneOffset.UTC) - 947182440L) / 86400.0;
         double age = ((days % 29.530588) + 29.530588) % 29.530588 / 29.530588;
         return (4 + (int)Math.round(age * 8.0)) % 8;
      }

      return m - 2;
   }

   /** The client world's day time with the time changer applied (keeps the day count). */
   public static long apply(long vanilla) {
      return Math.floorDiv(vanilla, 24000L) * 24000L + dayTime();
   }
}
