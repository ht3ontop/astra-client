package com.astra.geo;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The furniture of prop emotes (swing, hammock, campfire, guitar on a stool): GeckoLib models that
 * stand where the player started the emote, turned the way they looked, as long as the emote runs.
 * Client only - everyone with Astra sees them, because the emote itself is shared.
 */
public final class EmoteProps {
   /** A prop and where it stands in front of / beside the player (model pixels; +z = behind, +x = left). */
   public record Spec(String kind, float x, float y, float z, float yaw) {
   }

   public static final Map<String, List<Spec>> BY_EMOTE = Map.ofEntries(
      Map.entry("swing", List.of(new Spec("swing", 0, 0, 0, 0))),
      Map.entry("hammock", List.of(new Spec("hammock", 0, 0, 0, 0))),
      Map.entry("campfire", List.of(new Spec("campfire", 0, 0, 0, 0), new Spec("marshmallow_stick", -4, 16, -3, 0))),
      Map.entry("guitar", List.of(new Spec("stool", 0, 0, 0, 0), new Spec("guitar", -1, 14, -4, 0))),
      Map.entry("kart", List.of(new Spec("kart", 0, 0, 0, 0))),
      Map.entry("plushy", List.of(new Spec("plushy", 0, 13, -5, 0))),
      Map.entry("chair", List.of(new Spec("chair", 0, 0, 0, 0))),
      Map.entry("sakura", List.of(new Spec("sakura_bench", 0, 0, 0, 0), new Spec("sakura_tree", 20, 0, 14, 0))),
      Map.entry("pray", List.of(new Spec("candles", 0, 0, -10, 0))),
      Map.entry("zen", List.of(new Spec("cushion", 0, 0, 0, 0))),
      Map.entry("headbang", List.of(new Spec("speakers", 0, 0, -2, 0))),
      Map.entry("dj", List.of(new Spec("dj_booth", 0, 0, 0, 0)))
   );

   private record Placed(String emote, Vec3 at, float yaw, List<GeoProp> props, List<Spec> specs) {
   }

   private static final Map<UUID, Placed> PLACED = new HashMap<>();
   private static int nextId;

   private EmoteProps() {
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(EmoteProps::render);
   }

