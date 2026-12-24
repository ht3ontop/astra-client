package com.astra;

import com.astra.compat.Gui;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * Freelook: hold (or toggle) a key and the camera turns around you while your body and aim stay where
 * they are. From first person it switches to third person while active and back afterwards.
 * Only the view moves - your real rotation, movement and what you look at for the server are untouched.
 */
public final class Freelook {
   private static KeyMapping key;
   private static boolean active;
   private static boolean toggled;
   private static float yaw;
   private static float pitch;
   private static CameraType before;
   public static boolean forceForTest;

   private Freelook() {
   }

   public static void register() {
      key = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.freelook", GLFW.GLFW_KEY_LEFT_ALT));
   }

   public static KeyMapping key() {
      return key;
   }

   public static boolean active() {
      return active;
   }

   public static float yaw() {
      return yaw;
   }

   public static float pitch() {
      return pitch;
   }

   /** Every client tick: start or stop by the key. */
   public static void tick(Minecraft mc) {
      boolean want;
      if (!Effects.freelook || mc.player == null || key == null) {
         want = false;
         toggled = false;
         while (key != null && com.astra.KeyCombo.consumeClick(key)) {
         }
      } else if (Effects.freelookToggle) {
         while (com.astra.KeyCombo.consumeClick(key)) {
            toggled = !toggled;
         }

         want = toggled;
      } else {
         while (com.astra.KeyCombo.consumeClick(key)) {
         }

         want = key.isDown();
      }

      want |= forceForTest && mc.player != null;
      if (want && !active) {
         yaw = mc.player.getYRot();
         pitch = mc.player.getXRot();
         before = mc.options.getCameraType();
         if (before.isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         active = true;
      } else if (!want && active) {
         active = false;
         if (before != null && before.isFirstPerson() && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(before);
         }

         before = null;
      }
   }

   /** The mouse moved: turn only the free camera. True = the player itself must not turn. */
   public static boolean turn(double dx, double dy) {
      if (!active) {
         return false;
      }

      yaw += (float)dx * 0.15F;
      pitch = Mth.clamp(pitch + (float)dy * 0.15F, -90.0F, 90.0F);
      return true;
   }
}
