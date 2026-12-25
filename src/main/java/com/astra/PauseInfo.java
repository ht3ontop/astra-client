package com.astra;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * A see-through bar at the top of the pause menu: astra version, FPS, ping, server, VIP and the time.
 */
public final class PauseInfo {
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
   private static final String VERSION = FabricLoader.getInstance()
      .getModContainer("astra")
      .map(m -> m.getMetadata().getVersion().getFriendlyString())
      .orElse("?");

   private PauseInfo() {
   }

   public static void render(GuiGraphics ctx, int screenWidth) {
      Minecraft c = Minecraft.getInstance();
      Font font = c.font;
      MutableComponent line = Component.empty();
      UUID me = c.getUser().getProfileId();
      if (com.astra.Watermarks.shown()) {
         line.append(Badges.withLogo(me, Component.literal("Astra " + VERSION).setStyle(color(MenuTheme.accent()))));
         add(line, "FPS ", String.valueOf(c.getFps()));
      } else {
         // Watermarks off (owner / admin): the bar starts with the FPS.
         line.append(Component.literal("FPS ").setStyle(color(MenuTheme.withAlpha(MenuTheme.subtext(), 0xFF))))
            .append(Component.literal(String.valueOf(c.getFps())).setStyle(color(MenuTheme.withAlpha(MenuTheme.text(), 0xFF))));
      }

      ClientPacketListener net = c.getConnection();
      PlayerInfo self = net != null && me != null ? net.getPlayerInfo(me) : null;
      if (c.isLocalServer()) {
         add(line, "", "Singleplayer");
      } else {
         if (self != null) {
            add(line, "Ping ", self.getLatency() + " ms");
         }

         ServerData server = c.getCurrentServer();
         if (server != null) {
            add(line, "", server.ip);
         }
      }

      if (Vip.active()) {
         long until = Vip.until();
         add(line, "Astra+ ", until == 0L ? "permanent" : "until " + java.time.Instant.ofEpochSecond(until)
            .atZone(java.time.ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM. HH:mm")));
      }

      add(line, "", LocalTime.now().format(CLOCK));

      int w = font.width(line) + 16;
      int h = 16;
      int x = (screenWidth - w) / 2;
      int y = 5;
      MenuTheme.round(ctx, x, y, w, h, 0x55000000);
      MenuTheme.outline(ctx, x, y, w, h, MenuTheme.withAlpha(MenuTheme.edgeSoft(), 0x70));
      ctx.drawString(font, line, x + 8, y + 4, 0xFFFFFFFF, true);
   }

   private static void add(MutableComponent line, String label, String value) {
      line.append(Component.literal("  ·  ").setStyle(color(MenuTheme.withAlpha(MenuTheme.subtext(), 0xFF))));
      if (!label.isEmpty()) {
         line.append(Component.literal(label).setStyle(color(MenuTheme.withAlpha(MenuTheme.subtext(), 0xFF))));
      }

      line.append(Component.literal(value).setStyle(color(MenuTheme.withAlpha(MenuTheme.text(), 0xFF))));
   }

   private static Style color(int argb) {
      return Style.EMPTY.withColor(argb & 0xFFFFFF);
   }
}
