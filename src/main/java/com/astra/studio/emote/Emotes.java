package com.astra.studio.emote;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.online.EmoteSync;
import com.astra.studio.ui.Lang;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class Emotes {
   private static final float FADE = 340.0F;
   private static final float OUT = 420.0F;
   private static final float OUT_QUICK = 240.0F;
   private static final double MOVED = 0.35;
   private static final Map<UUID, Emotes.Play> PLAYING = new ConcurrentHashMap<>();
   private static KeyMapping key;
   private static KeyMapping joinKey;
   private static CameraType cameraBefore;
   private static boolean hadWorld;
   private static EmoteMoves.Def wanted;
   private static long wantedUntil;
   private static final double GROUP_NEAR = 24.0;
   private static final long GROUP_SHORT = 8000L;
   private static UUID wantedHost;

   private static float soft(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * x * (x * (x * 6.0F - 15.0F) + 10.0F);
   }

   private Emotes() {
   }

   public static void register(Category category) {
      key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.emotes", Type.KEYSYM, -1, category));
      joinKey = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.emote_join", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
   }

   public static KeyMapping key() {
      return key;
   }

   public static KeyMapping joinKey() {
      return joinKey;
   }

   private static void say(Minecraft mc, String text) {
      mc.player.displayClientMessage(Component.literal(text), true);
   }

   public static boolean joinKeySet() {
      return joinKey != null && !joinKey.isUnbound();
   }

   public static void joinNearest() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null && AccessControl.isAllowed()) {
         List<Emotes.Host> hs = hosts();
         if (!hs.isEmpty()) {
            join(hs.get(0).id());
         } else {
            long now = Util.getMillis();
            Player best = null;
            Emotes.Play bestPlay = null;

            for (Entry<UUID, Emotes.Play> e : PLAYING.entrySet()) {
               Emotes.Play p = e.getValue();
               if (p.end <= 0L && !e.getKey().equals(mc.player.getUUID()) && (p.def.loop() || now - p.shown <= 8000L)) {
                  Player who = mc.level.getPlayerByUUID(e.getKey());
                  if (who != null
                     && !who.isInvisible()
                     && !(who.distanceToSqr(mc.player) > 576.0)
                     && (best == null || who.distanceToSqr(mc.player) < best.distanceToSqr(mc.player))) {
                     best = who;
                     bestPlay = p;
                  }
               }
            }

            if (best == null) {
               say(mc, Lang.t("Nobody near you is dancing.", "Gerade tanzt niemand in deiner Nähe."));
            } else {
               EmoteMoves.Def d = bestPlay.def;
               if (!allowed(d) || !groupable(d)) {
                  say(
                     mc,
                     d.premium()
                        ? Lang.t("You get this emote with VIP or Premium.", "Dieses Emote gibt es mit VIP oder Premium.")
                        : Lang.t("You get this dance with a role like VIP or Media.", "Diesen Tanz gibt es mit einer Rolle wie VIP oder Media.")
                  );
               } else if (calm(mc.player) && mc.player.onGround() && !(mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025)) {
                  wanted = null;
                  wantedHost = null;
                  start(mc.player.getUUID(), d, d.loop() ? bestPlay.start : now);
                  front(mc);
                  EmoteSync.mine(d.id(), false, null);
                  EmoteSync.tick(mc);
               } else {
                  play(d);
               }
            }
         }
      }
   }

   public static boolean allowed(EmoteMoves.Def d) {
      return d.premium() ? DiscordLink.has(32) : !d.media() || DiscordLink.has(8);
   }

   public static List<EmoteMoves.Def> mine() {
      List<EmoteMoves.Def> out = new ArrayList<>();

      for (EmoteMoves.Def d : EmoteMoves.SHOWN) {
         if (allowed(d)) {
            out.add(d);
         }
      }

      return out;
   }

   public static EmoteMoves.Def playing() {
      LocalPlayer me = Minecraft.getInstance().player;
      Emotes.Play p = me == null ? null : PLAYING.get(me.getUUID());
      return p != null && p.end <= 0L ? p.def : null;
   }

   public static boolean grouping() {
      return ModConfig.get().groupEmotes && DiscordLink.has(16);
   }

   private static boolean groupable(EmoteMoves.Def d) {
      return !d.id().startsWith("rps_") && !d.id().startsWith("dice") && !d.id().startsWith("coin");
   }

   public static List<Emotes.Host> hosts() {
      Minecraft mc = Minecraft.getInstance();
      if (!PLAYING.isEmpty() && mc.player != null && mc.level != null) {
         long now = Util.getMillis();
         List<Emotes.Host> out = new ArrayList<>();

         for (Entry<UUID, Emotes.Play> e : PLAYING.entrySet()) {
            Emotes.Play p = e.getValue();
            if (p.group && p.end <= 0L && !e.getKey().equals(mc.player.getUUID()) && (p.def.loop() || now - p.shown <= 8000L)) {
               Player who = mc.level.getPlayerByUUID(e.getKey());
               if (who != null && !who.isInvisible() && !(who.distanceToSqr(mc.player) > 576.0)) {
                  out.add(new Emotes.Host(e.getKey(), who.getScoreboardName(), p.def, p.shown));
               }
            }
         }

         out.sort(Comparator.comparingDouble(h -> mc.level.getPlayerByUUID(h.id).distanceToSqr(mc.player)));
         return out;
      } else {
         return List.of();
      }
   }

   public static UUID joined() {
      LocalPlayer me = Minecraft.getInstance().player;
      Emotes.Play p = me == null ? null : PLAYING.get(me.getUUID());
      return p != null && p.end <= 0L ? p.host : null;
   }

   public static void join(UUID host) {
      Minecraft mc = Minecraft.getInstance();
      Emotes.Play h = PLAYING.get(host);
      if (h != null && h.group && h.end <= 0L && mc.player != null && AccessControl.isAllowed()) {
         if (calm(mc.player) && mc.player.onGround() && !(mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025)) {
            wanted = null;
            wantedHost = null;
            start(mc.player.getUUID(), h.def, h.def.loop() ? h.start : Util.getMillis());
            PLAYING.get(mc.player.getUUID()).host = host;
            front(mc);
            EmoteSync.mine(h.def.id(), false, host);
            EmoteSync.tick(mc);
         } else {
            wantedHost = host;
            wantedUntil = Util.getMillis() + 1500L;
         }
      }
   }

   private static void front(Minecraft mc) {
      if (cameraBefore == null && mc.options.getCameraType().isFirstPerson()) {
         cameraBefore = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }
   }

   public static void play(EmoteMoves.Def d) {
      Minecraft mc = Minecraft.getInstance();
      d = EmoteGames.roll(d);
      if (d != null && mc.player != null && AccessControl.isAllowed() && allowed(d)) {
         if (calm(mc.player) && mc.player.onGround() && !(mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025)) {
            wanted = null;
            wantedHost = null;
            start(mc.player.getUUID(), d, Util.getMillis());
            boolean group = grouping() && groupable(d);
            PLAYING.get(mc.player.getUUID()).group = group;
            front(mc);
            EmoteSync.mine(d.id(), group, null);
            EmoteSync.tick(mc);
         } else {
            if (wanted != d) {
               wantedUntil = Util.getMillis() + 1500L;
            }

            wanted = d;
         }
      }
   }

   public static void stop() {
      stop(false);
   }

   private static void stop(boolean quick) {
      LocalPlayer me = Minecraft.getInstance().player;
      Emotes.Play p = me == null ? null : PLAYING.get(me.getUUID());
      if (p != null && p.end == 0L) {
         p.end(Util.getMillis(), quick);
         if (p.def.loop() || (float)(p.end - p.start) < p.def.seconds() * 1000.0F - 100.0F) {
            EmoteSync.mine("", false, null);
            EmoteSync.tick(Minecraft.getInstance());
         }
      }

      cameraBack();
   }

   private static void cameraBack() {
      if (cameraBefore != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            mc.options.setCameraType(cameraBefore);
         }

         cameraBefore = null;
      }
   }

   private static boolean calm(LivingEntity e) {
      return e.isAlive()
         && !e.isPassenger()
         && !e.isSleeping()
         && !e.isFallFlying()
         && !e.isSwimming()
         && !e.isInWater()
         && !e.isAutoSpinAttack()
         && !e.isCrouching()
         && !swings(e)
         && !e.isUsingItem()
         && e.hurtTime == 0
         && !e.isSpectator();
   }

   static boolean swings(LivingEntity e) {
      return e.swinging;
   }

   public static void remote(UUID id, String emote, long age, boolean group, UUID host) {
      EmoteMoves.Def d = EmoteMoves.byId(emote);
      Emotes.Play p = PLAYING.get(id);
      long now = Util.getMillis();
      if (d == null) {
         if (p != null && p.end == 0L) {
            p.end(now, false);
         }
      } else if (d.loop() || age <= 8000L) {
         Emotes.Play h = host == null ? null : PLAYING.get(host);
         start(id, d, d.loop() ? (h != null && h.def == d && h.end == 0L ? h.start : now - age) : now);
         Emotes.Play q = PLAYING.get(id);
         q.group = group;
         q.host = host;
         if (group && d.loop()) {
            for (Entry<UUID, Emotes.Play> e : PLAYING.entrySet()) {
               Emotes.Play o = e.getValue();
               if (id.equals(o.host) && o.def == d && o.end <= 0L && o.start != q.start) {
                  Emotes.Play moved = new Emotes.Play(d, q.start, o.shown, o.before);
                  moved.host = id;
                  PLAYING.put(e.getKey(), moved);
               }
            }
         }
      }
   }

   private static void start(UUID id, EmoteMoves.Def d, long start) {
      long now = Util.getMillis();
      Emotes.Play old = PLAYING.get(id);
      PLAYING.put(id, new Emotes.Play(d, start, now, before(old, now)));
      EmoteGames.started(id, d);
   }

   private static Emotes.Play before(Emotes.Play old, long now) {
      if (old != null && !old.over(now)) {
         Emotes.Play b = new Emotes.Play(old.def, old.start, old.shown, old.before != null && (float)(now - old.shown) < 340.0F ? old.before : null);
         b.end = old.end;
         b.out = old.out;
         return b;
      } else {
         return null;
      }
   }

   static void again(UUID id) {
      Emotes.Play p = PLAYING.get(id);
      if (p != null && p.end <= 0L && p.def.id().startsWith("rps_")) {
         long now = Util.getMillis();
         PLAYING.put(id, new Emotes.Play(p.def, now, now, before(p, now)));
      }
   }

   static void each(Emotes.Visitor v) {
      long now = Util.getMillis();

      for (Entry<UUID, Emotes.Play> e : PLAYING.entrySet()) {
         Emotes.Play p = e.getValue();
         float in = p.in(now);
         float left = p.left(now);
         Emotes.Play b = p.before;
         if (b != null && b.def != p.def && in < 1.0F) {
            v.see(e.getKey(), b.def, (float)(now - b.start) / 1000.0F, (1.0F - in) * left * b.in(now) * b.left(now));
         }

         if (in * left > 0.0F) {
            v.see(e.getKey(), p.def, (float)(now - p.start) / 1000.0F, in * left);
         }
      }
   }

   static boolean active(UUID id) {
      Emotes.Play p = PLAYING.get(id);
      return p != null && p.end == 0L;
   }

   public static boolean anyone() {
      return !PLAYING.isEmpty();
   }

   public static void tick(Minecraft mc) {
      if (mc.level != null && mc.player != null) {
         hadWorld = true;

         while (key != null && com.astra.KeyCombo.consumeClick(key)) {
            if (mc.screen == null && AccessControl.isAllowed() && mc.player.isAlive() && !mc.player.isSpectator()) {
               mc.setScreen(new EmoteScreen());
            }
         }

         while (joinKey != null && com.astra.KeyCombo.consumeClick(joinKey)) {
            if (mc.screen == null && mc.player.isAlive() && !mc.player.isSpectator()) {
               joinNearest();
            }
         }

         long now = Util.getMillis();
         if (wanted != null) {
            if (now <= wantedUntil && !moving(mc)) {
               play(wanted);
            } else {
               wanted = null;
            }
         }

         if (wantedHost != null) {
            if (now <= wantedUntil && !moving(mc)) {
               join(wantedHost);
            } else {
               wantedHost = null;
            }
         }

         if (!PLAYING.isEmpty()) {
            for (Entry<UUID, Emotes.Play> e : PLAYING.entrySet()) {
               Emotes.Play p = e.getValue();
               boolean me = e.getKey().equals(mc.player.getUUID());
               if (p.over(now)) {
                  PLAYING.remove(e.getKey(), p);
               } else if (p.end <= 0L) {
                  Player who = mc.level.getPlayerByUUID(e.getKey());
                  boolean done = !p.def.loop() && (float)(now - p.start) > p.def.seconds() * 1000.0F;
                  if (me && p.host != null && p.def.loop()) {
                     Emotes.Play h = PLAYING.get(p.host);
                     if (h == null || h.end > 0L || h.def != p.def) {
                        done = true;
                     }
                  }

                  if (who != null && !done) {
                     if (!p.placed) {
                        p.x = who.getX();
                        p.y = who.getY();
                        p.z = who.getZ();
                        p.placed = true;
                     }

                     double dx = who.getX() - p.x;
                     double dz = who.getZ() - p.z;
                     done = !calm(who) || dx * dx + dz * dz > 0.12249999999999998 || Math.abs(who.getY() - p.y) > 0.6 || me && moving(mc);
                  }

                  if (done) {
                     boolean quick = p.def.loop() || (float)(now - p.start) <= p.def.seconds() * 1000.0F;
                     if (me) {
                        stop(quick);
                     } else {
                        p.end(now, quick);
                     }
                  }
               }
            }

            if (playing() == null) {
               cameraBack();
            }
         }
      } else {
         if (hadWorld) {
            PLAYING.clear();
            cameraBack();
            hadWorld = false;
         }
      }
   }

   private static boolean moving(Minecraft mc) {
      return mc.options.keyUp.isDown()
         || mc.options.keyDown.isDown()
         || mc.options.keyLeft.isDown()
         || mc.options.keyRight.isDown()
         || mc.options.keyJump.isDown()
         || mc.options.keyShift.isDown()
         || mc.options.keyAttack.isDown()
         || mc.options.keyUse.isDown();
   }

   public static Pose.Shot shot(LivingEntity e, float tickDelta) {
      if ((!PLAYING.isEmpty() || Seat.anyone()) && e instanceof Player && AccessControl.isAllowed()) {
         Emotes.Play p = PLAYING.get(e.getUUID());
         long now = Util.getMillis();
         float yaw = Mth.wrapDegrees(
            Mth.rotLerp(tickDelta, e.yHeadRotO, e.yHeadRot) - Mth.rotLerp(tickDelta, e.yBodyRotO, e.yBodyRot)
         );
         float pitch = Mth.lerp(tickDelta, e.xRotO, e.getXRot());
         Pose.Shot under = Seat.shot(e, tickDelta, yaw, pitch);
         return p == null ? under : blend(p, now, Long.MAX_VALUE, yaw, pitch, 1.0F, under);
      } else {
         return null;
      }
   }

   private static Pose.Shot blend(Emotes.Play p, long now, long next, float yaw, float pitch, float share, Pose.Shot under) {
      float cover = share * p.left(now);
      float w = cover * p.in(now);
      boolean two = p.before != null && (float)(now - p.shown) < 340.0F;
      if (two && cover > 0.0F && w < 1.0F) {
         under = blend(p.before, now, p.shown, yaw, pitch, (cover - w) / (1.0F - w), under);
      }

      if (w <= 0.0F) {
         return under;
      } else {
         Pose.Shot s = shot(p.def, (float)(now - p.start) / 1000.0F, yaw, pitch, w, under);
         if (w < 1.0F || next != Long.MAX_VALUE) {
            long since = since(p, next);
            Pose.Shot from = null;
            if (p.before != null && since == p.shown) {
               from = at(p.before, since);
               from.way(null, at(p.before, since(p.before, p.shown)));
            }

            s.way(from, at(p, since));
         }

         return s;
      }
   }

   private static long since(Emotes.Play p, long next) {
      if (p.end > 0L && (float)(p.end - p.shown) >= 340.0F) {
         return p.end;
      } else {
         return next != Long.MAX_VALUE && (float)(next - p.shown) >= 340.0F ? next : p.shown;
      }
   }

   private static Pose.Shot at(Emotes.Play p, long at) {
      return shot(p.def, (float)(at - p.start) / 1000.0F, 0.0F, 0.0F, 1.0F, null);
   }

   static Pose.Shot shot(EmoteMoves.Def d, float t, float yaw, float pitch, float w, Pose.Shot under) {
      Pose pose = new Pose();
      d.move().pose(pose, t);
      pose.look = pose.look + Math.max(-60.0F, Math.min(60.0F, yaw)) * d.follow();
      pose.nod = pose.nod + pitch * d.follow();
      return new Pose.Shot(pose, w, d.nameDrop(), under);
   }

   public static Pose.Shot preview(String id, float time) {
      EmoteMoves.Def d = EmoteMoves.byId(id);
      if (d == null) {
         return null;
      } else if (d.loop()) {
         return shot(d, time, 0.0F, 0.0F, 1.0F, null);
      } else {
         float round = d.seconds() + 0.8F;
         float t = time % round;
         return shot(d, t, 0.0F, 0.0F, previewWeight(d, t), null);
      }
   }

   static float previewWeight(EmoteMoves.Def d, float t) {
      return soft(Math.min(t * 1000.0F / 340.0F, (d.seconds() + 0.42F - t) * 1000.0F / 420.0F));
   }

   public static void forTest(UUID id, String emote, float t) {
      EmoteMoves.Def d = EmoteMoves.byId(emote);
      if (d == null) {
         PLAYING.remove(id);
      } else {
         PLAYING.put(id, new Emotes.Play(d, Util.getMillis() - (long)(t * 1000.0F), Util.getMillis() - (long)(t * 1000.0F), null));
      }
   }

   public static void groupForTest(UUID id, String emote, UUID host) {
      remote(id, emote, 0L, host == null, host);
   }

   public static String stateForTest(UUID id) {
      Emotes.Play p = PLAYING.get(id);
      return p == null ? "-" : p.def.id() + (p.end > 0L ? " (Ende)" : "");
   }

   public record Host(UUID id, String name, EmoteMoves.Def emote, long start) {
   }

   private static final class Play {
      final EmoteMoves.Def def;
      final long start;
      final long shown;
      long end;
      float out = 420.0F;
      final Emotes.Play before;
      double x;
      double y;
      double z;
      boolean placed;
      boolean group;
      UUID host;

      Play(EmoteMoves.Def def, long start, long now, Emotes.Play before) {
         this.def = def;
         this.start = start;
         this.shown = now;
         this.before = before;
      }

      boolean over(long now) {
         return this.end > 0L && (float)(now - this.end) > this.out;
      }

      void end(long now, boolean quick) {
         this.end = now;
         this.out = quick ? 240.0F : 420.0F;
      }

      float in(long now) {
         return Emotes.soft((float)(now - this.shown) / 340.0F);
      }

      float left(long now) {
         return this.end > 0L ? 1.0F - Emotes.soft((float)(now - this.end) / this.out) : 1.0F;
      }
   }

   @FunctionalInterface
   interface Visitor {
      void see(UUID var1, EmoteMoves.Def var2, float var3, float var4);
   }
}
