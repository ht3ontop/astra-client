package com.astra.gui;

import com.astra.gui.lab.Design;
import com.astra.gui.lab.Lab;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Text fields inside Astra's own screens that type in the new font while the look is Glass or Graphite (see
 * EditBoxLabMixin). A field is only drawn this way when it was marked here, so vanilla and other mods keep theirs.
 */
public final class LabFields {
   private static final Set<EditBox> MARKED = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
   private static final float SIZE = 7.5F;

   private LabFields() {
   }

   /** Marks a field of an Astra screen; returns it. */
   public static EditBox mark(EditBox f) {
      MARKED.add(f);
      return f;
   }

   public static boolean active(EditBox f) {
      return Lab.on() && !Lab.drawing() && (!f.isBordered() && MARKED.contains(f) || f.isBordered() && astraScreen());
   }

   /** The screen on top is one of Astra's own (not the studio screens, which have their own style). */
   static boolean astraScreen() {
      net.minecraft.client.gui.screens.Screen s = net.minecraft.client.Minecraft.getInstance().screen;
      if (s == null) {
         return false;
      }

      String n = s.getClass().getName();
      return n.startsWith("com.astra.") && !n.startsWith("com.astra.studio.");
   }

   public static boolean activeButton(net.minecraft.client.gui.components.AbstractButton b) {
      Class<?> c = b.getClass();
      return (c == net.minecraft.client.gui.components.Button.class || c == net.minecraft.client.gui.components.Button.Plain.class)
         && Lab.on() && !Lab.drawing() && astraScreen();
   }

   private static final Set<String> PRIMARY = Set.of("done", "save", "apply", "ok", "confirm", "create", "add", "send", "upload", "start", "join");

   public static void renderButton(net.minecraft.client.gui.components.AbstractButton b, GuiGraphics ctx, int mx, int my) {
      if (!b.visible) {
         return;
      }

      String raw = b.getMessage().getString();
      String label = PanelBase.labText(raw);
      com.astra.gui.lab.Icon icon = null;
      String strip = raw.strip();
      if (!strip.isEmpty() && strip.length() <= 2 && strip.charAt(0) > 0x2000) {
         icon = PanelBase.labGlyph(strip);
         if (icon != null) {
            label = "";
         }
      }

      boolean primary = b.active && PRIMARY.contains(label.toLowerCase(java.util.Locale.ROOT));
      Lab.begin(ctx);
      if (!b.active) {
         Lab.alpha(0.45F);
      }

      float size = Math.min(8.5F, b.getHeight() * 0.42F);
      label = Lab.fit(Lab.SEMIBOLD, size, label, b.getWidth() - 8);
      LabUi.button("vb:" + System.identityHashCode(b), label, icon, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.active ? mx : -1, b.active ? my : -1, primary);
      Lab.end();
      if (icon == null && label.isEmpty() && !strip.isEmpty()) {
         ctx.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font, strip, b.getX() + b.getWidth() / 2, b.getY() + (b.getHeight() - 8) / 2, -1);
      }
   }

   public static void render(EditBox f, GuiGraphics ctx, String value, int displayPos, int cursorPos, int highlightPos, long focusedTime, int tx, int ty,
                             Component hint, String suggestion, boolean editable) {
      if (!f.isVisible()) {
         return;
      }

      Design d = Lab.d();
      float room = f.getWidth() - (f.isBordered() ? 8 : 0);
      if (f.isBordered()) {
         Lab.begin(ctx);
         LabUi.field(f.getX(), f.getY(), f.getWidth(), f.getHeight(), f.isFocused());
         Lab.end();
      }

      int from = Math.max(0, Math.min(displayPos, value.length()));
      String shown = value.substring(from);
      while (!shown.isEmpty() && Lab.width(Lab.MEDIUM, SIZE, shown) > room) {
         shown = shown.substring(0, shown.length() - 1);
      }

      float x = tx;
      float cy = ty + 4.0F;
      Lab.begin(ctx);
      if (value.isEmpty() && hint != null && !hint.getString().isEmpty()) {
         Lab.text(Lab.MEDIUM, SIZE, Lab.fit(Lab.MEDIUM, SIZE, hint.getString(), room), x, cy, Lab.fade(d.muted, 0.75F));
      }

      int s0 = Math.max(0, Math.min(cursorPos, highlightPos) - from);
      int s1 = Math.min(shown.length(), Math.max(cursorPos, highlightPos) - from);
      if (s1 > s0) {
         float a = Lab.width(Lab.MEDIUM, SIZE, shown.substring(0, s0));
         float b = Lab.width(Lab.MEDIUM, SIZE, shown.substring(0, s1));
         Lab.rect(x + a, cy - 5.5F, b - a, 11.0F, 2.0F, Lab.fade(d.accent, 0.45F));
      }

      Lab.text(Lab.MEDIUM, SIZE, shown, x, cy, editable ? d.text : d.muted);
      float end = Lab.width(Lab.MEDIUM, SIZE, shown);
      if (suggestion != null && !suggestion.isEmpty() && from + shown.length() == value.length()) {
         Lab.text(Lab.MEDIUM, SIZE, suggestion, x + end, cy, Lab.fade(d.muted, 0.7F));
      }

      boolean blink = (net.minecraft.util.Util.getMillis() - focusedTime) / 300L % 2L == 0L;
      int c = cursorPos - from;
      if (f.isFocused() && blink && c >= 0 && c <= shown.length()) {
         float cx = x + Lab.width(Lab.MEDIUM, SIZE, shown.substring(0, c));
         Lab.rect(cx, cy - 5.0F, 1.0F, 10.0F, 0.5F, d.text);
      }

      Lab.end();
   }
}
