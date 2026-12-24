package com.astra.studio.emote;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import com.astra.studio.Safe;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class GroupHint {
   public static boolean always;

   private GroupHint() {
   }

   public static void register() {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "group_emote"), (ctx, tick) -> Safe.run("GroupHint", () -> render(ctx)));
   }

   private static void render(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (ModConfig.get().groupHint && AccessControl.isAllowed() && mc.player != null && (mc.screen == null || always) && Emotes.playing() == null) {
         List<Emotes.Host> hosts = Emotes.hosts();
         if (!hosts.isEmpty()) {
            Emotes.Host h = hosts.get(0);
            Font font = mc.font;
            String text = (Emotes.joinKeySet() ? Emotes.joinKey() : Emotes.key()).getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT)
               + ": "
               + Lang.t("join ", "Mitmachen bei ")
               + h.name()
               + " ("
               + h.emote().title()
               + ")";
            int w = font.width(text);
            int x = ctx.guiWidth() / 2;
            int y = ctx.guiHeight() - 72;
            Theme.round(ctx, x - w / 2 - 7, y - 4, x + (w + 1) / 2 + 7, y + 12, -1072688616);
            ctx.drawString(font, text, x - w / 2, y, -1, true);
         }
      }
   }
}
