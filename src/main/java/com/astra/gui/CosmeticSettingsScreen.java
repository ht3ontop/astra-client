package com.astra.gui;

import com.astra.Extras;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Settings for a worn cosmetic, opened by clicking its card again: skin overlay speed + opacity, or
 * the VIP nametag animation. Saved locally and sent to the backend, so everyone sees the same.
 */
public class CosmeticSettingsScreen extends Screen {
   private final Screen parent;
   private final String kind;
   private float speed;
   private int opacity;
   private float petSpeed = Extras.petSpeed();
   private float petSize = Extras.petSize();
   private float wingSize = Extras.wingSize();
   private net.minecraft.client.gui.components.EditBox headName;
   private int animTop;

   /** Nametag screen: the top of the title (title, live preview, then the animation buttons below). */
   private int tagTop() {
      int total = 70 + (Extras.TAG_ANIMS.length + 1) / 2 * 24 + 28;
      return Math.max(6, this.height / 2 - total / 2);
   }

   public CosmeticSettingsScreen(Screen parent, String kind) {
      super(Component.literal(switch (kind) {
         case "overlay" -> "Skin overlay";
         case "pet" -> "Pet";
         case "nametag" -> "Nametag animation";
         case "trail" -> "Trail";
         default -> kind.substring(0, 1).toUpperCase() + kind.substring(1) + " colour";
      }));
      this.parent = parent;
      this.kind = kind;
      this.speed = Extras.overlaySpeed();
      this.opacity = Extras.overlayOpacity();
   }

   private static final String[] COLOURS = {"ff3b3b", "ff8a1f", "ffd23f", "8dff3a", "1bd96a", "2fe0ff", "3b6bff", "9d4dff", "ff5ad1", "ffffff", "8a8f98", "2a2a2e"};

