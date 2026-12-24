package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The smaller modules of the Modules page that need code at runtime: zoom, always-sprint, the
 * keystrokes / ping / sprint HUD and the block overlay. Fullbright, time, weather, clean view,
 * death animation and potion glint live in their mixins (they only read Effects).
 */
public final class Modules {
   private static KeyMapping zoomKey;
   private static float zoomNow = 1.0F;
   private static boolean sprintHeld;
   private static final Deque<Long> LEFT = new ArrayDeque<>();
   private static final Deque<Long> RIGHT = new ArrayDeque<>();
   private static boolean leftWas;
   private static boolean rightWas;

   private Modules() {
   }

   public static void register() {
      zoomKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.zoom", 67));
      Freelook.register();
      TimeMoon.register();
      BetterGrass.register();
      TooltipScroll.register();
      PvpHud.register();
      DynamicLights.register();
      LootBeams.register();
      Waypoints.register();
      com.astra.gui.ModuleKeys.register();
   }

   public static KeyMapping zoomKey() {
      return zoomKey;
   }

   private static boolean zoomLatched;
   private static boolean cinematicWas;

   public static String zoomKeyName() {
      return zoomKey == null ? "C" : zoomKey.getTranslatedKeyMessage().getString();
   }

   public static boolean zooming() {
      Minecraft mc = Minecraft.getInstance();
      boolean held = Effects.zoomToggle ? zoomLatched : zoomKey != null && zoomKey.isDown();
      return Effects.zoom && held && mc.screen == null && mc.player != null;
   }

   /** What the field of view is divided by (1 = no zoom), eased in and out when smooth. */
   public static float fovDivisor(float tickDelta) {
      float target = zooming() ? Math.max(1.0F, Effects.zoomFactor) : 1.0F;
      long now = System.nanoTime();
      double dt = zoomLastNs == 0L ? 0.0 : Math.min(0.1, (now - zoomLastNs) / 1.0E9);
      zoomLastNs = now;
      if (!Effects.zoomSmooth) {
         zoomNow = target;
         return zoomNow;
      }

      // Every frame, by real time (not once per 50 ms tick, which looked steppy and laggy): the zoom closes in on its
      // target a fixed share per second, in log steps so it feels even at 2x and at 30x (the mouse wheel steps too).
      double rate = target > zoomNow ? 11.0 : 14.0;
      double k = 1.0 - Math.exp(-rate * dt);
      double ln = Math.log(zoomNow) + (Math.log(target) - Math.log(zoomNow)) * k;
      zoomNow = (float)Math.exp(ln);
      if (Math.abs(target - zoomNow) < 0.002F * target) {
         zoomNow = target;
      }

      return zoomNow;
   }

   private static long zoomLastNs;

   /** The mouse turns slower while zoomed in (the option value is divided by this; 1 = unchanged). */
   public static double mouseDivisor() {
      return Effects.zoom && Effects.zoomSlowMouse && zoomNow > 1.0F ? 1.0 + (zoomNow - 1.0) * 0.7 : 1.0;
   }

   /** Mouse wheel while zooming changes how far (instead of the hotbar slot). */
   public static boolean onScroll(double amount) {
      if (!zooming() || !Effects.zoomScroll || amount == 0) {
         return false;
      }

      Effects.zoomFactor = Math.max(1.5F, Math.min(50.0F, Effects.zoomFactor * (amount > 0 ? 1.25F : 0.8F)));
      return true;
   }

