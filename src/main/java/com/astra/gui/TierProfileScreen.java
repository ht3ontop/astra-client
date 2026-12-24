package com.astra.gui;

import com.astra.TierLists;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * /tiers &lt;name&gt; and /tiertagger &lt;name&gt;: a player's tier profile like the tier mods show it -
 * the skin on the left, region, points (with the title), global rank and every ranking on the right.
 */
public class TierProfileScreen extends Screen {
   private final TierLists.Source source;
   private final String name;
   private volatile UUID id;
   private volatile TierLists.Profile profile;
   private volatile String error;
   private volatile Supplier<PlayerSkin> skin;

   private TierProfileScreen(TierLists.Source source, String name) {
      super(Component.literal(name));
      this.source = source;
      this.name = name;
   }

   /** Game test: the screen with a profile already there. */
   public static TierProfileScreen forTest(TierLists.Source source, String name, UUID id, TierLists.Profile profile) {
      TierProfileScreen s = new TierProfileScreen(source, name);
      s.id = id;
      s.profile = profile;
      return s;
   }

   /** Opens the screen (after the chat has closed) and loads the profile. */
   public static void open(TierLists.Source source, String name) {
      Minecraft mc = Minecraft.getInstance();
      TierProfileScreen s = new TierProfileScreen(source, name);
      mc.schedule(() -> mc.setScreen(s));
      TierLists.lookup(source, name, (id, p, err) -> {
         s.id = id;
         s.profile = p;
         s.error = err;
         if (id != null) {
            s.loadSkin(id);
         }
      });
   }

