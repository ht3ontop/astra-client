package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.Waypoints;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/** Waypoints: switches, add one here, and the list of this world's waypoints (show, colour, delete). */
final class WaypointsPanel extends PanelBase {
   private static String name = "";
   private EditBox field;
   private int scroll;
   private final Glide glide = new Glide();

   WaypointsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      this.field = this.field(this.x, this.y + 66, Math.min(180, this.w - 120), "Name (optional)", name, 32);
      this.field.setResponder(s -> name = s);
   }

   private void toggle(GuiGraphics ctx, int y, String label, boolean on, int mx, int my, Runnable flip) {
      this.text(ctx, label, this.x, y + 4, MenuTheme.text());
      this.button(ctx, this.x + this.w - 50, y, 50, 16, on ? "ON" : "OFF", mx, my, on, () -> {
         flip.run();
         Effects.save();
      });
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.toggle(ctx, this.y, "Waypoints (bind Add waypoint in Controls to add one where you stand)", Effects.waypoints, mx, my, () -> Effects.waypoints = !Effects.waypoints);
      this.toggle(ctx, this.y + 20, "Light beams in the world", Effects.waypointBeams, mx, my, () -> Effects.waypointBeams = !Effects.waypointBeams);
      this.toggle(ctx, this.y + 40, "\"Death\" waypoint where you die", Effects.waypointDeath, mx, my, () -> Effects.waypointDeath = !Effects.waypointDeath);
      boolean inWorld = net.minecraft.client.Minecraft.getInstance().player != null;
      this.button(ctx, this.x + Math.min(180, this.w - 120) + 6, this.y + 65, 110, 16, "+ Add here", mx, my, true, () -> {
         if (Waypoints.add(name) != null) {
            name = "";
            this.field.setValue("");
         }
      });
      if (!inWorld) {
         this.text(ctx, "Join a world to see and add its waypoints", this.x, this.y + 92, MenuTheme.subtext());
         return;
      }

      List<Waypoints.Point> list = Waypoints.inWorld();
      if (list.isEmpty()) {
         this.text(ctx, "No waypoints in this world yet", this.x, this.y + 92, MenuTheme.subtext());
         return;
      }

      int top = this.y + 90;
      int rows = Math.max(1, (this.bottom - top) / 20);
      this.scroll = Math.max(0, Math.min(this.scroll, list.size() - rows));
      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.glide, this.scroll, 20, top, top + rows * 20);
      for (int i = Math.max(0, drawn / 20); i < list.size(); i++) {
         int y = top + i * 20 - drawn;
         if (y >= top + rows * 20) {
            break;
         }

         Waypoints.Point p = list.get(i);
         roundBox(ctx, this.x, y, this.w, 18, MenuTheme.card());
         ctx.fill(this.x + 4, y + 5, this.x + 12, y + 13, 0xFF000000 | p.color);
         this.hit(this.x + 2, y + 2, 12, 14, () -> Waypoints.cycleColour(p));
         String dim = p.dim.substring(p.dim.indexOf(':') + 1).replace("the_", "");
         this.text(ctx, this.fit(p.name + "   " + p.x + " " + p.y + " " + p.z + "   " + dim, this.w - 140), this.x + 18, y + 5, p.shown ? MenuTheme.text() : MenuTheme.subtext());
         this.button(ctx, this.x + this.w - 118, y + 1, 56, 16, p.shown ? "Shown" : "Hidden", mx, my, p.shown, () -> {
            p.shown = !p.shown;
            Waypoints.save();
         });
         this.button(ctx, this.x + this.w - 58, y + 1, 56, 16, "Delete", mx, my, false, () -> Waypoints.remove(p));
      }

      this.endList(ctx);
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