   /** Every client tick. */
   public static void tick(Minecraft mc) {
      while (zoomKey != null && zoomKey.consumeClick()) {
         if (Effects.zoomToggle) {
            zoomLatched = !zoomLatched;
         }
      }

      if (!Effects.zoomToggle) {
         zoomLatched = false;
      }

      // Cinematic camera only while zoomed in (and given back after).
      boolean cine = Effects.zoomCinematic && zooming();
      if (cine != cinematicWas) {
         mc.options.smoothCamera = cine;
         cinematicWas = cine;
      }

      // (the zoom itself is eased every frame in fovDivisor)

      // Always sprint: hold the sprint key for you while you walk forwards.
      if (mc.player != null && mc.screen == null) {
         // Always Sprint (Toggle Sprint Display): the key stays held all the time; sneaking, eating or
         // water stop the sprint like in vanilla and it starts again by itself afterwards.
         boolean want = MiniMods.sprintAlways() && mc.options.keyUp.isDown() || alwaysSprint();
         if (want) {
            if (!mc.options.keySprint.isDown()) {
               // (with "Sprint: Toggle" a press flips the key, so only press while it's up)
               mc.options.keySprint.setDown(true);
            }

            sprintHeld = true;
         } else if (sprintHeld) {
            if (mc.options.toggleSprint().get()) {
               if (mc.options.keySprint.isDown()) {
                  mc.options.keySprint.setDown(true);
               }
            } else {
               mc.options.keySprint.setDown(false);
            }

            sprintHeld = false;
         }
      }
   }

   /** Always Sprint is on (a setting of the Sprint module and of Toggle Sprint Display - the same switch). */
   public static boolean alwaysSprint() {
      return Effects.sprintDisplayAlways;
   }

   // --- HUD --------------------------------------------------------------------------------------

   private static int cps(Deque<Long> clicks, long now) {
      while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
         clicks.pollFirst();
      }