   /** Every client tick: props appear when a prop emote starts and go when it ends. */
   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         PLACED.clear();
         return;
      }

      java.util.Set<UUID> seen = new java.util.HashSet<>();
      for (Player p : mc.level.players()) {
         String id = com.astra.Emotes.runningId(p.getUUID());
         List<Spec> specs = id == null ? null : BY_EMOTE.get(id);
         if (specs == null) {
            if (id != null) {
               effects(mc, p, id, null);
            }

            continue;
         }

         seen.add(p.getUUID());
         Placed placed = PLACED.get(p.getUUID());
         effects(mc, p, id, placed);
         if (placed == null || !placed.emote.equals(id)) {
            float yaw = p.yBodyRot;
            Vec3 at = p.position();
            List<GeoProp> props = new ArrayList<>();
            for (Spec s : specs) {
               var type = GeoPets.PROPS.get(s.kind());
               GeoProp prop = type == null ? null : type.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
               if (prop == null) {
                  continue;
               }

               prop.setId(-800000 - nextId++ % 100000);
               place(prop, s, at, yaw);
               prop.setOldPosAndRot();
               props.add(prop);
            }

            placed = new Placed(id, at, yaw, props, new ArrayList<>(specs.subList(0, Math.min(specs.size(), props.size()))));
            PLACED.put(p.getUUID(), placed);
         }

         // the props go along with the player (walking, turning), smoothly from tick to tick
         List<Spec> placedSpecs = placed.specs;
         for (int i = 0; i < placed.props.size(); i++) {
            GeoProp prop = placed.props.get(i);
            prop.setOldPosAndRot();
            if (i < placedSpecs.size()) {
               place(prop, placedSpecs.get(i), p.position(), p.yBodyRot);
            }

            prop.tickCount++;
         }
      }

      PLACED.keySet().retainAll(seen);
   }

   /** A prop at its spot beside the player: local offset (model pixels, -z = in front, +x = left) turned with the yaw. */
   private static void place(GeoProp prop, Spec s, Vec3 at, float yaw) {
      double r = Math.toRadians(yaw);
      double forward = -s.z() / 16.0;
      double side = s.x() / 16.0;
      double wx = forward * -Math.sin(r) + side * Math.cos(r);
      double wz = forward * Math.cos(r) + side * Math.sin(r);
      prop.setPos(at.x + wx, at.y + s.y() / 16.0, at.z + wz);
      prop.setYRot(yaw + s.yaw());
   }

   /** Game test: where the first prop of a player's emote stands now (null = none). */
   public static Vec3 propAtForTest(UUID player) {
      Placed placed = PLACED.get(player);
      return placed == null || placed.props.isEmpty() ? null : placed.props.get(0).position();
   }

   /** Particles that go with an emote (hearts, sparkles, blossoms, exhaust). */
   private static void effects(Minecraft mc, Player p, String id, Placed placed) {
      if (mc.level == null || mc.isPaused()) {
         return;
      }

      var r = mc.level.random;
      int t = p.tickCount;
      double x = p.getX();
      double y = p.getY();
      double z = p.getZ();
      double yaw = Math.toRadians(p.yBodyRot);
      // in front of / behind the player: forward = (-sin, cos)
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      switch (id) {
         case "dj" -> {
            // notes popping out of the speakers on the beat
            if (t % 5 == 0) {
               double side = (r.nextBoolean() ? 1 : -1) * 1.0;
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, x + fx * 0.5 + Math.cos(yaw) * side, y + 1.1 + r.nextDouble() * 0.3, z + fz * 0.5 + Math.sin(yaw) * side, r.nextDouble(), 0, 0);
            }
         }
         case "plushy" -> {
            if (t % 9 == 0) {
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.HEART, x + fx * 0.3 + (r.nextDouble() - 0.5) * 0.5, y + 1.6 + r.nextDouble() * 0.3, z + fz * 0.3 + (r.nextDouble() - 0.5) * 0.5, 0, 0.02, 0);
            }
         }
         case "levitate" -> {
            if (t % 2 == 0) {
               double a = r.nextDouble() * Math.PI * 2;
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, x + Math.cos(a) * 0.9, y + 0.6 + r.nextDouble() * 1.4, z + Math.sin(a) * 0.9, 0, 0.01, 0);
            }
         }
         case "sakura" -> {
            if (t % 3 == 0 && placed != null) {
               // falling blossoms from the tree's crown (tree 20 px to the left, 14 behind)
               double side = 20 / 16.0;
               double back = -14 / 16.0;
               double cx = x + back * fx + side * Math.cos(yaw);
               double cz = z + back * fz + side * Math.sin(yaw);
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES, cx + (r.nextDouble() - 0.5) * 2.4, y + 2.0 + r.nextDouble() * 0.6, cz + (r.nextDouble() - 0.5) * 2.4, 0, 0, 0);
            }
         }
         case "kart" -> {
            if (t % 4 == 0 && placed != null) {
               // exhaust at the back right
               double bx = x - fx * 1.0 + Math.cos(yaw) * -0.3;
               double bz = z - fz * 1.0 + Math.sin(yaw) * -0.3;
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, bx, y + 0.35, bz, -fx * 0.02, 0.01, -fz * 0.02);
            }
         }
         case "animedash" -> {
            if (t % 3 == 0 && p.onGround()) {
               mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, x - fx * 0.4, y + 0.1, z - fz * 0.4, -fx * 0.03, 0.01, -fz * 0.03);
            }
         }
         default -> {
         }
      }
   }

   private static void render(WorldRenderContext ctx) {
      if (PLACED.isEmpty()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      var camera = ctx.worldState().cameraRenderState;
      Vec3 cam = camera.pos;
      PoseStack ms = ctx.matrices();
      var dispatcher = mc.getEntityRenderDispatcher();
      for (Placed placed : PLACED.values()) {
         for (GeoProp prop : placed.props) {
            var state = dispatcher.extractEntity(prop, pt);
            dispatcher.submit(state, camera, state.x - cam.x, state.y - cam.y, state.z - cam.z, ms, ctx.commandQueue());
         }
      }
   }

   /** For the game test: how many props stand around now. */
   public static int countForTest() {
      int n = 0;
      for (Placed p : PLACED.values()) {
         n += p.props.size();
      }

      return n;
   }
}
