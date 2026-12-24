package com.astra.studio.fun;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import com.astra.studio.Safe;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.PetMood;
import com.astra.studio.hit.HitColor;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.TotemRings;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

public final class Killstreak {
   private static final long HIT_WINDOW = 10000L;
   private static final long CRYSTAL_WINDOW = 3000L;
   private static final double CRYSTAL_RANGE = 8.0;
   public static final int GOLD = -14278;
   public static final int RED = -50630;
   private static int streak;
   private static final Map<Integer, Long> HITS = new HashMap<>();
   private static final Deque<Killstreak.Blast> BLASTS = new ArrayDeque<>();
   private static final Set<Integer> COUNTED = new HashSet<>();
   private static boolean wasDead;
   private static int bannerLevel;
   private static long bannerAt;

   public static void register() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (level.isClientSide() && player == Minecraft.getInstance().player) {
            long now = Util.getMillis();
            if (entity instanceof EndCrystal) {
               BLASTS.addLast(new Killstreak.Blast(entity.position(), now));
            } else {
               HITS.put(entity.getId(), now);
            }
         }

         return InteractionResult.PASS;
      });
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astrax", "killstreak"), (ctx, tick) -> Safe.run("Killstreak HUD", () -> render(ctx)));
   }

   public static boolean active() {
      return ModConfig.get().killstreakOn && AccessControl.isAllowed();
   }

   public static int streak() {
      return streak;
   }

   public static int level() {
      if (!active()) {
         return 0;
      } else {
         ModConfig c = ModConfig.get();
         return streak >= c.killstreakRainbow ? 3 : (streak >= c.killstreakRed ? 2 : (streak >= c.killstreakGold ? 1 : 0));
      }
   }

   public static int color() {
      return switch (level()) {
         case 1 -> -14278;
         case 2 -> -50630;
         case 3 -> HitColor.rainbow((float)Util.getMillis() / 500.0F);
         default -> 0;
      };
   }

   public static boolean crystalTint() {
      return level() > 0 && ModConfig.get().killstreakCrystal;
   }

   public static boolean fireTint() {
      return level() > 0 && ModConfig.get().killstreakFire;
   }

   public static void tick(Minecraft client) {
      KillEffects.tickPreview(client);
      if (client.player != null && client.level != null) {
         long now = Util.getMillis();
         boolean dead = client.player.isDeadOrDying();
         if (dead && !wasDead) {
            reset();
         }

         wasDead = dead;

         while (!BLASTS.isEmpty() && now - BLASTS.peekFirst().at() > 3000L) {
            BLASTS.pollFirst();
         }

         HITS.values().removeIf(t -> now - t > 10000L);
         boolean pet = PetMood.active();
         boolean rings = TotemRings.active();
         if (active() || KillEffects.active() || KillSounds.active() || pet || rings) {
            boolean mobs = active() && ModConfig.get().killstreakMobs || KillEffects.mobs() || KillSounds.mobs() || pet || rings && TotemRings.mobsForTest;
            Set<Integer> seen = new HashSet<>();

            for (Entity e : client.level.entitiesForRendering()) {
               if (e instanceof LivingEntity living && e != client.player && (e instanceof Player || mobs) && living.isDeadOrDying()) {
                  seen.add(e.getId());
                  if (!COUNTED.contains(e.getId())) {
                     COUNTED.add(e.getId());
                     if ((HITS.containsKey(e.getId()) || nearBlast(e.position())) && (!(e instanceof Player) || once(e.getName().getString()))) {
                        if (e instanceof Player || KillEffects.mobs()) {
                           KillEffects.onKill(living);
                        }

                        if (e instanceof Player || KillSounds.mobs()) {
                           KillSounds.onKill();
                        }

                        if (active() && (e instanceof Player || ModConfig.get().killstreakMobs)) {
                           addKill();
                        }

                        if (pet) {
                           PetMood.onKill();
                        }

                        if (rings && (e instanceof Player || TotemRings.mobsForTest)) {
                           TotemRings.onKill(living);
                        }
                     }
                  }
               }
            }

            COUNTED.retainAll(seen);
         }
      } else {
         reset();
      }
   }

   /** Victim name -> when it counted (a kill can be seen twice: health 0 and the server's chat line). */
   private static final java.util.Map<String, Long> DONE = new java.util.HashMap<>();

   private static boolean once(String name) {
      long now = Util.getMillis();
      DONE.values().removeIf(t -> now - t > 2500L);
      return DONE.putIfAbsent(name, now) == null;
   }

   /** A kill of yours seen outside the entity scan (a duel server's chat line, see com.astra.KillChat). */
   public static void onExternalKill(String name, Vec3 at, float height) {
      if (!once(name)) {
         return;
      }

      KillEffects.onKill(at, height);
      KillSounds.onKill();
      if (active()) {
         addKill();
      }

      if (PetMood.active()) {
         PetMood.onKill();
      }
   }

   private static boolean nearBlast(Vec3 pos) {
      for (Killstreak.Blast b : BLASTS) {
         if (b.pos().distanceToSqr(pos) <= 64.0) {
            return true;
         }
      }

      return false;
   }

   private static void addKill() {
      int before = level();
      streak++;
      int after = level();
      if (after > before && ModConfig.get().killstreakBanner) {
         bannerLevel = after;
         bannerAt = Util.getMillis();
      }
   }

   private static void reset() {
      KillEffects.resetRun();
      streak = 0;
      HITS.clear();
      BLASTS.clear();
      COUNTED.clear();
   }

   private static void render(GuiGraphics ctx) {
      if (active() && bannerLevel != 0) {
         long t = Util.getMillis() - bannerAt;
         if (t > 2600L) {
            bannerLevel = 0;
         } else {
            Minecraft mc = Minecraft.getInstance();
            Font font = mc.font;
            float in = Math.min(1.0F, (float)t / 180.0F);
            float out = Math.min(1.0F, (float)(2600L - t) / 500.0F);
            float a = Math.min(in, out);
            float scale = 1.6F + (1.0F - in) * 0.8F;
            int col = bannerLevel == 3 ? HitColor.rainbow((float)Util.getMillis() / 300.0F) : (bannerLevel == 2 ? -50630 : -14278);
            String text = Lang.t(streak + " KILLS IN A ROW", streak + " KILLS IN FOLGE");
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(sw / 2.0F, sh * 0.28F);
            m.scale(scale, scale);
            int w = font.width(text);
            int alpha = Math.round(a * 255.0F) << 24;
            ctx.fill(-w / 2 - 6, -4, w / 2 + 6, 12, Math.round(a * 0.55F * 255.0F) << 24);
            ctx.drawString(font, text, -w / 2, 0, alpha | col & 16777215, true);
            m.popMatrix();
            String sub = bannerLevel == 3 ? Lang.t("Rainbow!", "Regenbogen!") : (bannerLevel == 2 ? Lang.t("Red!", "Rot!") : Lang.t("Gold!", "Gold!"));
            ctx.drawString(font, sub, sw / 2 - font.width(sub) / 2, Math.round(sh * 0.28F + 24.0F * scale / 1.6F), alpha | 16777215, true);
            Theme.hGradient(
               ctx,
               sw / 2 - 40,
               Math.round(sh * 0.28F + 34.0F),
               sw / 2 + 40,
               Math.round(sh * 0.28F + 35.0F),
               Theme.withAlpha(col, 0.0F),
               Theme.withAlpha(col, a)
            );
         }
      }
   }

   public static void addKillsForTest(int n) {
      for (int i = 0; i < n; i++) {
         addKill();
      }
   }

   private Killstreak() {
   }

   private record Blast(Vec3 pos, long at) {
   }
}
