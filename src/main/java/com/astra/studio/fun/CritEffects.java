package com.astra.studio.fun;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import com.astra.studio.Safe;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.ui.Lang;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Matrix3x2fStack;

public final class CritEffects {
   public static final List<CritEffects.Style> STYLES = List.of(
      new CritEffects.Style("normal", "Minecraft (more)", "Minecraft (mehr)"),
      new CritEffects.Style("sparks", "Colored sparks", "Farbige Funken"),
      new CritEffects.Style("stars", "Stars", "Sterne"),
      new CritEffects.Style("flames", "Flames", "Flammen"),
      new CritEffects.Style("magic", "Magic", "Magie"),
      new CritEffects.Style("hearts", "Hearts", "Herzen")
   );
   private static long popupAt;
   private static long lastHitAt;
   private static int lastHitId = Integer.MIN_VALUE;

   public static boolean active() {
      return ModConfig.get().critEffectOn && AccessControl.isAllowed() && !FpsSaver.off("effects");
   }

   public static void register() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (level.isClientSide() && player == Minecraft.getInstance().player) {
            lastHitId = entity.getId();
            lastHitAt = Util.getMillis();
            if (active() && ModConfig.get().critEveryHit && entity instanceof LivingEntity) {
               spawn(entity, false);
            }
         }

         return InteractionResult.PASS;
      });
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "crit_popup"), (ctx, tick) -> Safe.run("CritPopup", () -> renderPopup(ctx)));
   }

   public static boolean onCrit(Entity target, boolean magic) {
      if (!active()) {
         return false;
      } else {
         boolean mine = target.getId() == lastHitId && Util.getMillis() - lastHitAt < 1000L;
         if (ModConfig.get().critOnlyMine && !mine) {
            return false;
         } else {
            if (mine && ModConfig.get().critPopup) {
               popupAt = Util.getMillis();
            }

            if (mine && ModConfig.get().critEveryHit) {
               return !"normal".equals(ModConfig.get().critStyle);
            } else {
               spawn(target, magic);
               return !"normal".equals(ModConfig.get().critStyle);
            }
         }
      }
   }

   public static void spawn(Entity target, boolean magic) {
      spawnAt(target.getX(), target.getY(), target.getZ(), target.getBbWidth(), target.getBbHeight(), magic);
   }

   public static void spawnAt(double fx, double fy, double fz, float width, float height, boolean magic) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         ModConfig c = ModConfig.get();
         RandomSource r = level.getRandom();
         int n = Math.round(16.0F * c.critAmount);
         int color = c.critRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) & 16777215 : c.critColor & 16777215;
         double x = fx;
         double y = fy + height * 0.55;
         double z = fz;
         double w = width * 0.6;

         for (int i = 0; i < n; i++) {
            double px = x + (r.nextDouble() - 0.5) * w * 2.0;
            double py = y + (r.nextDouble() - 0.5) * height * 0.7;
            double pz = z + (r.nextDouble() - 0.5) * w * 2.0;
            double vx = (r.nextDouble() - 0.5) * 0.6;
            double vy = r.nextDouble() * 0.35;
            double vz = (r.nextDouble() - 0.5) * 0.6;
            String sw0 = c.critStyle;

            ParticleOptions p = (ParticleOptions)(switch (sw0) {
               case "sparks" -> new DustParticleOptions(color, 0.8F + r.nextFloat() * 0.6F);
               case "stars" -> ParticleTypes.END_ROD;
               case "flames" -> r.nextInt(4) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME;
               case "magic" -> ParticleTypes.ENCHANTED_HIT;
               case "hearts" -> ParticleTypes.HEART;
               default -> magic ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT;
            });
            double slow = !"stars".equals(c.critStyle) && !"flames".equals(c.critStyle) ? 1.0 : 0.25;
            level.addParticle(p, px, py, pz, vx * slow, vy * slow, vz * slow);
         }

         if (c.critSound) {
            level.playLocalSound(x, y, z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.6F, 1.2F + r.nextFloat() * 0.2F, false);
         }
      }
   }

   public static void test() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null) {
         Vec3 at = p.position().add(p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(3.0));
         spawnAt(at.x, p.getY(), at.z, 0.6F, 1.8F, false);
         if (ModConfig.get().critPopup) {
            popupAt = Util.getMillis();
         }
      }
   }

   private static void renderPopup(GuiGraphics ctx) {
      if (active() && ModConfig.get().critPopup) {
         long age = Util.getMillis() - popupAt;
         if (popupAt != 0L && age <= 600L) {
            Minecraft mc = Minecraft.getInstance();
            float t = (float)age / 600.0F;
            float scale = 1.6F - 0.6F * Mth.clamp(t * 3.0F, 0.0F, 1.0F);
            int alpha = Math.round(255.0F * (1.0F - Math.max(0.0F, t - 0.5F) * 2.0F));
            if (alpha > 4) {
               ModConfig c = ModConfig.get();
               int col = c.critRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.critColor;
               String text = "CRIT!";
               int sw = mc.getWindow().getGuiScaledWidth();
               int sh = mc.getWindow().getGuiScaledHeight();
               Matrix3x2fStack m = ctx.pose();
               m.pushMatrix();
               m.translate(sw / 2.0F + 14.0F, sh / 2.0F - 16.0F - t * 8.0F);
               m.scale(scale, scale);
               ctx.drawString(mc.font, text, 0, 0, alpha << 24 | col & 16777215, true);
               m.popMatrix();
            }
         }
      }
   }

   private CritEffects() {
   }

   public record Style(String id, String en, String de) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
