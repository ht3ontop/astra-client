package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Astra's PvP extras: Killstreak styles (a big announcer when your kills chain up), Crit Effects
 * (your own particles on critical hits, the vanilla stars can go) and Death Effects (an effect where
 * any other player dies). Saved in config/astra/pvpfx.json.
 */
public final class PvpFx {
   public static final String[] STREAK_STYLES = {"Off", "Classic", "Neon", "Fire", "Gold", "Ice", "Minimal"};
   public static final String[] CRIT_STYLES = {"Off", "Sparks", "Stars", "Hearts", "Flash", "Slash", "Souls", "Pixels", "Totem", "Electric",
      "Vanilla+", "Magic", "Flames", "Glitter", "Cherry", "Blood", "Snow", "Colour"};

   public static int streakStyle = 0;
   public static boolean streakSound = true;
   public static boolean streakSingle = false;
   public static int critStyle = 0;
   public static int critColor = 0xFF5A5A;
   public static int critAmount = 60;
   public static boolean critHideVanilla = false;
   public static boolean critOnlyMine = true;
   public static String deathEffect = "off";

   private static boolean loaded;
   private static int shownStreak;
   private static long shownAt;

   private PvpFx() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("pvpfx.json");
   }

   public static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            streakStyle = Mth.clamp(o.has("streak_style") ? o.get("streak_style").getAsInt() : streakStyle, 0, STREAK_STYLES.length - 1);
            streakSound = !o.has("streak_sound") || o.get("streak_sound").getAsBoolean();
            streakSingle = o.has("streak_single") && o.get("streak_single").getAsBoolean();
            critStyle = Mth.clamp(o.has("crit_style") ? o.get("crit_style").getAsInt() : critStyle, 0, CRIT_STYLES.length - 1);
            critColor = o.has("crit_color") ? o.get("crit_color").getAsInt() & 0xFFFFFF : critColor;
            critAmount = Mth.clamp(o.has("crit_amount") ? o.get("crit_amount").getAsInt() : critAmount, 10, 100);
            critHideVanilla = o.has("crit_hide_vanilla") && o.get("crit_hide_vanilla").getAsBoolean();
            critOnlyMine = !o.has("crit_only_mine") || o.get("crit_only_mine").getAsBoolean();
            deathEffect = o.has("death_effect") ? o.get("death_effect").getAsString() : deathEffect;
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read pvpfx.json: {}", e.toString());
      }
   }

   public static void save() {
      load();
      try {
         JsonObject o = new JsonObject();
         o.addProperty("streak_style", streakStyle);
         o.addProperty("streak_sound", streakSound);
         o.addProperty("streak_single", streakSingle);
         o.addProperty("crit_style", critStyle);
         o.addProperty("crit_color", critColor);
         o.addProperty("crit_amount", critAmount);
         o.addProperty("crit_hide_vanilla", critHideVanilla);
         o.addProperty("crit_only_mine", critOnlyMine);
         o.addProperty("death_effect", deathEffect);
         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save pvpfx.json: {}", e.toString());
      }
   }

   // ---------------------------------------------------------------- Killstreak

   /** Your kill number streak (1 = first kill, 2 = double ...). */
   public static void onMyKill(int streak) {
      load();
      if (streakStyle == 0 || streak < 1 || streak < 2 && !streakSingle) {
         return;
      }

      shownStreak = streak;
      shownAt = System.currentTimeMillis();
      if (streakSound) {
         float pitch = Math.min(2.0F, 0.85F + 0.15F * streak);
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), pitch, 0.7F));
         if (streak >= 3) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch * 0.75F, 0.5F));
         }
      }
   }

   public static String streakWord(int n) {
      return switch (n) {
         case 1 -> "KILL";
         case 2 -> "DOUBLE KILL";
         case 3 -> "TRIPLE KILL";
         case 4 -> "QUADRA KILL";
         case 5 -> "RAMPAGE";
         case 6 -> "UNSTOPPABLE";
         default -> "GODLIKE";
      };
   }

   /** For the menu: shows the announcer once without a kill. */
   public static void preview(int streak) {
      shownStreak = streak;
      shownAt = System.currentTimeMillis();
   }

   public static void renderHud(GuiGraphics ctx) {
      load();
      if (streakStyle == 0 || shownStreak <= 0) {
         return;
      }

      long age = System.currentTimeMillis() - shownAt;
      if (age > 2300L) {
         shownStreak = 0;
         return;
      }

      drawAnnouncer(ctx, ctx.guiWidth() / 2, (int)(ctx.guiHeight() * 0.26F), streakStyle, shownStreak, age / 1000.0F, 1.0F);
   }

   /** The announcer at (cx, cy), t seconds after the kill. Also used by the menu preview. */
   public static void drawAnnouncer(GuiGraphics ctx, int cx, int cy, int style, int streak, float t, float size) {
      var font = Minecraft.getInstance().font;
      float in = Mth.clamp(t / 0.16F, 0.0F, 1.0F);
      float out = Mth.clamp((2.3F - t) / 0.5F, 0.0F, 1.0F);
      float alpha = Math.min(in, out);
      if (alpha <= 0.02F) {
         return;
      }

      String word = streakWord(streak);
      String sub = streak + (streak == 1 ? " kill" : " kills in a row");
      int a = Math.round(alpha * 255.0F) << 24;
      if (style == 6) {
         // Minimal: a small pill with the count.
         String s = word + "  x" + streak;
         int w = font.width(s) + 14;
         ctx.fill(cx - w / 2, cy - 7, cx + w / 2, cy + 8, Math.round(alpha * 150.0F) << 24);
         ctx.drawString(font, s, cx - font.width(s) / 2, cy - 3, a | 0xE8E8EE, false);
         return;
      }

      // pop in: big, then settles
      float pop = 1.0F + (1.0F - easeOut(in)) * 1.1F + (float)Math.max(0.0, Math.sin(t * 9.0F) * 0.04F * out);
      float scale = 2.0F * size * pop;
      int main;
      int glow;
      switch (style) {
         case 2 -> {
            main = 0xBDF6FF;
            glow = 0x16D6FF;
         }
         case 3 -> {
            float f = 0.5F + 0.5F * (float)Math.sin(t * 20.0F);
            main = lerpRgb(0xFFB020, 0xFFF0A0, f);
            glow = 0xFF3A00;
         }
         case 4 -> {
            main = lerpRgb(0xFFD54A, 0xFFF6C8, 0.5F + 0.5F * (float)Math.sin(t * 6.0F));
            glow = 0xB07800;
         }
         case 5 -> {
            main = 0xE6F7FF;
            glow = 0x5AB8FF;
         }
         default -> {
            main = 0xFFFFFF;
            glow = 0xE01E2A;
         }
      }

      var pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(cx, cy);
      pose.scale(scale, scale);
      int w = font.width(word);
      // soft glow: the word a few times around, faint
      int ga = Math.round(alpha * (style == 1 ? 140.0F : 90.0F)) << 24;
      for (int i = 0; i < 8; i++) {
         double ang = i * Math.PI / 4.0;
         float r = style == 1 ? 0.8F : 1.1F;
         ctx.drawString(font, word, Math.round(-w / 2.0F + (float)Math.cos(ang) * r), Math.round(-4.0F + (float)Math.sin(ang) * r), ga | glow, false);
      }

      ctx.drawString(font, word, -w / 2, -4, a | main, false);
      pose.popMatrix();
      // the count under it and a bar that runs out
      int sw = font.width(sub);
      ctx.drawString(font, sub, cx - sw / 2, cy + Math.round(9 * size * 2.0F) - 2, (Math.round(alpha * 200.0F) << 24) | 0xD8D8E0, true);
      float left = Mth.clamp(1.0F - t / 2.3F, 0.0F, 1.0F);
      int bw = Math.round(60 * size);
      int by = cy + Math.round(9 * size * 2.0F) + 9;
      ctx.fill(cx - bw / 2, by, cx + bw / 2, by + 1, Math.round(alpha * 70.0F) << 24 | 0xFFFFFF);
      ctx.fill(cx - bw / 2, by, cx - bw / 2 + Math.round(bw * left), by + 1, a | glow);
   }

   private static float easeOut(float x) {
      return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
   }

   private static int lerpRgb(int a, int b, float t) {
      int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
      return r << 16 | g << 8 | bl;
   }

   // ---------------------------------------------------------------- Crit effects

   /** True when the vanilla crit stars of this hit should not show. */
   public static boolean onCrit(Entity target, boolean magic) {
      load();
      if (critStyle == 0 || target == null) {
         return false;
      }

      if (critOnlyMine && !com.astra.styles.KillEffect.hitRecently(target, 600L)) {
         return false;
      }

      if (CritRise.handles(critStyle)) {
         CritRise.spawn(critStyle, target.position(), target.getBbHeight(), critAmount, critColor);
      } else {
         spawnCrit(target.position().add(0.0, target.getBbHeight() * 0.6, 0.0), target.getBbWidth());
      }
      return critHideVanilla;
   }

   /** The crit burst at a spot (also the menu's test button). */
   public static void spawnCrit(Vec3 at, float width) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }

      if (CritRise.handles(critStyle)) {
         // the test spot is the hit point: rise styles want the feet of a player-sized body
         CritRise.spawn(critStyle, at.add(0.0, -1.08, 0.0), 1.8F, critAmount, critColor);
         return;
      }

      var rnd = mc.level.getRandom();
      int n = Math.max(3, critAmount / 5);
      int rgb = critColor & 0xFFFFFF;
      float spread = Math.max(0.35F, width * 0.7F);
      switch (critStyle) {
         case 4 -> mc.level.addParticle(ColorParticleOption.create(ParticleTypes.FLASH, 0xFF000000 | rgb), at.x, at.y, at.z, 0.0, 0.0, 0.0);
         case 5 -> mc.level.addParticle(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 0.0, 0.0, 0.0);
         default -> {
         }
      }

      for (int i = 0; i < n; i++) {
         double dx = (rnd.nextDouble() - 0.5) * 2.0;
         double dy = (rnd.nextDouble() - 0.3) * 1.6;
         double dz = (rnd.nextDouble() - 0.5) * 2.0;
         double len = Math.max(0.2, Math.sqrt(dx * dx + dy * dy + dz * dz));
         double sp = 0.18 + rnd.nextDouble() * 0.22;
         double vx = dx / len * sp;
         double vy = dy / len * sp + 0.05;
         double vz = dz / len * sp;
         double px = at.x + dx * spread * 0.3;
         double py = at.y + dy * 0.25;
         double pz = at.z + dz * spread * 0.3;
         ParticleOptions p = switch (critStyle) {
            case 1 -> new DustParticleOptions(i % 3 == 0 ? 0xFFFFFF : rgb, 0.7F + rnd.nextFloat() * 0.6F);
            case 2 -> i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREWORK;
            case 3 -> ParticleTypes.HEART;
            case 4 -> new DustParticleOptions(rgb, 1.2F);
            case 5 -> ParticleTypes.CRIT;
            case 6 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 7 -> new DustParticleOptions(i % 2 == 0 ? rgb : lerpRgb(rgb, 0xFFFFFF, 0.5F), 1.6F);
            case 8 -> ParticleTypes.TOTEM_OF_UNDYING;
            case 9 -> ParticleTypes.ELECTRIC_SPARK;
            default -> ParticleTypes.CRIT;
         };
         if (critStyle == 3) {
            // hearts float up slowly instead of flying off
            vx *= 0.25;
            vy = 0.06 + rnd.nextDouble() * 0.05;
            vz *= 0.25;
            if (i > n / 3) {
               break;
            }
         }

         mc.level.addParticle(p, px, py, pz, vx, vy, vz);
      }
   }

   // ---------------------------------------------------------------- Death effects

   public static boolean deathOn() {
      load();
      return com.astra.styles.KillEffect.valid(deathEffect);
   }
}