   private void loadSkin(UUID uuid) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() != null) {
         net.minecraft.client.multiplayer.PlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
         if (info != null) {
            this.skin = info::getSkin;
            return;
         }
      }

      java.util.concurrent.CompletableFuture.runAsync(() -> {
         try {
            var r = mc.services().sessionService().fetchProfile(uuid, false);
            if (r != null) {
               Supplier<PlayerSkin> lookup = mc.getSkinManager().createLookup(r.profile(), false);
               mc.execute(() -> this.skin = lookup);
            }
         } catch (RuntimeException ignored) {
         }
      });
   }

   /** MCTiers' titles for the points. */
   static String title(int points) {
      if (points >= 400) {
         return "Combat Grandmaster";
      } else if (points >= 250) {
         return "Combat Master";
      } else if (points >= 100) {
         return "Combat Ace";
      } else if (points >= 50) {
         return "Combat Specialist";
      } else if (points >= 20) {
         return "Combat Cadet";
      } else {
         return points >= 10 ? "Combat Novice" : "Rookie";
      }
   }

   private static MutableComponent lit(String s, int rgb) {
      return Component.literal(s).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }

   /** The lines on the right. */
   List<Component> lines() {
      List<Component> out = new ArrayList<>();
      TierLists.Profile p = this.profile;
      if (this.error != null) {
         out.add(lit(this.error, 0xFF6060));
         return out;
      } else if (p == null) {
         out.add(lit("Loading…", 0xAAAAAA));
         return out;
      }

      if (p.region() != null) {
         out.add(lit("Region: ", 0xFFFFFF).append(lit(p.region(), regionColour(p.region()))));
      }

      out.add(lit("Points: ", 0xFFFFFF).append(lit(p.points() + " (" + title(p.points()) + ")", 0xFFC646)));
      if (p.overall() > 0) {
         out.add(lit("Global rank: ", 0xFFFFFF).append(lit("#" + p.overall(), 0x8FA4C8)));
      }

      out.add(Component.empty());
      if (p.rankings().isEmpty()) {
         out.add(lit(this.name + " does not have any tiers.", 0xAAAAAA));
         return out;
      }

      out.add(lit("Rankings:", 0xFFFFFF));
      for (Map.Entry<String, TierLists.Ranking> e : TierLists.sorted(p)) {
         out.add(TierLists.rankingLine(this.source, e.getKey(), e.getValue()));
      }

      return out;
   }

   private static int regionColour(String region) {
      return switch (region) {
         case "NA" -> 0xFF6A6E;
         case "EU" -> 0x6AFF8A;
         case "SA" -> 0xFF9900;
         case "AU" -> 0xF6B26B;
         case "ME" -> 0xFFD966;
         case "AS" -> 0xC27BA0;
         case "AF" -> 0x674EA7;
         default -> 0xAAAAAA;
      };
   }

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         int left = this.width / 2 - 170;
         int top = this.height / 2 - 90;
         float y0 = Math.max(2.0F, top - 36.0F);
         LabUi.sheet(ctx, left - 12.0F, y0, 364.0F, Math.min(this.height - 4.0F, top + 206.0F) - y0, this.openedAt);
         com.astra.gui.lab.Lab.begin(ctx);
         com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
         float r = Math.min(d.panelRadius * 0.5F, 12.0F);
         com.astra.gui.lab.Lab.rect(left, top, 130.0F, 180.0F, r, d.panel, d.panelLow);
         com.astra.gui.lab.Lab.border(left, top, 130.0F, 180.0F, r, 1.0F, d.panelLine, d.panelLineLow);
         com.astra.gui.lab.Lab.end();
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      int left = this.width / 2 - 170;
      int top = this.height / 2 - 90;
      if (com.astra.gui.lab.Lab.on()) {
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.centered(com.astra.gui.lab.Lab.BOLD, 11.0F, this.name, this.width / 2.0F, Math.max(12.0F, top - 18.0F), com.astra.gui.lab.Lab.d().text);
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, this.source == TierLists.PVPTIERS ? "PvPTiers" : "MCTiers", this.width / 2.0F, Math.min(this.height - 12.0F, top + 194.0F), com.astra.gui.lab.Lab.d().muted);
         com.astra.gui.lab.Lab.end();
         this.model(ctx, left, top, left + 130, top + 180, mx, my);
         int x = left + 150;
         int y = top + 10;
         for (Component line : this.lines()) {
            ctx.drawString(this.font, line, x, y, 0xFFFFFFFF, true);
            y += line.getString().isEmpty() ? 8 : 13;
         }

         return;
      }

      ctx.drawCenteredString(this.font, Component.literal(this.name).withStyle(net.minecraft.ChatFormatting.BOLD), this.width / 2, Math.max(8, top - 22), 0xFFFFFFFF);
      this.model(ctx, left, top, left + 130, top + 180, mx, my);
      int x = left + 150;
      int y = top + 10;
      for (Component line : this.lines()) {
         ctx.drawString(this.font, line, x, y, 0xFFFFFFFF, true);
         y += line.getString().isEmpty() ? 8 : 13;
      }

      ctx.drawCenteredString(this.font, Component.literal(this.source == TierLists.PVPTIERS ? "PvPTiers" : "MCTiers"), this.width / 2, Math.min(this.height - 14, top + 196), 0xFF7A7A86);
   }

   private void model(GuiGraphics ctx, int x0, int y0, int x1, int y1, int mx, int my) {
      Supplier<PlayerSkin> s = this.skin;
      UUID uuid = this.id;
      AvatarRenderState st = new AvatarRenderState();
      st.entityType = EntityType.PLAYER;
      st.skin = s != null ? s.get() : net.minecraft.client.resources.DefaultPlayerSkin.get(uuid == null ? new UUID(0L, 0L) : uuid);
      st.showHat = st.showJacket = st.showLeftPants = st.showRightPants = st.showLeftSleeve = st.showRightSleeve = true;
      st.boundingBoxWidth = 0.6F;
      st.boundingBoxHeight = 1.8F;
      st.lightCoords = 15728880;
      float cx = (x0 + x1) / 2.0F;
      float cy = y0 + (y1 - y0) * 0.3F;
      float f = (float)Math.atan((cx - mx) / 40.0F);
      float g = (float)Math.atan((cy - my) / 40.0F);
      st.bodyRot = 180.0F + f * 20.0F;
      st.yRot = f * 20.0F;
      st.xRot = -g * 20.0F;
      float size = Math.min((x1 - x0) * 0.62F, (y1 - y0) / 1.9F);
      org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateZ((float)Math.PI);
      org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX(g * 20.0F * (float)(Math.PI / 180.0));
      rot.mul(cam);
      ctx.submitEntityRenderState(st, size, new org.joml.Vector3f(0.0F, st.boundingBoxHeight / 2.0F, 0.0F), rot, cam, x0, y0, x1, y1);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
