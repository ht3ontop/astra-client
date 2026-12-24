package com.astra.gui;

import com.astra.Extras;
import com.astra.MenuTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/**
 * Creator code: support a creator by typing their code. If it's real, your astra icon (in front of
 * your name, in chat and the tab list) becomes that creator's head for everyone with astra.
 */
final class CreatorPanel extends PanelBase {
   private static String text = "";
   private EditBox field;
   private String message = "";
   private boolean busy;
   private static String inviter = "";
   private static String wanted = "";
   private String inviteMessage = "";

   CreatorPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      if (text.isEmpty()) {
         text = Extras.creator();
      }

      this.field = this.field(this.x, this.y + 40, 150, "Creator code", text, 16);
      this.field.setResponder(s -> text = s);
      if (com.astra.Rewards.invitedBy().isEmpty()) {
         this.field(this.x, this.y + 116, 216, "Their Minecraft name", inviter, 16).setResponder(s -> inviter = s);
      }

      if (com.astra.Rewards.invites() >= com.astra.Rewards.INVITES_FOR_CREATOR && com.astra.Rewards.application().isEmpty()) {
         this.field(this.x, this.y + 170, 216, "The code you want (a-z, 0-9)", wanted, 24).setResponder(s -> wanted = s);
      }
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, "Support a creator: enter their code. Your Astra icon becomes their head.", this.x, this.y + 4, MenuTheme.subtext());
      String cur = Extras.creator();
      String head = Extras.creatorHead();
      if (cur.isEmpty()) {
         this.text(ctx, "No creator code yet", this.x, this.y + 20, MenuTheme.subtext());
      } else {
         net.minecraft.network.chat.Component line = net.minecraft.network.chat.Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(net.minecraft.world.item.component.ResolvableProfile.createUnresolved(head.isEmpty() ? "Steve" : head), true))
            .append(net.minecraft.network.chat.Component.literal(" You support " + (head.isEmpty() ? cur : head)));
         ctx.drawString(this.font, line, this.x, this.y + 20, 0xFF7CE38B, false);
      }

      this.button(ctx, this.x + this.w - 110, this.y, 110, 16, "Creator setups ›", mx, my, false,
         () -> net.minecraft.client.Minecraft.getInstance().setScreen(new CreatorSetupsScreen(this.screen)));
      this.button(ctx, this.x + 156, this.y + 40, 60, 16, this.busy ? "…" : "Use", mx, my, true, () -> {
         if (this.busy) {
            return;
         }

         this.busy = true;
         String typed = text;
         Extras.setCreator(typed, err -> {
            this.busy = false;
            this.message = err == null
               ? (typed.isBlank() ? "✔ Creator code removed" : "✔ Thanks for supporting " + Extras.creatorHead() + "!")
               : "✖ " + err;
         });
      });
      if (!cur.isEmpty()) {
         this.button(ctx, this.x + 222, this.y + 40, 60, 16, "Remove", mx, my, false, () -> {
            Extras.setCreator("", err -> this.message = err == null ? "✔ Creator code removed" : "✖ " + err);
            text = "";
            this.field.setValue("");
         });
      }

      if (!this.message.isEmpty()) {
         this.text(ctx, this.message, this.x, this.y + 64, this.message.startsWith("✔") ? 0xFF7CE38B : 0xFFFF6B6B);
      }

      // Invites: who brought you, how many you brought, and (from 8) your own creator code.
      int y = this.y + 86;
      this.text(ctx, "INVITES", this.x, y, MenuTheme.subtext());
      com.astra.Rewards.refresh(false);
      String by = com.astra.Rewards.invitedBy();
      if (by.isEmpty()) {
         this.text(ctx, "Who invited you to Astra?", this.x, y + 14, MenuTheme.text());
         this.button(ctx, this.x + 222, y + 30, 60, 16, "Send", mx, my, true, () -> {
            if (!inviter.isBlank()) {
               com.astra.Rewards.setInvitedBy(inviter).thenAccept(m -> this.inviteMessage = m);
            }
         });
      } else {
         this.text(ctx, "Invited by " + by, this.x, y + 14, MenuTheme.text());
      }

      int n = com.astra.Rewards.invites();
      int need = com.astra.Rewards.INVITES_FOR_CREATOR;
      this.text(ctx, "You invited " + n + " / " + need + " players (they type your name above)", this.x, y + 52, n >= need ? 0xFF7CE38B : MenuTheme.subtext());
      String app = com.astra.Rewards.application();
      if (!app.isEmpty()) {
         this.text(ctx, "Your creator code request: " + app, this.x, y + 68, app.startsWith("approved") ? 0xFF7CE38B : 0xFFFFD25C);
      } else if (n >= need) {
         this.button(ctx, this.x + 222, y + 84, 60, 16, "Apply", mx, my, true, () -> {
            if (!wanted.isBlank()) {
               com.astra.Rewards.applyForCreator(wanted).thenAccept(m -> this.inviteMessage = m);
            }
         });
      }

      if (!this.inviteMessage.isEmpty()) {
         this.text(ctx, this.inviteMessage, this.x, y + 106, this.inviteMessage.startsWith("✔") ? 0xFF7CE38B : 0xFFFF6B6B);
      }
   }
}