      return clicks.size();
   }

   public static void renderHud(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.currentTimeMillis();
      boolean l = mc.options.keyAttack.isDown();
      boolean r = mc.options.keyUse.isDown();
      if (l && !leftWas) {
         LEFT.addLast(now);
      }

      if (r && !rightWas) {
         RIGHT.addLast(now);
      }

      leftWas = l;
      rightWas = r;
      // Only the last second counts; drop older clicks even when no CPS is shown (they piled up forever).
      while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000L) {
         LEFT.pollFirst();
      }

      while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000L) {
         RIGHT.pollFirst();
      }
      if (Effects.keystrokes) {
         keystrokes(ctx, mc, now);
      }

      if (Effects.crossbowTweaks && mc.player != null) {
         crossbow(ctx, mc);
      }

      if (Effects.guiDurability && mc.player != null) {
         durabilityNumbers(ctx, mc);
      }

      if (Effects.guiEffects && mc.player != null) {
         effectList(ctx, mc);
      }

      infoLines(ctx, mc);
   }

   private static void key(GuiGraphics ctx, Font font, int x, int y, int w, int h, String label, boolean down, String sub) {
      ctx.fill(x, y, x + w, y + h, down ? 0xC0FFFFFF : 0x70000000);
      int col = down ? 0xFF000000 : 0xFFFFFFFF;
      if (sub == null) {
         ctx.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, col, false);
      } else {
         ctx.drawString(font, label, x + (w - font.width(label)) / 2, y + 3, col, false);
         Gui.push(ctx);
         Gui.translate(ctx, x + w / 2.0F, y + 13);
         Gui.scale(ctx, 0.6F, 0.6F);
         ctx.drawString(font, sub, -font.width(sub) / 2, 0, col, false);
         Gui.pop(ctx);
      }
   }

   private static void keystrokes(GuiGraphics ctx, Minecraft mc, long now) {
      Font font = mc.font;
      int s = 22;
      int g = 2;
      int w = s * 3 + g * 2;
      boolean wasd = Effects.keystrokesWasd;
      boolean mouse = Effects.keystrokesMouse;
      boolean space = Effects.keystrokesSpace;
      boolean cps = Effects.keystrokesCps;
      // Only the CPS: one small box.
      String cpsOnly = null;
      int h;
      if (!wasd && !mouse && !space) {
         if (!cps) {
            return;
         }

         cpsOnly = cps(LEFT, now) + " | " + cps(RIGHT, now) + " CPS";
         w = font.width(cpsOnly) + 8;
         h = 13;
      } else {
         h = (wasd ? (s + g) * 2 : 0) + (mouse ? s + g : 0) + (space ? 10 : -g);
      }

      float sc = Effects.keystrokesScale / 100.0F;
      int bw = Math.round(w * sc);
      int bh = Math.round(h * sc);
      boolean right = Effects.keystrokesCorner % 2 == 1;
      boolean bottom = Effects.keystrokesCorner >= 2;
      int dx = right ? ctx.guiWidth() - bw - 4 : 4;
      int dy = bottom ? ctx.guiHeight() - bh - 24 : 4 + (Effects.fpsDisplay && Effects.fpsCorner == Effects.keystrokesCorner ? 16 : 0);
      int[] at = HudLayout.place("keystrokes", ctx, bw, bh, dx, dy);
      Gui.push(ctx);
      Gui.translate(ctx, at[0], at[1]);
      Gui.scale(ctx, sc, sc);
      if (cpsOnly != null) {
         ctx.fill(0, 0, w, h, 0x70000000);
         ctx.drawString(font, cpsOnly, 4, 3, 0xFFFFFFFF, false);
         Gui.pop(ctx);
         return;
      }

      var o = mc.options;
      int y = 0;
      if (wasd) {
         key(ctx, font, s + g, y, s, s, keyName(o.keyUp), o.keyUp.isDown(), null);
         key(ctx, font, 0, y + s + g, s, s, keyName(o.keyLeft), o.keyLeft.isDown(), null);
         key(ctx, font, s + g, y + s + g, s, s, keyName(o.keyDown), o.keyDown.isDown(), null);
         key(ctx, font, (s + g) * 2, y + s + g, s, s, keyName(o.keyRight), o.keyRight.isDown(), null);
         y += (s + g) * 2;
      }

      if (mouse) {
         int half = (w - g) / 2;
         key(ctx, font, 0, y, half, s, "LMB", o.keyAttack.isDown(), cps ? cps(LEFT, now) + " CPS" : null);
         key(ctx, font, half + g, y, half, s, "RMB", o.keyUse.isDown(), cps ? cps(RIGHT, now) + " CPS" : null);
         y += s + g;
      }

      if (space) {
         boolean jump = o.keyJump.isDown();
         ctx.fill(0, y, w, y + 10, jump ? 0xC0FFFFFF : 0x70000000);
         ctx.fill(w / 2 - 12, y + 4, w / 2 + 12, y + 5, jump ? 0xFF000000 : 0xFFFFFFFF);
      }

      Gui.pop(ctx);
   }

   /** What a crossbow is loaded with (an arrow, a firework...), or null. */
   private static net.minecraft.world.item.ItemStack loaded(net.minecraft.world.item.ItemStack bow) {
      if (!bow.is(net.minecraft.world.item.Items.CROSSBOW)) {
         return null;
      }

      net.minecraft.world.item.component.ChargedProjectiles charged = bow.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES);
      return charged == null || charged.isEmpty() ? null : charged.getItems().get(0);
   }

   /** Crossbow Tweaks: the loaded projectile next to the crosshair and on crossbows in the hotbar. */
   private static void crossbow(GuiGraphics ctx, Minecraft mc) {
      var p = mc.player;
      net.minecraft.world.item.ItemStack held = loaded(p.getMainHandItem());
      if (held == null) {
         held = loaded(p.getOffhandItem());
      }

      int cx = ctx.guiWidth() / 2;
      int cy = ctx.guiHeight() / 2;
      if (held != null) {
         Gui.push(ctx);
         Gui.translate(ctx, cx + 6, cy + 6);
         Gui.scale(ctx, 0.75F, 0.75F);
         ctx.renderItem(held, 0, 0);
         Gui.pop(ctx);
      }

      var inv = p.getInventory();
      for (int i = 0; i < 9; i++) {
         net.minecraft.world.item.ItemStack ammo = loaded(inv.getItem(i));
         if (ammo != null) {
            int x = cx - 90 + i * 20 + 1;
            int y = ctx.guiHeight() - 19 - 2;
            Gui.push(ctx);
            Gui.translate(ctx, x, y);
            Gui.scale(ctx, 0.5F, 0.5F);
            ctx.renderItem(ammo, 0, 0);
            Gui.pop(ctx);
         }
      }
   }

   /** GUI Tweaks: durability in % on damageable items in the hotbar. */
   private static void durabilityNumbers(GuiGraphics ctx, Minecraft mc) {
      Font font = mc.font;
      int cx = ctx.guiWidth() / 2;
      var inv = mc.player.getInventory();
      for (int i = 0; i < 9; i++) {
         net.minecraft.world.item.ItemStack s = inv.getItem(i);
         if (s.isEmpty() || !s.isDamageableItem()) {
            continue;
         }

         int left = s.getMaxDamage() - s.getDamageValue();
         int pct = Math.max(0, left * 100 / Math.max(1, s.getMaxDamage()));
         String t = pct + "%";
         int x = cx - 90 + i * 20 + 1;
         int y = ctx.guiHeight() - 19 - 9;
         int col = pct > 50 ? 0xFF55FF7A : pct > 20 ? 0xFFFFE04A : 0xFFFF5555;
         Gui.push(ctx);
         Gui.translate(ctx, x + 8, y);
         Gui.scale(ctx, 0.6F, 0.6F);
         ctx.drawString(font, t, -font.width(t) / 2, 0, col, true);
         Gui.pop(ctx);
      }
   }

   /** GUI Tweaks: your potion effects with the time left, at the left or right edge. */
   private static void effectList(GuiGraphics ctx, Minecraft mc) {
      Font font = mc.font;
      var effects = mc.player.getActiveEffects();
      if (effects.isEmpty()) {
         return;
      }

      int y = ctx.guiHeight() / 2 - effects.size() * 6;
      for (var inst : effects) {
         var type = inst.getEffect().value();
         String lvl = inst.getAmplifier() > 0 ? " " + (inst.getAmplifier() + 1) : "";
         String time;
         if (inst.isInfiniteDuration()) {
            time = "∞";
         } else {
            int secs = inst.getDuration() / 20;
            time = secs / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", secs % 60);
         }

         String line = type.getDisplayName().getString() + lvl + "  " + time;
         int w = font.width(line) + 8;
         int x = Effects.guiEffectsSide == 1 ? ctx.guiWidth() - w - 4 : 4;
         ctx.fill(x, y, x + w, y + 11, 0x60000000);
         ctx.fill(x, y, x + 2, y + 11, 0xFF000000 | type.getColor());
         ctx.drawString(font, line, x + 5, y + 2, 0xFFFFFFFF, true);
         y += 12;
      }
   }

   /** Renders: your first-person hands drawn over in a see-through colour. */
   public static void handChams(PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, int light, net.minecraft.client.model.geom.ModelPart arm) {
      Looks.hand(matrices, queue, light, arm);
   }

   public static int pingColour(int ms) {
      return ms < 80 ? 0x55FF7A : ms < 160 ? 0xFFE04A : 0xFF5555;
   }

   /** Ping module: your own ping behind your name (F5). */
   public static net.minecraft.network.chat.Component ownPing(net.minecraft.network.chat.Component name) {
      Minecraft mc = Minecraft.getInstance();
      PlayerInfo e = mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
      if (e == null || name == null) {
         return name;
      }

      return name.copy().append(net.minecraft.network.chat.Component.literal(" " + e.getLatency() + "ms").setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(pingColour(e.getLatency()))));
   }

   /** Nametags: health and ping behind other players' names. */
   public static net.minecraft.network.chat.Component nametagExtras(net.minecraft.network.chat.Component name, net.minecraft.world.entity.LivingEntity p) {
      if (!Effects.nametagHealth && !Effects.nametagPing || name == null) {
         return name;
      }

      net.minecraft.network.chat.MutableComponent out = name.copy();
      if (Effects.nametagHealth) {
         float hp = p.getHealth() + p.getAbsorptionAmount();
         float k = Math.max(0.0F, Math.min(1.0F, p.getHealth() / Math.max(1.0F, p.getMaxHealth())));
         int col = k > 0.6F ? 0x55FF7A : k > 0.3F ? 0xFFE04A : 0xFF5555;
         out.append(net.minecraft.network.chat.Component.literal(String.format(java.util.Locale.ROOT, " %.1f❤", hp / 2.0F)).setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(col)));
      }

      Minecraft mc = Minecraft.getInstance();
      if (Effects.nametagPing && mc.getConnection() != null) {
         PlayerInfo e = mc.getConnection().getPlayerInfo(p.getUUID());
         if (e != null) {
            int ms = e.getLatency();
            int col = pingColour(ms);
            out.append(net.minecraft.network.chat.Component.literal(" " + ms + "ms").setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(col)));
         }
      }

      return out;
   }

   /** Ambience colours changed: the world's blocks are rebuilt with them. */
   public static void ambienceChanged() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.levelRenderer != null && mc.level != null) {
         mc.levelRenderer.allChanged();
      }
   }

   /** Anti Alt: your name replaced with the fake one in a line of text (styles kept), or the line as is. */
   public static net.minecraft.network.chat.Component antiAltName(net.minecraft.network.chat.Component text) {
      if (!Effects.antiAlt || Effects.antiAltName.isBlank() || text == null) {
         return text;
      }

      String real = Minecraft.getInstance().getUser().getName();
      String fake = Effects.antiAltName.trim();
      if (real == null || real.isEmpty() || !text.getString().contains(real)) {
         return text;
      }

      net.minecraft.network.chat.MutableComponent out = net.minecraft.network.chat.Component.empty();
      text.visit((style, part) -> {
         out.append(net.minecraft.network.chat.Component.literal(part.replace(real, fake)).setStyle(style));
         return java.util.Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
      return out;
   }

   private static String keyName(KeyMapping k) {
      String n = k.getTranslatedKeyMessage().getString();
      return n.length() > 3 ? n.substring(0, 1) : n;
   }

   private static void infoLines(GuiGraphics ctx, Minecraft mc) {
      java.util.List<String> lines = new java.util.ArrayList<>();
      if (Effects.pingDisplay && mc.getConnection() != null && mc.player != null) {
         PlayerInfo e = mc.getConnection().getPlayerInfo(mc.player.getUUID());
         lines.add((e == null ? 0 : e.getLatency()) + " ms");
      }

      if (Effects.sprintHud && mc.player != null) {
         String st = mc.player.isShiftKeyDown() ? "Sneaking" : mc.player.isSprinting() ? "Sprinting" : null;
         if (st != null) {
            lines.add("[" + st + (Effects.sprintAlways && mc.player.isSprinting() ? " (Always)" : "") + "]");
         }
      }

      if (lines.isEmpty()) {
         return;
      }

      Font font = mc.font;
      boolean right = Effects.infoCorner % 2 == 1;
      boolean bottom = Effects.infoCorner >= 2;
      int bw = lines.stream().mapToInt(font::width).max().orElse(0) + 8;
      int bh = lines.size() * 12 - 1;
      int y = bottom ? ctx.guiHeight() - 4 - lines.size() * 12 - 20 : 4 + (Effects.fpsDisplay && Effects.fpsCorner == Effects.infoCorner ? 16 : 0);
      int[] at = HudLayout.place("info", ctx, bw, bh, right ? ctx.guiWidth() - bw - 4 : 4, y);
      boolean moved = HudLayout.moved("info");
      y = at[1];
      for (String line : lines) {
         int w = font.width(line) + 8;
         int x = moved ? at[0] : right ? ctx.guiWidth() - w - 4 : 4;
         ctx.fill(x, y, x + w, y + 11, 0x60000000);
         ctx.drawString(font, line, x + 4, y + 2, 0xFFFFFFFF, true);
         y += 12;
      }
   }

   // --- block overlay ----------------------------------------------------------------------------

   /** Draws the outline + fill of the block you look at; false = vanilla's outline is skipped. */
   public static boolean blockOverlay(WorldRenderContext ctx) {
      if (!MiniMods.blockOverlay()) {
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      HitResult hit = mc.hitResult;
      if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK || mc.level == null) {
         return false;
      }

      BlockPos pos = bh.getBlockPos();
      BlockState state = mc.level.getBlockState(pos);
      var shape = state.getShape(mc.level, pos, CollisionContext.of(mc.getCameraEntity()));
      if (shape.isEmpty()) {
         return false;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      ms.pushPose();
      ms.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
      var boxes = shape.toAabbs();
      int fill = (Math.max(0, Math.min(100, Effects.blockFillOpacity)) * 255 / 100) << 24 | Effects.blockFillColor & 0xFFFFFF;
      int line = 0xFF000000 | Effects.blockOutlineColor;
      float t = 0.0025F * Math.max(0.5F, Effects.blockOutlineWidth);
      // Far away the depth buffer is coarser: lift everything further off the block faces there,
      // else fill and lines fight with the faces and flicker.
      double dist = Math.sqrt(cam.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
      float lift = 0.002F + (float)dist * 0.0007F;
      // Lines solid and on their own: in the translucent pass every quad is re-sorted by distance
      // each frame, so while you moved the fill was sometimes drawn before the lines and hid them
      // (flicker). Solid geometry is drawn first, the see-through fill on top of it.
      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entitySolid(SongPanel.white()), (e, vc) -> flat(() -> drawOverlay(e, vc, boxes, 0, line, t, lift)));
      if (fill >>> 24 != 0) {
         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> flat(() -> drawOverlay(e, vc, boxes, fill, 0, t, lift)));
      }
      ms.popPose();
      return false;
   }

   /** Both sides of every face exactly alike: otherwise front and back fight (flickering stripes)
    * and the world light shifts the colours away from the ones you picked. */
   private static void flat(Runnable draw) {
      Companions.UP_NORMALS = true;
      try {
         draw.run();
      } finally {
         Companions.UP_NORMALS = false;
      }
   }

   /** fill or line 0 = that part isn't drawn. */
   private static void drawOverlay(PoseStack.Pose e, VertexConsumer vc, java.util.List<net.minecraft.world.phys.AABB> boxes, int fill, int line, float t, float lift) {
      {
         Matrix4f m = e.pose();
         for (var b : boxes) {
            float e0 = lift;
            float x0 = (float)b.minX - e0;
            float y0 = (float)b.minY - e0;
            float z0 = (float)b.minZ - e0;
            float x1 = (float)b.maxX + e0;
            float y1 = (float)b.maxY + e0;
            float z1 = (float)b.maxZ + e0;
            if (fill >>> 24 != 0) {
               Companions.box(m, e, vc, new Quaternionf(), x0, y0, z0, x1, y1, z1, fill, Companions.FULL);
            }

            // Lines fully outside the fill (centred one thickness further out), never inside a face.
            if (line != 0) {
               edges(m, e, vc, x0 - t, y0 - t, z0 - t, x1 + t, y1 + t, z1 + t, t, line);
            }
         }
      }
   }

   private static void edges(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float t, int col) {
      float[] xs = {x0, x1};
      float[] ys = {y0, y1};
      float[] zs = {z0, z1};
      Quaternionf none = new Quaternionf();
      for (float y : ys) {
         for (float z : zs) {
            Companions.box(m, e, vc, none, x0 - t, y - t, z - t, x1 + t, y + t, z + t, col, Companions.FULL);
         }
      }

      for (float x : xs) {
         for (float z : zs) {
            Companions.box(m, e, vc, none, x - t, y0 - t, z - t, x + t, y1 + t, z + t, col, Companions.FULL);
         }
      }

      for (float x : xs) {
         for (float y : ys) {
            Companions.box(m, e, vc, none, x - t, y - t, z0 - t, x + t, y + t, z1 + t, col, Companions.FULL);
         }
      }
   }
}
