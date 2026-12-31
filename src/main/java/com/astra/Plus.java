package com.astra;

import java.util.EnumSet;
import net.fabricmc.loader.api.FabricLoader;
import java.util.Set;

/**
 * Astra+ decides what you may use. Without it every module is open (since 2.1.8), plus the crosshair and your
 * account pages. Every style on the Looks page is free for everyone too; cosmetics, the theme and emotes ask for Astra+.
 * The admin panel can still give a module another rank (then that rank counts instead).
 */
public final class Plus {
   public static final String DISCORD = "discord.gg/ym5z3EzS3u";
   public static final String PITCH = "Get Astra+ on our Discord: " + DISCORD;

   /** Open for everyone. */
   private static final Set<Group> FREE = EnumSet.of(
      Group.CROSSHAIR,
      Group.MOD_PERF_BOOST, Group.MOD_PERF_VIDEO, Group.MOD_PERF_DETAILS, Group.MOD_PERF_FPS, Group.MOD_PERF_PARTICLES,
      Group.MOD_PERF_BLOCK_ENTITIES, Group.MOD_PERF_TAGS, Group.MOD_PERF_FAR_PARTICLES, Group.MOD_PERF_SPIKES, Group.MOD_PERF_MEMORY,
      Group.MOD_FPS_SETTINGS, Group.MOD_BAD_OPT,
      Group.MOD_ZOOM, Group.MOD_FULLBRIGHT, Group.MOD_KEYSTROKES, Group.MOD_CPS_COUNTER, Group.MOD_PING, Group.MOD_SPRINT,
      // your own account and the Astra+ page itself
      Group.VIP, Group.ACCOUNT, Group.FRIENDS, Group.GROUPS, Group.CONFIGS, Group.SOUNDS, Group.DEBUG,
      // add-on pages decide themselves who may use them
      Group.ADDON,
      Group.MOD_INVSEE_SUMMARY,
      // normal tools that live outside the module list
      Group.EFFECTS_HITBOXES, Group.HITBOX_ENTITIES, Group.SPOTIFY, Group.CLIENT_KITS, Group.FIGHT_PRESETS, Group.CREATOR_CODE,
      // Looks: every style is free for everyone (also your own packs)
      Group.MY_PACKS, Group.STYLE_COMBOS, Group.CUSTOM_LOOK, Group.PACK_SKY, Group.SOUND_PACKS, Group.SKY, Group.TOTEM_SIZES,
      Group.SNOW, Group.TNT_MINECARTS, Group.RAILS, Group.DEEPSLATE, Group.STONE, Group.ORES
   );

   /** Game test: see the menu as someone without Astra+. */
   public static volatile boolean lockedForTest;

   private static long lastNudge;
   private static long lastPromo;

   private Plus() {
   }

   /** Astra+ (or Friend / admin, who have it too). */
   public static boolean has() {
      return Ranks.has("vip") || Boolean.getBoolean("astra.testVip") || FabricLoader.getInstance().isModLoaded("astra-gametest") && !lockedForTest;
   }

   /** Whether this page may be opened; moduleName is the card's name (null if none), for the admin panel's rank. */
   public static boolean allowed(Group g, String moduleName) {
      if (g == null || has()) {
         return true;
      }

      if (moduleName == null) {
         moduleName = com.astra.gui.MenuShell.moduleNameOf(g);
      }

      String rank = moduleName == null ? null : Vip.rankOf(moduleName);
      // Since 2.1.8 every module is open without Astra+. Only a role the admin panel gives a module (Friend, Media,
      // Admin...) still counts; "vip" there no longer locks a module.
      if (rank != null && !rank.isEmpty() && !"vip".equalsIgnoreCase(rank)) {
         return Ranks.has(rank);
      }

      if (moduleName != null || FREE.contains(g)) {
         return true;
      }

      // Everything in the module list is open; styles, cosmetics, theme and emotes pages stay Astra+.
      return g.name().startsWith("MOD_");
   }

   /** The friendly note when you click something locked (at most every 4 seconds, no spam). */
   public static void nudge() {
      long now = System.currentTimeMillis();
      if (now - lastNudge < 4000L) {
         return;
      }

      lastNudge = now;
      show("Astra+ needed");
   }

   /** Now and then (at most every 20 minutes) when you use Astra without Astra+: a short word about the Discord. */
   public static void promo() {
      if (has()) {
         return;
      }

      long now = System.currentTimeMillis();
      if (now - lastPromo < 20L * 60L * 1000L) {
         return;
      }

      lastPromo = now;
      show("Get Astra+");
   }

   private static void show(String title) {
      net.minecraft.client.Minecraft c = net.minecraft.client.Minecraft.getInstance();
      c.execute(() -> {
         if (com.astra.gui.lab.Lab.on()) {
            com.astra.gui.AstraToast.show(TOAST, title, PITCH);
            return;
         }

         if (c.getToastManager().getToast(net.minecraft.client.gui.components.toasts.SystemToast.class, TOAST) == null) {
            //#if MC >= 26.1
            //$$ net.minecraft.client.gui.components.toasts.SystemToast.add(c.getToastManager(), TOAST,
            //$$    net.minecraft.network.chat.Component.literal("Astra · " + title), net.minecraft.network.chat.Component.literal(PITCH));
            //#else
            c.getToastManager().addToast(net.minecraft.client.gui.components.toasts.SystemToast.multiline(c, TOAST,
               net.minecraft.network.chat.Component.literal("Astra · " + title), net.minecraft.network.chat.Component.literal(PITCH)));
            //#endif
         }
      });
   }

   private static final net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId TOAST =
      new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(8000L);
}
