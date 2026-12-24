package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Waypoints, per server (or singleplayer world) and dimension: a light beam in the world and a
 * marker with name and distance on the HUD. A key (J) adds one where you stand; dying adds "Death".
 * Saved in config/astra/waypoints.json.
 */
public final class Waypoints {
   public static final class Point {
      public String name;
      public final int x;
      public final int y;
      public final int z;
      public final String world;
      public final String dim;
      public int color;
      public boolean shown = true;

      Point(String name, int x, int y, int z, String world, String dim, int color) {
         this.name = name;
         this.x = x;
         this.y = y;
         this.z = z;
         this.world = world;
         this.dim = dim;
         this.color = color;
      }
   }

   private static final int[] COLOURS = {0x55FFFF, 0xFF5555, 0x55FF55, 0xFFD25C, 0xC77DFF, 0xFF9F43, 0xFFFFFF};
   private static final List<Point> ALL = new ArrayList<>();
   private static boolean loaded;
   private static KeyMapping addKey;
   /** The game's field of view last frame (zoom included), for placing markers on the HUD. */
   public static volatile float fov = 70.0F;
   private static boolean deathMarked;

   private Waypoints() {
   }

   public static void register() {
      addKey = KeyBindingHelper.registerKeyBinding(com.astra.compat.Gui.keyBinding("key.astra.waypoint", -1));
      com.astra.SafeTick.afterEntities(Waypoints::renderWorld);
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("waypoints.json");
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            for (JsonElement el : JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonArray()) {
               JsonObject o = el.getAsJsonObject();
               Point p = new Point(o.get("name").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt(),
                  o.get("world").getAsString(), o.get("dim").getAsString(), o.get("color").getAsInt());
               p.shown = !o.has("shown") || o.get("shown").getAsBoolean();
               ALL.add(p);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read waypoints.json: {}", e.toString());
      }
   }