   /** A row of colour buttons (+ "Original"): the cosmetic in that colour, for everyone. */
   private void palette(int cx, int y) {
      String cur = Extras.tint(this.kind);
      this.addRenderableWidget(Button.builder(Component.literal((cur.isEmpty() ? "✔ " : "") + "Original colours"), b -> {
         Extras.setTint(this.kind, "");
         this.rebuildWidgets();
      }).bounds(cx - 100, y, 200, 18).build());
      for (int i = 0; i < COLOURS.length; i++) {
         String hex = COLOURS[i];
         int col = Integer.parseInt(hex, 16);
         Component label = Component.literal(hex.equals(cur) ? "✔" : "■").setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(col));
         this.addRenderableWidget(Button.builder(label, b -> {
            Extras.setTint(this.kind, hex);
            this.rebuildWidgets();
         }).bounds(cx - 100 + (i % 6) * 34, y + 22 + (i / 6) * 22, 30, 20).build());
      }
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int y = this.height / 2 - 50;
      if (!this.kind.equals("overlay") && !this.kind.equals("pet") && !this.kind.equals("nametag")) {
         int py = y;
         if (this.kind.equals("wings")) {
            this.addRenderableWidget(new AbstractSliderButton(cx - 100, y, 200, 20, Component.literal(""), (this.wingSize - 0.3) / 1.2) {
               {
                  this.updateMessage();
               }

               @Override
               protected void updateMessage() {
                  this.setMessage(Component.literal("Wing size: " + Math.round(CosmeticSettingsScreen.this.wingSize * 100.0F) + "%"));
               }

               @Override
               protected void applyValue() {
                  CosmeticSettingsScreen.this.wingSize = (float)(0.3 + this.value * 1.2);
                  Extras.setWingSizeLocal(CosmeticSettingsScreen.this.wingSize);
               }
            });
            py += 26;
         }

         if (this.kind.equals("trail")) {
            this.addRenderableWidget(Button.builder(Component.literal("Trail particles: " + (Extras.trailParticles() ? "ON" : "OFF")), b -> {
               Extras.setTrailParticles(!Extras.trailParticles());
               this.rebuildWidgets();
            }).bounds(cx - 100, y, 200, 20).build());
            py += 26;
         }

         this.palette(cx, py);
         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx - 100, py + 70, 200, 20).build());
         return;
      }

      if (this.kind.equals("pet")) {
         this.headName = new net.minecraft.client.gui.components.EditBox(this.font, cx - 100, y - 26, 200, 20, Component.literal("Head"));
         this.headName.setMaxLength(16);
         this.headName.setValue(Extras.petHead());
         this.headName.setHint(Component.literal("Player head pet: any name (empty = you)").withStyle(ChatFormatting.DARK_GRAY));
         this.addRenderableWidget(this.headName);
         this.addRenderableWidget(new AbstractSliderButton(cx - 100, y, 200, 20, Component.literal(""), (this.petSpeed - 0.2) / 2.8) {
            {
               this.updateMessage();
            }

            @Override
            protected void updateMessage() {
               this.setMessage(Component.literal("Speed: " + Math.round((0.2 + this.value * 2.8) * 100) + "%"));
            }

            @Override
            protected void applyValue() {
               CosmeticSettingsScreen.this.petSpeed = (float)(0.2 + this.value * 2.8);
            }
         });
         this.addRenderableWidget(new AbstractSliderButton(cx - 100, y + 26, 200, 20, Component.literal(""), (this.petSize - 0.5) / 1.5) {
            {
               this.updateMessage();
            }

            @Override
            protected void updateMessage() {
               this.setMessage(Component.literal("Size: " + Math.round((0.5 + this.value * 1.5) * 100) + "%"));
            }

            @Override
            protected void applyValue() {
               CosmeticSettingsScreen.this.petSize = (float)(0.5 + this.value * 1.5);
            }
         });
         this.palette(cx, y + 52);
         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx - 100, y + 122, 200, 20).build());
         return;
      }

      if (this.kind.equals("overlay")) {
         this.addRenderableWidget(new AbstractSliderButton(cx - 100, y, 200, 20, Component.literal(""), this.speed / 5.0) {
            {
               this.updateMessage();
            }

            @Override
            protected void updateMessage() {
               this.setMessage(Component.literal("Speed: " + Math.round(this.value * 500) + "%"));
            }

            @Override
            protected void applyValue() {
               CosmeticSettingsScreen.this.speed = (float)(Math.round(this.value * 50) / 10.0);
            }
         });
         this.addRenderableWidget(new AbstractSliderButton(cx - 100, y + 26, 200, 20, Component.literal(""), (this.opacity - 5) / 95.0) {
            {
               this.updateMessage();
            }

            @Override
            protected void updateMessage() {
               this.setMessage(Component.literal("Opacity: " + (5 + Math.round(this.value * 95)) + "%"));
            }

            @Override
            protected void applyValue() {
               CosmeticSettingsScreen.this.opacity = 5 + (int)Math.round(this.value * 95);
            }
         });
         this.palette(cx, y + 52);
         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
            Extras.setOverlay(this.speed, this.opacity);
            this.minecraft.setScreen(this.parent);
         }).bounds(cx - 100, y + 122, 200, 20).build());
      } else {
         String[] anims = Extras.TAG_ANIMS;
         int top = this.tagTop();
         this.animTop = top + 70;
         for (int i = 0; i < anims.length; i++) {
            String a = anims[i];
            boolean on = a.equals(Extras.tagAnim());
            Component label = Component.literal((on ? "✔ " : "") + a.substring(0, 1).toUpperCase() + a.substring(1));
            this.addRenderableWidget(Button.builder(on ? label.copy().withStyle(ChatFormatting.GREEN) : label, b -> {
               Extras.setTagAnim(a);
               this.rebuildWidgets();
            }).bounds(cx - 100 + i % 2 * 102, this.animTop + i / 2 * 24, 98, 20).build());
         }

         this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx - 100, this.animTop + (anims.length + 1) / 2 * 24 + 4, 200, 20).build());
      }
   }

   private final long openedAt = System.currentTimeMillis();

   private int titleY() {
      return this.kind.equals("nametag") ? this.tagTop() : this.height / 2 - (this.kind.equals("pet") ? 92 : 70);
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         float[] b = LabUi.widgetBounds(this.children());
         float top = this.titleY() - 14.0F;
         float x = b == null ? this.width / 2.0F - 110.0F : Math.min(b[0], this.width / 2.0F - 100.0F) - 14.0F;
         float right = b == null ? this.width / 2.0F + 110.0F : Math.max(b[0] + b[2], this.width / 2.0F + 100.0F) + 14.0F;
         float bottom = b == null ? top + 80.0F : b[1] + b[3] + 12.0F;
         LabUi.sheet(ctx, x, top, right - x, bottom - top, this.openedAt);
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.centered(com.astra.gui.lab.Lab.BOLD, 10.0F, this.title.getString(), this.width / 2.0F, this.titleY() + 4.0F, com.astra.gui.lab.Lab.d().text);
         com.astra.gui.lab.Lab.end();
      }

      if (this.kind.equals("nametag")) {
         int top = this.tagTop();
         int cx = this.width / 2;
         boolean lab = com.astra.gui.lab.Lab.on();
         if (!lab) {
            ctx.drawCenteredString(this.font, this.title, cx, top, -1);
         }

         // the animation under the mouse is previewed; otherwise the one you wear
         String shown = Extras.tagAnim();
         String[] anims = Extras.TAG_ANIMS;
         for (int i = 0; i < anims.length; i++) {
            int bx = cx - 100 + i % 2 * 102;
            int by = this.animTop + i / 2 * 24;
            if (mx >= bx && mx < bx + 98 && my >= by && my < by + 20) {
               shown = anims[i];
            }
         }

         var cos = com.astra.Cosmetics.worn(this.minecraft.getUser().getProfileId(), "nametag");
         String style = cos != null && cos.data().has("style") ? cos.data().get("style").getAsString() : "";
         TagPreview.draw(ctx, this.font, this.minecraft.getUser().getName(), style, shown, cx, top + 38, 1.6F);
         if (lab) {
            com.astra.gui.lab.Lab.begin(ctx);
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "Preview: " + shown.substring(0, 1).toUpperCase() + shown.substring(1), cx, top + 62.0F, com.astra.gui.lab.Lab.d().muted);
            com.astra.gui.lab.Lab.end();
            return;
         }

         ctx.drawCenteredString(this.font, Component.literal("Preview: " + shown.substring(0, 1).toUpperCase() + shown.substring(1)).withStyle(ChatFormatting.GRAY), cx, top + 58, -1);
         return;
      }

      if (!com.astra.gui.lab.Lab.on()) {
         ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - (this.kind.equals("pet") ? 92 : 70), -1);
      }
   }

   @Override
   public void onClose() {
      if (this.kind.equals("pet")) {
         String n = this.headName.getValue().trim();
         Extras.setPet(n.matches("[A-Za-z0-9_]{0,16}") ? n : "", this.petSpeed, this.petSize);
      }

      if (this.kind.equals("wings")) {
         Extras.setWingSize(this.wingSize);
      }

      if (this.kind.equals("overlay")) {
         Extras.setOverlay(this.speed, this.opacity);
      }

      this.minecraft.setScreen(this.parent);
   }
}
