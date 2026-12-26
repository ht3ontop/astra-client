package com.astra;

import com.astra.compat.Gui;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Stun Slam Streak: counts your stun slams in a row (axe breaks the shield, the mace smash lands right after) and
 * shows them with a crest on the HUD, an effect where the slam landed ({@link StunSlamFx}) and a sound. Six levels,
 * each one adds to the one before. It only watches: it never attacks, aims or swaps items.
 * <p>
 * A slam counts when the server says the smash landed on the target you just axed: its smash sound at your place, or
 * new damage on the target. (Right after the blocked axe hit the server sends no damage event for the smash, so the
 * sound is the usual sign; a blocked or missed smash makes no such sound.) The streak ends
 * when a stun slam doesn't hit (the smash does no damage, or you broke the shield while falling and no smash follows),
 * with your own death, or after a time limit if you set one. Normal hits in between don't matter. Saved in config/astra/stunslam.json. While the module is off nothing is tracked.
 */
public final class StunSlamStreak {
   public static final String[] LEVELS = {"STUN SLAM", "DOUBLE SLAM", "SHATTER", "RUIN", "SOVEREIGN", "ECLIPSE"};
   /** The streak at which each level starts. */
   private static final int[] FROM = {1, 2, 3, 5, 7, 10};
   static final int[] COLOURS = {0xDDE4F0, 0x8FC7FF, 0xA77BFF, 0xFF3B5C, 0xFFC857, 0xFFF1D0};
   public static final String[] TIMES = {"Off", "15 s", "30 s", "60 s", "2 min"};
   private static final int[] TIME_SECONDS = {0, 15, 30, 60, 120};

   /** Vanilla: a mace smashes when you have fallen more than 1.5 blocks (and aren't gliding). */
   private static final double SMASH_FALL = 1.5;
   /** The mace has to follow the axe within this time. */
   private static final long FOLLOW_MS = 1000L;
   /** No damage from the server after this time: the smash didn't land. */
   private static final long ANSWER_MS = 1200L;
   private static final long END_MS = 700L;
   private static final int W = 104;
   private static final int H = 48;

   public static boolean on = false;
   public static boolean hud = true;
   public static boolean worldFx = true;
   public static boolean sound = true;
   public static int volume = 70;
   public static int size = 100;
   public static int strength = 100;
   public static int timeLimit = 0;
   public static boolean endOnMiss = true;
   /** On a stun slam only the streak's effect shows, not the Mace Effects one on top of it. */
   public static boolean replaceMace = true;
   public static int best = 0;

   private static boolean loaded;
   private static int streak;
   private static long lastAt;
   /** The streak that just ended (it fades out on the HUD). */
   private static int endedStreak;
   private static long endedAt;
   private static Axe axe;
   private static Slam slam;
   private static int brokenId = -1;
   private static long brokenAt;
   private static int demo;
   private static long demoAt;

   /**
    * Your last axe hit: on whom, when, whether it hit a raised shield from the front, and whether you were falling far
    * enough for a smash (then it is the start of a stun slam, not a normal hit from the ground).
    */
   private record Axe(int target, long at, boolean onShield, boolean falling) {
      boolean brokeShield() {
         return this.onShield || brokenId == this.target && brokenAt >= this.at;
      }
   }

   /** A smash the server hasn't answered yet. */
   private static final class Slam {
      final LivingEntity target;
      final Axe axe;
      final long at;
      /** Where you were, the server plays the smash sound there. */
      final Vec3 from;
      int hurt;

      Slam(LivingEntity target, Axe axe, long at, Vec3 from) {
         this.from = from;
         this.target = target;
         this.axe = axe;
         this.at = at;
         this.hurt = target.hurtTime;
      }

      boolean onBrokenShield() {
         return this.axe.brokeShield();
      }
   }

   private StunSlamStreak() {
   }

