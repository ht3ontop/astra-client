package com.astra.studio.view;

import java.util.Locale;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.ui.Theme;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.Font.DisplayMode;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3x2fStack;

public final class RoleSign {
   private static final int GREY = 10070709;
   private static final int LIVE_RED = 16726862;
   private static final float LINE = 0.225F;
   private static final float GAP = 0.045F;
   private static boolean live;

   private RoleSign() {
   }

   public static RoleSign.Look of(String name, int color, int color2, float size) {
      String n = clean(name);
      return n.isEmpty()
         ? null
         : new RoleSign.Look(
            n, color < 0 ? -1 : color & 16777215, color2 < 0 ? -1 : color2 & 16777215, Float.isFinite(size) ? Math.max(0.5F, Math.min(2.0F, size)) : 1.0F
         );
   }

   public static String clean(String raw) {
      if (raw == null) {
         return "";
      } else {
         StringBuilder b = new StringBuilder();

         for (int i = 0; i < raw.length() && b.length() < 24; i++) {
            char c = raw.charAt(i);
            if (c == ' ') {
               if (!b.isEmpty() && b.charAt(b.length() - 1) != ' ') {
                  b.append(c);
               }
            } else if (Character.isLetterOrDigit(c) && c < 8192 || "-_+&./!#'".indexOf(c) >= 0) {
               b.append(c);
            }
         }

         return b.toString().replaceAll("^[-_./#&' ]+|[-_./#&' ]+$", "");
      }
   }

   public static RoleSign.Look own() {
      return ModConfig.get().roleSignOn ? mine() : null;
   }

   public static RoleSign.Look mine() {
      DiscordLink.Role top = OnlineCosmetics.connected() ? DiscordLink.top() : null;
      return top == null ? null : of(top.name(), top.color(), top.color2(), ModConfig.get().roleSignSize);
   }

   public static boolean live() {
      return live && DiscordLink.has(8) && OnlineCosmetics.connected();
   }

   public static void setLive(boolean on) {
      live = on;
   }

   public static boolean active() {
      return own() != null || live();
   }

   private static Component text(RoleSign.Look sign, boolean live) {
      MutableComponent out = Component.empty().withStyle(s -> s.withShadowColor(1342177280));
      if (sign != null) {
         String name = sign.name().toUpperCase(Locale.ROOT);
         int c1 = sign.color() < 0 ? 10070709 : sign.color();
         int n = name.length();
         if (sign.color2() < 0) {
            out.append(Component.literal(name).withColor(c1));
         } else {
            for (int i = 0; i < n; i++) {
               int c = Theme.lerpColor(0xFF000000 | c1, 0xFF000000 | sign.color2(), n == 1 ? 0.5F : i / (n - 1.0F));
               out.append(Component.literal(String.valueOf(name.charAt(i))).withColor(c & 16777215));
            }
         }
      }

      if (live) {
         if (sign != null) {
            out.append("  ");
         }

         double t = Util.getMillis() % 1600L / 1600.0;
         int dot = Theme.lerpColor(-50354, -10874855, (float)(0.5 - 0.5 * Math.cos(t * Math.PI * 2.0)));
         out.append(Component.literal("● ").withColor(dot & 16777215)).append(Component.literal("LIVE").withColor(16726862));
      }

      return out;
   }

   static float submit(PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, Vec3 at, float bottom, RoleSign.Look sign, boolean live) {
      if (sign == null && !live) {
         return 0.0F;
      } else {
         float s = sign == null ? 1.0F : sign.size();
         FormattedCharSequence seq = text(sign, live).getVisualOrderText();
         pose.pushPose();
         pose.translate(at.x, bottom + 0.225F * s, at.z);
         pose.mulPose(camera.orientation);
         pose.scale(0.025F * s, -0.025F * s, 0.025F * s);
         collector.submitText(pose, -Minecraft.getInstance().font.width(seq) / 2.0F, 0.0F, seq, true, DisplayMode.NORMAL, 15728880, -1, 0, 0);
         pose.popPose();
         return 0.225F * s + 0.045F;
      }
   }

   public static void draw(GuiGraphics ctx, Font font, RoleSign.Look sign, boolean live, float cx, float bottom, float scale) {
      if (sign != null || live) {
         Component text = text(sign, live);
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(cx, bottom - 9.0F * scale);
         m.scale(scale, scale);
         ctx.drawString(font, text, -font.width(text) / 2, 0, -1, true);
         m.popMatrix();
      }
   }

   static void quad(
      VertexConsumer vc, Pose entry, float x, float y, float w, float h, float u1, float v1, float u2, float v2, int left, int right, float lean
   ) {
      float du = w == 0.0F ? 0.0F : lean * (u2 - u1) / w;
      float[][] corners = new float[][]{{x, y, u1, v2}, {x + w, y, u2, v2}, {x + w + lean, y + h, u2 + du, v1}, {x + lean, y + h, u1 + du, v1}};
      int[] colors = new int[]{left, right, right, left};

      for (int side = 0; side < 2; side++) {
         for (int i = 0; i < 4; i++) {
            int k = side == 0 ? i : 3 - i;
            float[] p = corners[k];
            vc.addVertex(entry, p[0], p[1], 0.0F)
               .setColor(colors[k])
               .setUv(p[2], p[3])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(entry, 0.0F, 0.0F, side == 0 ? 1.0F : -1.0F);
         }
      }
   }

   public record Look(String name, int color, int color2, float size) {
   }
}
