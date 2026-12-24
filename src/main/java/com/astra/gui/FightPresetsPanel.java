package com.astra.gui;

import com.astra.MenuTheme;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import wtf.ht3ontop.fightpresets.FightPresets;
import wtf.ht3ontop.fightpresets.core.Preset;

/** Fight Presets (built into astra): inventory layouts, the slot overlay (O) and the preset menu (J). */
final class FightPresetsPanel extends PanelBase {
   FightPresetsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      Minecraft c = Minecraft.getInstance();
      int y = this.y;
      this.text(ctx, "Fight Presets", this.x, y, MenuTheme.text());
      y += 14;
      for (String line : this.wrap("Save PvP inventory layouts. Your inventory then shows which slots are right (green), wrong (red) and where missing items belong. Only shows, never moves items.", this.w - 10)) {
         this.text(ctx, line, this.x, y, MenuTheme.subtext());
         y += 10;
      }

      y += 8;
      if (FightPresets.manager() == null) {
         this.text(ctx, "Fight Presets didn't start (see log)", this.x, y, 0xFFFF6B6B);
         return;
      }

      Preset active = FightPresets.manager().activePreset();
      boolean on = FightPresets.settings().overlayEnabled;
      this.text(ctx, "Active preset: " + (active == null ? "none" : active.name()), this.x, y + 4, active == null ? MenuTheme.subtext() : 0xFF7CE38B);
      y += 20;
      this.button(ctx, this.x, y, 110, 16, c.player == null ? "Presets (join a world)" : "Open presets", mx, my, false, () -> FightPresets.openMenu(c));
      this.button(ctx, this.x + 116, y, 110, 16, "Overlay: " + (on ? "ON" : "OFF"), mx, my, on, () -> FightPresets.toggleOverlay(c));
      this.button(ctx, this.x + 232, y, 80, 16, "Settings", mx, my, false, () -> c.setScreen(new wtf.ht3ontop.fightpresets.gui.SettingsScreen(this.screen)));
      y += 26;
      List<Preset> all = FightPresets.manager().presets();
      this.text(ctx, all.size() + " preset" + (all.size() == 1 ? "" : "s") + " saved", this.x, y, MenuTheme.subtext());
      y += 14;
      this.text(ctx, "Keys: " + FightPresets.toggleKey().getTranslatedKeyMessage().getString() + " = overlay on/off, "
         + FightPresets.menuKey().getTranslatedKeyMessage().getString() + " = preset menu (change in Controls)", this.x, y, MenuTheme.subtext());
   }
}