   public static void register() {
      load();
      AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         if (on && world.isClientSide() && player == Minecraft.getInstance().player && entity instanceof LivingEntity victim) {
            attack((LocalPlayer)player, victim);
         }

         return InteractionResult.PASS;
      });
      SafeTick.end(StunSlamStreak::tick);
      StunSlamFx.register();
   }

   // --- settings ---------------------------------------------------------------------------------

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("stunslam.json");
   }

   public static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            on = bool(o, "on", on);
            hud = bool(o, "hud", hud);
            worldFx = bool(o, "world_fx", worldFx);
            sound = bool(o, "sound", sound);
            endOnMiss = bool(o, "end_on_miss", endOnMiss);
            replaceMace = bool(o, "replace_mace", replaceMace);
            volume = number(o, "volume", volume, 0, 100);
            size = number(o, "size", size, 50, 150);
            strength = number(o, "strength", strength, 20, 100);
            timeLimit = number(o, "time_limit", timeLimit, 0, TIMES.length - 1);
            best = number(o, "best", best, 0, Integer.MAX_VALUE);
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read stunslam.json: {}", e.toString());
      }
   }

   private static boolean bool(JsonObject o, String key, boolean def) {
      return o.has(key) ? o.get(key).getAsBoolean() : def;
   }

   private static int number(JsonObject o, String key, int def, int min, int max) {
      return o.has(key) ? Mth.clamp(o.get(key).getAsInt(), min, max) : def;
   }

   public static void save() {
      load();
      try {
         JsonObject o = new JsonObject();
         o.addProperty("on", on);
         o.addProperty("hud", hud);
         o.addProperty("world_fx", worldFx);
         o.addProperty("sound", sound);
         o.addProperty("end_on_miss", endOnMiss);
         o.addProperty("replace_mace", replaceMace);
         o.addProperty("volume", volume);
         o.addProperty("size", size);
         o.addProperty("strength", strength);
         o.addProperty("time_limit", timeLimit);
         o.addProperty("best", best);
         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save stunslam.json: {}", e.toString());
      }
   }

   public static void set(boolean value) {
      load();
      on = value;
      reset();
      save();
   }

   // --- counting ---------------------------------------------------------------------------------

   /** 1 to 6. */
   public static int level(int streak) {
      int level = 1;
      for (int i = 0; i < FROM.length; i++) {
         if (streak >= FROM[i]) {
            level = i + 1;
         }
      }

      return level;
   }

   public static int streak() {
      return streak;
   }

   private static void attack(LocalPlayer me, LivingEntity victim) {
      ItemStack held = me.getMainHandItem();
      long now = System.currentTimeMillis();
      boolean falling = me.fallDistance > SMASH_FALL && !me.isFallFlying();
      if (held.is(net.minecraft.tags.ItemTags.AXES)) {
         boolean onShield = victim.isBlocking() && facing(victim, me.position());
         // A second axe click on a shield that is already down doesn't undo the first one.
         if (onShield || axe == null || axe.target != victim.getId() || now - axe.at > FOLLOW_MS || !axe.brokeShield()) {
            axe = new Axe(victim.getId(), now, onShield, falling);
         }
      } else if (held.is(Items.MACE) && axe != null && slam == null && axe.target == victim.getId() && now - axe.at <= FOLLOW_MS && falling) {
         slam = new Slam(victim, axe, now, me.position());
         // One axe hit is good for one slam: a second click before the server answered doesn't count again.
         axe = null;
      }
   }

   /** A shield only covers the front. */
   private static boolean facing(LivingEntity victim, Vec3 from) {
      Vec3 view = victim.getViewVector(1.0F);
      return view.x * (from.x - victim.getX()) + view.z * (from.z - victim.getZ()) > 0.0;
   }

   /** The server played the shield-break sound at this entity. */
   public static void onShieldBreak(LivingEntity e) {
      if (on) {
         brokenId = e.getId();
         brokenAt = System.currentTimeMillis();
      }
   }

   private static void tick(Minecraft mc) {
      if (demo > 0) {
         demoTick(mc);
      }

      if (!on) {
         return;
      }

      if (mc.player == null || mc.level == null) {
         reset();
         return;
      }

      long now = System.currentTimeMillis();
      if (slam != null) {
         answer(mc, slam, now);
      }

      if (axe != null && now - axe.at > FOLLOW_MS) {
         // The shield was down, but no smash came or it went past them.
         boolean missed = axe.falling && axe.brokeShield() && mc.level.getEntity(axe.target) instanceof LivingEntity t && !t.isDeadOrDying();
         axe = null;
         if (missed && endOnMiss && streak > 0 && slam == null) {
            end(now);
         }
      }

      int limit = TIME_SECONDS[timeLimit];
      // A smash that is still on its way keeps the streak open.
      if (streak > 0 && (mc.player.isDeadOrDying() || limit > 0 && slam == null && now - lastAt > limit * 1000L)) {
         end(now);
      }
   }

   private static void answer(Minecraft mc, Slam s, long now) {
      LivingEntity t = s.target;
      // The hurt time only ever goes up when the server reports new damage.
      boolean hurt = t.hurtTime > s.hurt;
      s.hurt = t.hurtTime;
      DamageSource by = hurt ? t.getLastDamageSource() : null;
      if (hurt && (by == null || by.getEntity() == null || by.getEntity() == mc.player)) {
         hit(s, now);
      } else if (t.isRemoved()) {
         slam = null;
      } else if (now - s.at > ANSWER_MS) {
         slam = null;
         if (endOnMiss && streak > 0 && s.onBrokenShield()) {
            end(now);
         }
      }
   }

   private static void hit(Slam s, long now) {
      slam = null;
      if (s.onBrokenShield()) {
         landed(s.target.position(), s.target.getBbHeight(), now);
      }
   }

   /** The server played a mace smash sound: a smash landed there. */
   public static void onSmashSound(double x, double y, double z) {
      if (on && slam != null && slam.from.distanceToSqr(x, y, z) < 9.0) {
         hit(slam, System.currentTimeMillis());
      }
   }

   private static void landed(Vec3 at, float height, long now) {
      streak++;
      lastAt = now;
      endedStreak = 0;
      if (streak > best) {
         best = streak;
         save();
      }

      show(streak, at, height);
   }

   private static void show(int count, Vec3 at, float height) {
      int level = level(count);
      if (worldFx) {
         StunSlamFx.add(level, count, at, height);
      }

      if (sound) {
         play("level_" + level);
      }
   }

   private static void end(long now) {
      if (sound && streak > 1) {
         play("lost");
      }

      endedStreak = streak;
      endedAt = now;
      streak = 0;
   }

   private static void reset() {
      streak = 0;
      endedStreak = 0;
      axe = null;
      slam = null;
      demo = 0;
      brokenId = -1;
      StunSlamFx.clear();
   }

   private static void play(String name) {
      SoundEvent s = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("astra", "stun_slam." + name));
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, 1.0F, volume / 100.0F));
   }

   /** The Mace Effects stay quiet for a stun slam that shows its own effect. */
   public static boolean replacesMace() {
      return on && worldFx && replaceMace && (slam != null && slam.onBrokenShield() || streak > 0 && System.currentTimeMillis() - lastAt < 400L);
   }

   // --- "Try it" ---------------------------------------------------------------------------------

   /** Plays all six levels in front of you; your real streak stays as it is. */
   public static void playAll() {
      demo = 1;
      demoAt = 0L;
   }

   private static void demoTick(Minecraft mc) {
      long now = System.currentTimeMillis();
      if (mc.player == null || demo > LEVELS.length && now - demoAt > 2200L) {
         demo = 0;
      } else if (demo <= LEVELS.length && now - demoAt > 1700L) {
         Vec3 look = Vec3.directionFromRotation(0.0F, mc.player.getYRot());
         show(FROM[demo - 1], mc.player.position().add(look.scale(4.5)), 1.8F);
         demo++;
         demoAt = now;
      }
   }

   // --- HUD --------------------------------------------------------------------------------------

   public static void renderHud(GuiGraphics ctx) {
      if (!on && demo == 0) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      boolean editor = mc.screen instanceof com.astra.gui.HudEditorScreen;
      if (!hud || mc.screen instanceof com.astra.gui.AstraScreen) {
         return;
      }

      long now = System.currentTimeMillis();
      int count;
      float since;
      float ending = 0.0F;
      float left = -1.0F;
      if (demo > 1) {
         count = FROM[demo - 2];
         since = (now - demoAt) / 1000.0F;
      } else if (streak > 0) {
         count = streak;
         since = (now - lastAt) / 1000.0F;
         int limit = TIME_SECONDS[timeLimit];
         left = limit > 0 ? Mth.clamp(1.0F - since / limit, 0.0F, 1.0F) : -1.0F;
         since = StunSlamFx.testSeconds >= 0.0 ? (float)StunSlamFx.testSeconds : since;
      } else if (endedStreak > 0 && now - endedAt < END_MS) {
         count = endedStreak;
         since = 10.0F;
         ending = (now - endedAt) / (float)END_MS;
      } else if (editor) {
         count = 7;
         since = 10.0F;
         left = 0.6F;
      } else {
         return;
      }

      int[] at = HudLayout.place("stunslam", ctx, W, H, ctx.guiWidth() / 2 + 46, ctx.guiHeight() / 2 - H / 2);
      draw(ctx, at[0], at[1], 1.0F, count, since, ending, left);
   }

   /**
    * The crest with the count, the level's name and the time left. since = seconds since the slam, ending = 0..1 while a
    * lost streak fades, left = time left 0..1 (below 0: no bar). Also used by the module page.
    */
   public static void draw(GuiGraphics ctx, float x, float y, float scale, int count, float since, float ending, float left) {
      int level = level(count);
      int rgb = ending > 0.0F ? 0x9A9FAA : COLOURS[level - 1];
      float in = Mth.clamp(since / 0.14F, 0.0F, 1.0F);
      float pop = 1.0F - (1.0F - Mth.clamp(since / 0.32F, 0.0F, 1.0F)) * (1.0F - Mth.clamp(since / 0.32F, 0.0F, 1.0F));
      // Bright right after the slam, then calmer so it doesn't pull your eyes away.
      float alpha = in * (1.0F - ending) * (since > 2.0F ? Math.max(0.78F, 1.0F - (since - 2.0F) * 0.4F) : 1.0F);
      int a = Math.round(alpha * 255.0F);
      if (a < 8) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Gui.push(ctx);
      Gui.translate(ctx, x, y + ending * 6.0F);
      Gui.scale(ctx, scale, scale);

      // The crest drops onto its place like the mace.
      float s = 1.0F + (1.0F - pop) * (0.5F + 0.1F * level);
      Identifier crest = Identifier.fromNamespaceAndPath("astra", "textures/effect/stun_slam/crest_" + level + ".png");
      Gui.push(ctx);
      Gui.translate(ctx, H / 2.0F, H / 2.0F);
      Gui.scale(ctx, s * H / 256.0F, s * H / 256.0F);
      Gui.texture(ctx, crest, -128, -128, 256, 256, 256, 256, a << 24 | (ending > 0.0F ? 0x8A8E98 : 0xFFFFFF));
      Gui.pop(ctx);
      float ghost = Mth.clamp(since / 0.45F, 0.0F, 1.0F);
      if (ghost < 1.0F) {
         // One fading copy that grows away: the impact.
         float g = (1.0F + ghost * (0.35F + 0.08F * level)) * H / 256.0F;
         Gui.push(ctx);
         Gui.translate(ctx, H / 2.0F, H / 2.0F);
         Gui.scale(ctx, g, g);
         Gui.texture(ctx, crest, -128, -128, 256, 256, 256, 256, Math.max(4, Math.round((1.0F - ghost) * 0.45F * a)) << 24 | rgb);
         Gui.pop(ctx);
      }

      int tx = H + 4;
      Gui.push(ctx);
      Gui.translate(ctx, tx, 8.0F);
      Gui.scale(ctx, 2.0F, 2.0F);
      ctx.drawString(mc.font, "x" + count, 0, 0, a << 24 | (ending > 0.0F ? rgb : 0xFFFFFF), true);
      Gui.pop(ctx);
      Gui.push(ctx);
      Gui.translate(ctx, tx, 27.0F);
      Gui.scale(ctx, 0.75F, 0.75F);
      ctx.drawString(mc.font, LEVELS[level - 1], 0, 0, a << 24 | rgb, true);
      Gui.pop(ctx);
      if (left >= 0.0F && ending <= 0.0F) {
         int bw = W - tx;
         ctx.fill(tx, 37, tx + bw, 38, Math.round(a * 0.3F) << 24);
         ctx.fill(tx, 37, tx + Math.round(bw * left), 38, a << 24 | rgb);
      }

      Gui.pop(ctx);
   }

   /** The module page's preview: the levels one after the other. */
   public static void preview(GuiGraphics ctx, int x0, int y0, int x1, int y1) {
      long ms = System.currentTimeMillis();
      int i = (int)(ms / 1800L % LEVELS.length);
      float scale = Math.min(1.5F, (x1 - x0 - 12) / (float)W);
      ctx.fill(x0, y0, x1, y1, 0xC00B0C11);
      ctx.enableScissor(x0, y0, x1, y1);
      draw(ctx, (x0 + x1 - W * scale) / 2.0F, (y0 + y1 - H * scale) / 2.0F, scale, FROM[i], ms % 1800L / 1000.0F, 0.0F, -1.0F);
      ctx.disableScissor();
   }

   // --- game tests -------------------------------------------------------------------------------

   /** Shows a streak on the HUD and its effect at a spot, as if that slam had just landed. */
   public static void showForTest(int count, Vec3 at) {
      streak = count - 1;
      landed(at, 1.8F, System.currentTimeMillis());
   }

   public static void resetForTest() {
      reset();
   }

   /** Freezes the effect and the HUD at this moment after the slam (seconds); below 0 = real time. */
   public static void freezeForTest(double seconds) {
      StunSlamFx.testSeconds = seconds;
   }
}