   public static void save() {
      JsonArray a = new JsonArray();
      for (Point p : ALL) {
         JsonObject o = new JsonObject();
         o.addProperty("name", p.name);
         o.addProperty("x", p.x);
         o.addProperty("y", p.y);
         o.addProperty("z", p.z);
         o.addProperty("world", p.world);
         o.addProperty("dim", p.dim);
         o.addProperty("color", p.color);
         o.addProperty("shown", p.shown);
         a.add(o);
      }

      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), a.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save waypoints.json: {}", e.toString());
      }
   }

   /** Which server or singleplayer world you're in ("" = none). */
   public static String world() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return "";
      }

      if (mc.getSingleplayerServer() != null) {
         return "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName();
      }

      return mc.getCurrentServer() == null ? "?" : mc.getCurrentServer().ip.toLowerCase();
   }

   public static String dim() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level == null ? "" : mc.level.dimension().identifier().toString();
   }

   /** Waypoints of this world and dimension. */
   public static List<Point> here() {
      load();
      String w = world();
      String d = dim();
      return ALL.stream().filter(p -> p.world.equals(w) && p.dim.equals(d)).toList();
   }

   /** Every waypoint of this world (all dimensions), for the list. */
   public static List<Point> inWorld() {
      load();
      String w = world();
      return ALL.stream().filter(p -> p.world.equals(w)).toList();
   }

   public static Point add(String name) {
      load();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      }

      int n = (int)ALL.stream().filter(p -> p.world.equals(world())).count();
      Point p = new Point(name == null || name.isBlank() ? "Waypoint " + (n + 1) : name,
         (int)Math.floor(mc.player.getX()), (int)Math.floor(mc.player.getY()), (int)Math.floor(mc.player.getZ()),
         world(), dim(), COLOURS[n % COLOURS.length]);
      ALL.add(p);
      save();
      return p;
   }

   public static void remove(Point p) {
      ALL.remove(p);
      save();
   }

   public static void cycleColour(Point p) {
      int i = 0;
      for (int k = 0; k < COLOURS.length; k++) {
         if (COLOURS[k] == p.color) {
            i = k;
         }
      }

      p.color = COLOURS[(i + 1) % COLOURS.length];
      save();
   }

   public static void tick(Minecraft mc) {
      if (addKey != null) {
         while (com.astra.KeyCombo.consumeClick(addKey)) {
            if (Effects.waypoints) {
               Point p = add(null);
               if (p != null) {
                  Social.toast("Waypoint added", p.name + "  ·  " + p.x + " " + p.y + " " + p.z);
               }
            }
         }
      }

      // A "Death" waypoint where you died (the old one is replaced).
      boolean dead = mc.player != null && mc.player.isDeadOrDying();
      if (dead && !deathMarked && Effects.waypoints && Effects.waypointDeath) {
         load();
         ALL.removeIf(p -> p.name.equals("Death") && p.world.equals(world()));
         Point p = add("Death");
         if (p != null) {
            p.color = 0xFF5555;
            save();
         }
      }

      deathMarked = dead;
   }

   // --- drawing -----------------------------------------------------------------------------------

   private static void renderWorld(WorldRenderContext ctx) {
      if (!Effects.waypoints || !Effects.waypointBeams) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      for (Point p : here()) {
         if (!p.shown) {
            continue;
         }

         ms.pushPose();
         ms.translate(p.x + 0.5 - cam.x, p.y - cam.y, p.z + 0.5 - cam.z);
         int col = 0x66000000 | p.color & 0xFFFFFF;
         int core = 0xB0000000 | p.color & 0xFFFFFF;
         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> {
            Companions.box(e.pose(), e, vc, new Quaternionf(), -0.2F, 0.0F, -0.2F, 0.2F, 256.0F, 0.2F, col, Companions.FULL);
            Companions.box(e.pose(), e, vc, new Quaternionf(), -0.06F, 0.0F, -0.06F, 0.06F, 256.0F, 0.06F, core, Companions.FULL);
         });
         ms.popPose();
      }
   }

   /** Markers on the HUD: name and distance where the waypoint is on screen. */
   public static void renderHud(GuiGraphics ctx, float tickDelta) {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.waypoints || mc.player == null) {
         return;
      }

      var camera = mc.gameRenderer.getMainCamera();
      Vec3 eye = mc.player.getEyePosition(tickDelta);
      double yaw = Math.toRadians(camera.yRot());
      double pitch = Math.toRadians(camera.xRot());
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();
      double focal = sh / 2.0 / Math.tan(Math.toRadians(fov) / 2.0);
      var font = mc.font;
      for (Point p : here()) {
         if (!p.shown) {
            continue;
         }

         double dx = p.x + 0.5 - eye.x;
         double dy = p.y + 1.0 - eye.y;
         double dz = p.z + 0.5 - eye.z;
         // Into camera space: turn by yaw, then by pitch (Minecraft: yaw 0 looks to +z).
         double rx = dx * Math.cos(yaw) + dz * Math.sin(yaw);
         double rz = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
         double fz = rz * Math.cos(pitch) - dy * Math.sin(pitch);
         double fy = rz * Math.sin(pitch) + dy * Math.cos(pitch);
         if (fz < 0.1) {
            continue;
         }

         int x = (int)Math.round(sw / 2.0 - rx / fz * focal);
         int y = (int)Math.round(sh / 2.0 - fy / fz * focal);
         if (x < -50 || x > sw + 50 || y < -20 || y > sh + 20) {
            continue;
         }

         int dist = (int)Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
         String label = p.name + "  " + dist + "m";
         int w = font.width(label) + 6;
         ctx.fill(x - 3, y - 3, x + 3, y + 3, 0xFF000000 | p.color);
         ctx.fill(x - w / 2, y - 16, x + w / 2, y - 5, 0x90000000);
         ctx.drawString(font, label, x - w / 2 + 3, y - 14, 0xFF000000 | p.color, false);
      }
   }
}
