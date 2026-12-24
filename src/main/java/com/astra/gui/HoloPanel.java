package com.astra.gui;

import com.astra.Effects;
import com.astra.Extras;
import com.astra.MenuTheme;
import com.astra.Ranks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Hologram Text (Media and up): the text that floats above your nametag for everyone with Astra. */
final class HoloPanel extends PanelBase {
   private EditBox box;
   private String text = Extras.holoText();
   private String message;
   private int messageColor;

   HoloPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      this.box = this.field(this.x, this.y + 34, this.w - 124, "Your text, e.g. twitch.tv/example", this.text, 40);
      this.box.setResponder(s -> this.text = s);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      ctx.drawString(this.font, Component.literal("Hologram Text").withStyle(ChatFormatting.BOLD), this.x, this.y + 2, MenuTheme.text(), false);
      this.text(ctx, this.fit("A glowing text floating above your nametag. Everyone with Astra sees it.", this.w), this.x, this.y + 16, MenuTheme.subtext());
      boolean allowed = Ranks.media("Hologram Text");
      this.button(ctx, this.x + this.w - 118, this.y + 33, 58, 18, "Save", mx, my, allowed, this::save);
      this.button(ctx, this.x + this.w - 56, this.y + 33, 56, 18, "Remove", mx, my, !Extras.holoText().isEmpty(), () -> {
         this.text = "";
         this.box.setValue("");
         Extras.setHoloText("");
         this.say("Hologram removed", 0xFF7CE38B);
      });
      int top = this.y + 58;
      if (!allowed) {
         this.text(ctx, this.fit("Needs the Media rank - ask the Astra team.", this.w), this.x + 2, top, 0xFFFFC857);
         top += 12;
      }

      if (this.message != null) {
         this.text(ctx, this.fit(this.message, this.w), this.x + 2, top, this.messageColor);
         top += 12;
      }

      top += 4;
      this.button(ctx, this.x, top, this.w, 16, "Show holograms of others: " + (Effects.holoOthers ? "On" : "Off"), mx, my, Effects.holoOthers, () -> {
         Effects.holoOthers = !Effects.holoOthers;
         Effects.save();
      });
      top += 26;
      this.text(ctx, "PREVIEW", this.x + 2, top, MenuTheme.subtext());
      top += 14;
      AstraScreen.round(ctx, this.x, top, this.w, 52, MenuTheme.card());
      String shown = this.text.isBlank() ? "twitch.tv/example" : this.text.strip();
      double t = System.currentTimeMillis() / 1000.0;
      int lx = this.x + this.w / 2 - this.font.width(shown) * 2 / 2;
      float bob = (float)Math.sin(t * 1.8) * 2.0F;
      float flicker = (float)(0.82 + 0.18 * Math.sin(t * 17.0) * Math.sin(t * 5.3));
      int alpha = Math.max(60, Math.min(255, (int)(255 * flicker)));
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, lx, top + 10 + bob);
      com.astra.compat.Gui.scale(ctx, 2.0F, 2.0F);
      int cx = 0;
      for (int i = 0; i < shown.length(); i++) {
         String ch = String.valueOf(shown.charAt(i));
         float sh = (float)(0.5 + 0.5 * Math.sin(t * 2.4 - i * 0.45));
         int col = alpha << 24 | (int)(70 + 60 * sh) << 16 | (int)(200 + 55 * sh) << 8 | 0xFF;
         ctx.drawString(this.font, ch, cx, 0, col, false);
         cx += this.font.width(ch);
      }

      com.astra.compat.Gui.pop(ctx);
      this.text(ctx, this.fit("Name", this.w), this.x + this.w / 2 - this.font.width("Name") / 2, top + 40, MenuTheme.subtext());
   }

   private void save() {
      String t = this.text.strip();
      Extras.setHoloText(t);
      this.say(t.isEmpty() ? "Hologram removed" : "Saved: " + t, 0xFF7CE38B);
   }

   private void say(String s, int color) {
      this.message = s;
      this.messageColor = color;
   }
}
