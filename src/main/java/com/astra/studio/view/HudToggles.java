package com.astra.studio.view;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import net.minecraft.resources.Identifier;

public final class HudToggles {
   public static final List<HudToggles.Part> PARTS = List.of(
      new HudToggles.Part("hotbar", "Hotbar", "Hotbar", VanillaHudElements.HOTBAR),
      new HudToggles.Part("health", "Hearts", "Herzen", VanillaHudElements.HEALTH_BAR),
      new HudToggles.Part("armor", "Armor bar", "Rüstungsleiste", VanillaHudElements.ARMOR_BAR),
      new HudToggles.Part("food", "Hunger", "Hunger", VanillaHudElements.FOOD_BAR),
      new HudToggles.Part("air", "Air bubbles", "Luftblasen", VanillaHudElements.AIR_BAR),
      new HudToggles.Part("xpbar", "XP bar", "XP-Leiste", VanillaHudElements.INFO_BAR),
      new HudToggles.Part("xplevel", "XP level", "XP-Level", VanillaHudElements.EXPERIENCE_LEVEL),
      new HudToggles.Part("mount", "Mount health", "Reittier-Leben", VanillaHudElements.MOUNT_HEALTH),
      new HudToggles.Part("crosshair", "Crosshair", "Crosshair", VanillaHudElements.CROSSHAIR),
      new HudToggles.Part("itemname", "Item name", "Item-Name", VanillaHudElements.HELD_ITEM_TOOLTIP),
      new HudToggles.Part("effects", "Effects", "Effekte", VanillaHudElements.STATUS_EFFECTS),
      new HudToggles.Part("bossbar", "Boss bar", "Bossleiste", VanillaHudElements.BOSS_BAR),
      new HudToggles.Part("scoreboard", "Scoreboard", "Scoreboard", VanillaHudElements.SCOREBOARD),
      new HudToggles.Part("actionbar", "Action bar text", "Actionbar-Text", VanillaHudElements.OVERLAY_MESSAGE),
      new HudToggles.Part("title", "Titles", "Titel", VanillaHudElements.TITLE_AND_SUBTITLE),
      new HudToggles.Part("chat", "Chat", "Chat", VanillaHudElements.CHAT),
      new HudToggles.Part("tablist", "Tab list", "Tab-Liste", VanillaHudElements.PLAYER_LIST),
      new HudToggles.Part("subtitles", "Subtitles", "Untertitel", VanillaHudElements.SUBTITLES),
      new HudToggles.Part("overlays", "Screen overlays (pumpkin, frost …)", "Bild-Overlays (Kürbis, Frost …)", VanillaHudElements.MISC_OVERLAYS)
   );

   public static void register() {
      for (HudToggles.Part p : PARTS) {
         HudElementRegistry.replaceElement(p.id(), original -> (ctx, tick) -> {
            if (!hidden(p.key())) {
               original.render(ctx, tick);
            }
         });
      }
   }

   public static boolean hidden(String key) {
      return ModConfig.get().hiddenHud.contains(key) && AccessControl.isAllowed();
   }

   private HudToggles() {
   }

   public record Part(String key, String en, String de, Identifier id) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
