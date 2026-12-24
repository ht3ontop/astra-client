package com.astra.shield;

import com.astra.Effects;
import com.astra.MiniMods;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Shield Status: shows a shield's state with colours (enabled, raising, blocking, disabled) and an optional
 * grayscale texture so the tints show their true colour.
 * <p>
 * Port of ShieldStatus by Walksy (MIT License, see licenses/shieldstatus-MIT.txt), without WalksyLib.
 * Active only while {@code Effects.shieldStatus} is on and the ShieldStatus mod itself is not installed.
 */
public final class ShieldStatus {
   public static final Identifier SHIELD_TEXTURE = Identifier.withDefaultNamespace("textures/entity/shield_base_nopattern.png");
   private static final int WHITE = 0xFFFFFFFF;
   private static Player focusedPlayer;
   private static boolean loaded;

   private ShieldStatus() {
   }

   /** The module is on (and the original mod is not installed). */
   public static boolean active() {
      if (!loaded) {
         loaded = true;
         ShieldStatusSettings.load();
      }
      return Effects.shieldStatus && !MiniMods.installed("shieldstatus");
   }

   public static void setCurrentFocusedPlayer(Player player) {
      focusedPlayer = player;
   }

   public static Player getFocusedPlayer() {
      return focusedPlayer;
   }

   /** First person, GUI and anything without a known holder use your own shield state. */
   public static void checkDisplayContext(ItemDisplayContext context) {
      if (context.firstPerson() || context == ItemDisplayContext.GUI || focusedPlayer == null) {
         focusedPlayer = Minecraft.getInstance().player;
      }
   }

   private static boolean shows(Player player) {
      boolean self = player == Minecraft.getInstance().player;
      return switch (ShieldStatusSettings.shownPlayers) {
         case ALL -> true;
         case SELF_ONLY -> self;
         case OTHER_PLAYERS_ONLY -> !self;
      };
   }

   /** The tint (ARGB) for this player's shield. */
   public static int getColor(Player player) {
      if (player == null || !shows(player)) {
         return WHITE;
      }
      boolean cd = ShieldTracker.isCoolingDown(player);
      boolean active = ShieldTracker.isUsingShield(player, true);
      boolean rising = ShieldTracker.isHoldingUsableShield(player) && player.isUsingItem() && !active && !cd;
      if (rising && ShieldStatusSettings.customRisingShieldColor) {
         return ShieldStatusSettings.risingColor;
      }
      if (active && ShieldStatusSettings.customUsingShieldColor) {
         return ShieldStatusSettings.usingColor;
      }
      int enabled = ShieldStatusSettings.customEnabledShieldColor ? ShieldStatusSettings.enabledColor : WHITE;
      int disabled = ShieldStatusSettings.customDisabledShieldColor ? ShieldStatusSettings.disabledColor : WHITE;
      if (!ShieldStatusSettings.colorInterpolation) {
         return cd ? disabled : enabled;
      }
      return lerp(enabled, disabled, cd ? ShieldTracker.getCooldownProgress(player) : 0.0F);
   }

   /** The colour with the "Transparency" setting applied to its alpha. */
   public static int seeThrough(int argb) {
      int t = ShieldStatusSettings.transparency;
      if (t <= 0) {
         return argb;
      }

      int a = Math.round((argb >>> 24) * (100 - t) / 100.0F);
      return a << 24 | argb & 0xFFFFFF;
   }

   /** Per-channel ARGB blend: t = 0 gives {@code from}, t = 1 gives {@code to}. */
   public static int lerp(int from, int to, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int out = 0;
      for (int shift = 0; shift <= 24; shift += 8) {
         int a = from >>> shift & 0xFF;
         int b = to >>> shift & 0xFF;
         out |= Math.round(a + (b - a) * t) << shift;
      }
      return out;
   }

   /** The shield sheet to draw with: grayscale when that setting is on. */
   public static Identifier shieldSheet() {
      return ShieldStatusSettings.grayscaleTexture ? GrayscaleTextureCache.get(SHIELD_TEXTURE) : SHIELD_TEXTURE;
   }
}
