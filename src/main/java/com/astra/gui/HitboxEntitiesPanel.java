package com.astra.gui;

import com.astra.Effects;
import com.astra.HitboxSettings;
import com.astra.MenuTheme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Hitboxes › each entity: a searchable list of every entity type on the left; on the right a preview
 * (the entity — in a world — inside its hitbox, in the chosen colour, thickness and size) and the
 * settings for it: shown, colour, size.
 */
final class HitboxEntitiesPanel extends PanelBase {
   private static final int[] PALETTE = {
      0xFFFFFF, 0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x00AA00, 0x55FFFF, 0x3D9BFF, 0x5555FF, 0xFF55FF, 0xAA00AA, 0xFF8FC7, 0xAAAAAA, 0x000000
   };
   static EntityType<?> selected = EntityType.PLAYER;
   private static String query = "";
   private int scroll;
   private final Glide glide = new Glide();
   private EditBox search;
   private static final Map<EntityType<?>, java.util.Optional<LivingEntity>> MODELS = new HashMap<>();
   private static Object modelsLevel;

   HitboxEntitiesPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      int lw = this.listWidth();
      this.search = this.field(this.x, this.y + 11, lw - 2, "Search entities…", query, 40);
      this.search.setResponder(s -> {
         query = s;
         this.scroll = 0;
         this.glide.jump(0);

      });
   }

   private int listWidth() {
      return Math.max(120, Math.min(170, this.w * 40 / 100));
   }

   private static List<EntityType<?>> types() {
      String q = query.trim().toLowerCase(Locale.ROOT);
      List<EntityType<?>> out = new ArrayList<>();
      for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
         String name = t.getDescription().getString().toLowerCase(Locale.ROOT);
         if (q.isEmpty() || name.contains(q) || HitboxSettings.key(t).contains(q)) {
            out.add(t);
         }
      }

      out.sort((a, b) -> {
         // Players first, then by name.
         if (a == EntityType.PLAYER || b == EntityType.PLAYER) {
            return a == EntityType.PLAYER ? (b == EntityType.PLAYER ? 0 : -1) : 1;
         }

         return a.getDescription().getString().compareToIgnoreCase(b.getDescription().getString());
      });
      return out;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int lw = this.listWidth();
      this.text(ctx, "Each entity · " + HitboxSettings.changed() + " changed", this.x, this.y, MenuTheme.subtext());
      // --- the list ---
      List<EntityType<?>> list = types();
      int top = this.y + 31;
      int rowH = 16;
      int rows = Math.max(1, (this.bottom - top - 18) / rowH);
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, list.size() - rows)));
      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.glide, this.scroll, rowH, top, top + rows * rowH);
      for (int i = drawn / rowH; i <= drawn / rowH + rows && i < list.size(); i++) {
         EntityType<?> t = list.get(i);
         HitboxSettings.Entry e = HitboxSettings.get(t);
         int ry = top + i * rowH - drawn;
         boolean sel = t == selected;
         boolean hover = over(mx, my, this.x, ry, lw, rowH - 1) && this.inList(my);
         roundBox(ctx, this.x, ry, lw, rowH - 1, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 110) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         ItemStack egg = com.astra.compat.Stacks.egg(t);
         if (!egg.isEmpty()) {
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, this.x + 2, ry);
            com.astra.compat.Gui.scale(ctx, 0.9F, 0.9F);
            ctx.renderItem(egg, 0, 0);
            com.astra.compat.Gui.pop(ctx);
         }

         int colour = e.color() >= 0 ? 0xFF000000 | e.color() : 0xFF000000 | (Effects.hitboxColours ? Effects.hitboxColor : 0xFFFFFF);
         ctx.fill(this.x + lw - 12, ry + 4, this.x + lw - 5, ry + 11, e.shown() ? colour : 0x40FFFFFF);
         String name = t.getDescription().getString() + (e.size() != 100 ? "  " + e.size() + "%" : "");
         this.text(ctx, this.fit(name, lw - 36), this.x + 20, ry + 4, e.shown() ? MenuTheme.text() : MenuTheme.subtext());
         this.hit(this.x, ry, lw - 16, rowH - 1, () -> selected = t);
         // The little square: shown / hidden.
         this.hit(this.x + lw - 16, ry, 16, rowH - 1, () -> HitboxSettings.set(t, new HitboxSettings.Entry(!e.shown(), e.color(), e.size())));
      }

      this.endList(ctx);
      // Show / hide everything in the list (what the search found).
      int by = this.bottom - 15;
      this.button(ctx, this.x, by, lw / 2 - 2, 14, "Show all", mx, my, false, () -> list.forEach(t -> {
         HitboxSettings.Entry e = HitboxSettings.get(t);
         HitboxSettings.set(t, new HitboxSettings.Entry(true, e.color(), e.size()));
      }));
      this.button(ctx, this.x + lw / 2 + 2, by, lw / 2 - 2, 14, "Hide all", mx, my, false, () -> list.forEach(t -> {
         HitboxSettings.Entry e = HitboxSettings.get(t);
         HitboxSettings.set(t, new HitboxSettings.Entry(false, e.color(), e.size()));
      }));
      // --- the selected entity ---
      int px = this.x + lw + 10;
      int pw = this.x + this.w - px;
      HitboxSettings.Entry e = HitboxSettings.get(selected);
      this.text(ctx, this.fit(selected.getDescription().getString(), pw), px, this.y, MenuTheme.text());
      // Controls stacked under the preview: shown + reset, size, colour (the palette wraps).
      int sw = 12;
      int perRow = Math.max(1, (pw + 2) / (sw + 2));
      int paletteRows = (PALETTE.length + perRow - 1) / perRow;
      int controls = 18 + 18 + 18 + paletteRows * (sw + 2) + 12;
      int previewBottom = Math.max(this.y + 60, this.bottom - controls);
      this.preview(ctx, selected, e, px, this.y + 12, px + pw, previewBottom);
      int cy = previewBottom + 4;
      this.button(ctx, px, cy, 70, 14, e.shown() ? "✔ Shown" : "✖ Hidden", mx, my, e.shown(), () -> HitboxSettings.set(selected, new HitboxSettings.Entry(!e.shown(), e.color(), e.size())));
      this.button(ctx, px + pw - 46, cy, 46, 14, "Reset", mx, my, false, () -> HitboxSettings.set(selected, HitboxSettings.Entry.DEFAULT));
      // Size
      int sy = cy + 18;
      this.text(ctx, "Size", px, sy + 3, MenuTheme.subtext());
      int sx = px + 40;
      this.button(ctx, sx, sy, 16, 14, "−", mx, my, false, () -> HitboxSettings.set(selected, new HitboxSettings.Entry(e.shown(), e.color(), Math.max(10, e.size() - 10))));
      String pct = e.size() + "%";
      this.textCentered(ctx, pct, sx + 20 + (34 - this.font.width(pct)) / 2, sx + 20 + (34) / 2.0F, sy + 3, MenuTheme.text());
      this.button(ctx, sx + 58, sy, 16, 14, "+", mx, my, false, () -> HitboxSettings.set(selected, new HitboxSettings.Entry(e.shown(), e.color(), Math.min(400, e.size() + 10))));
      // Colour: the general one, or one of the palette.
      int ky = sy + 18;
      this.text(ctx, "Colour", px, ky + 3, MenuTheme.subtext());
      this.button(ctx, px + 40, ky, 52, 14, "General", mx, my, e.color() < 0, () -> HitboxSettings.set(selected, new HitboxSettings.Entry(e.shown(), -1, e.size())));
      int py0 = ky + 18;
      for (int i = 0; i < PALETTE.length; i++) {
         int c = PALETTE[i];
         int x0 = px + i % perRow * (sw + 2);
         int y0 = py0 + i / perRow * (sw + 2);
         boolean on = e.color() == c;
         ctx.fill(x0 - 1, y0 - 1, x0 + sw + 1, y0 + sw + 1, on ? 0xFFFFFFFF : 0x60000000);
         ctx.fill(x0, y0, x0 + sw, y0 + sw, 0xFF000000 | c);
         this.hit(x0, y0, sw, sw, () -> HitboxSettings.set(selected, new HitboxSettings.Entry(e.shown(), c, e.size())));
      }

      String thick = "Line thickness " + Effects.hitboxWidth + "% (Hitboxes page)";
      this.text(ctx, this.fit(thick, pw), px, py0 + paletteRows * (sw + 2) + 2, MenuTheme.subtext());
   }

   /** The entity (in a world) inside its hitbox as F3+B draws it, seen from the front. */
   private void preview(GuiGraphics ctx, EntityType<?> type, HitboxSettings.Entry e, int x0, int y0, int x1, int y1) {
      roundBox(ctx, x0, y0, x1 - x0, y1 - y0, 0x30000000);
      var dims = type.getDimensions();
      float f = e.size() / 100.0F;
      float w = Math.max(0.1F, dims.width());
      float h = Math.max(0.1F, dims.height());
      float scale = Math.min((x1 - x0 - 16) / Math.max(w * f, w), (y1 - y0 - 16) / Math.max(h * f, h));
      scale = Math.max(3.0F, Math.min(60.0F, scale));
      int cx = (x0 + x1) / 2;
      int feet = (y0 + y1) / 2 + Math.round(h * scale / 2.0F);
      LivingEntity model = this.model(type);
      if (model != null) {
         net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(ctx, x0, y0, x1, y1, Math.round(scale), 0.0F, cx, (y0 + y1) / 2.0F, model);
      } else {
         ItemStack egg = com.astra.compat.Stacks.egg(type);
         if (!egg.isEmpty()) {
            ctx.renderItem(egg, cx - 8, feet - Math.round(h * scale / 2.0F) - 8);
         }
      }

      if (!e.shown()) {
         String hidden = "Hidden";
         this.textCentered(ctx, hidden, cx - this.font.width(hidden) / 2, cx, y0 + 4, MenuTheme.subtext());
         return;
      }

      int colour = 0xFF000000 | (e.color() >= 0 ? e.color() : Effects.hitboxColours ? Effects.hitboxColor : 0xFFFFFF);
      int t = Math.max(1, Math.round(Effects.hitboxWidth / 100.0F));
      int bw = Math.round(w * f * scale);
      int bh = Math.round(h * f * scale);
      outline(ctx, cx - bw / 2, feet - bh, cx + bw / 2, feet, t, colour);
      if (Effects.hitboxEye) {
         int eye = feet - Math.round(dims.eyeHeight() * scale);
         int ec = 0xFF000000 | (Effects.hitboxColours ? Effects.eyeColor : 0xFF0000);
         ctx.fill(cx - bw / 2, eye, cx + bw / 2, eye + t, ec);
      }
   }

   private static void outline(GuiGraphics ctx, int x0, int y0, int x1, int y1, int t, int c) {
      ctx.fill(x0, y0, x1, y0 + t, c);
      ctx.fill(x0, y1 - t, x1, y1, c);
      ctx.fill(x0, y0, x0 + t, y1, c);
      ctx.fill(x1 - t, y0, x1, y1, c);
   }

   /** The entity for the preview (only in a world: entities need one). */
   private LivingEntity model(EntityType<?> type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      }

      if (modelsLevel != mc.level) {
         MODELS.clear();
         modelsLevel = mc.level;
      }

      return MODELS.computeIfAbsent(type, t -> {
         if (t == EntityType.PLAYER) {
            return java.util.Optional.ofNullable(mc.player);
         }

         try {
            var made = t.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            if (made != null) {
               // Never in the world, but drawing asks for an id (newer versions throw without one).
               made.setId(-1000 - MODELS.size());
            }

            return made instanceof LivingEntity living ? java.util.Optional.of(living) : java.util.Optional.empty();
         } catch (RuntimeException ex) {
            return java.util.Optional.empty();
         }
      }).orElse(null);
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      if (mx < this.x + this.listWidth()) {
         this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * 3);
         return true;
      }

      return false;
   }
}
