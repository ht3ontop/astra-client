package com.astra.disguise;

import com.astra.ClientTrims;
import com.astra.MenuTheme;
import com.astra.TierLists;
import com.astra.compat.AstraBaseScreen;
import com.astra.gui.AstraScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;

/**
 * Name &amp; Skin Changer editor: saved profiles on the left, the picked one on the right (name with colour
 * codes, skin, made-up tier and its look, trims, key slot), a live preview of the target, and who it goes
 * on: the nearest player or anyone in the tab list (you too).
 */
public class NameSkinScreen extends AstraBaseScreen {
   private static final int ROW = 20;
   private final Screen parent;
   private int sel;
   /** Target: 0 = nearest player, else index+1 into targets(). */
   private int target;
   private EditBox saveName;
   private EditBox name;
   private EditBox skin;
   private String status = "";
   private int px;
   private int pw;
   private int lx;
   private int ex;

   public NameSkinScreen(Screen parent) {
      super(Component.literal("Name & Skin Changer"));
      this.parent = parent;
   }

   private static List<String> modes() {
      List<String> out = new ArrayList<>();
      out.add("");
      for (TierLists.Mode m : TierLists.MCTIERS_MODES) {
         out.add(m.id());
      }

      for (TierLists.Mode m : TierLists.PVPTIERS_MODES) {
         if (!out.contains(m.id())) {
            out.add(m.id());
         }
      }

      for (TierLists.Mode m : TierLists.SUBTIERS_MODES) {
         if (!out.contains(m.id())) {
            out.add(m.id());
         }
      }

      return out;
   }

   private static String modeTitle(String id) {
      TierLists.Mode m = TierLists.anyMode(id);
      return id.isEmpty() ? "None" : m != null ? m.title() : id;
   }

   private Disguises.Profile profile() {
      List<Disguises.Profile> list = Disguises.profiles();
      if (list.isEmpty()) {
         return null;
      }

      this.sel = Math.max(0, Math.min(this.sel, list.size() - 1));
      return list.get(this.sel);
   }

   /** Everyone in the tab list (you first). */
   private List<UUID> targets() {
      List<UUID> out = new ArrayList<>();
      if (this.minecraft.player != null) {
         out.add(this.minecraft.player.getUUID());
      }

      if (this.minecraft.getConnection() != null) {
         for (var info : this.minecraft.getConnection().getOnlinePlayers()) {
            UUID id = info.getProfile().id();
            if (!out.contains(id)) {
               out.add(id);
            }
         }
      }

      return out;
   }

   private String nameOf(UUID id) {
      var info = this.minecraft.getConnection() == null ? null : this.minecraft.getConnection().getPlayerInfo(id);
      return info != null ? info.getProfile().name() : this.minecraft.player != null && id.equals(this.minecraft.player.getUUID()) ? this.minecraft.player.getGameProfile().name() : "?";
   }

   private UUID targetId() {
      if (this.target == 0) {
         AbstractClientPlayer p = Disguises.nearestOther(this.minecraft);
         return p == null ? null : p.getUUID();
      }

      List<UUID> t = this.targets();
      return this.target - 1 < t.size() ? t.get(this.target - 1) : null;
   }

   private String targetLabel() {
      if (this.target == 0) {
         AbstractClientPlayer p = Disguises.nearestOther(this.minecraft);
         return "Nearest player" + (p != null ? " (" + p.getGameProfile().name() + ")" : " (nobody near)");
      }

      UUID id = this.targetId();
      return id == null ? "?" : this.nameOf(id) + (this.minecraft.player != null && id.equals(this.minecraft.player.getUUID()) ? " (you)" : "");
   }

   @Override
   protected void init() {
      this.pw = Math.min(this.width - 20, 470);
      this.px = (this.width - this.pw) / 2;
      this.lx = this.px + 8;
      this.ex = this.lx + 98;
      int y = 40;
      Disguises.Profile p = this.profile();
      // --- profile list
      List<Disguises.Profile> list = Disguises.profiles();
      int rows = Math.max(1, (this.height - 112) / ROW);
      for (int i = 0; i < Math.min(rows, list.size()); i++) {
         int idx = i;
         Disguises.Profile it = list.get(i);
         String label = (i == this.sel ? "▶ " : "") + it.title();
         this.addRenderableWidget(Button.builder(Component.literal(this.font.plainSubstrByWidth(label, 82)), b -> {
            this.sel = idx;
            this.rebuild();
         }).bounds(this.lx, y + i * ROW, 90, 18).build());
      }

      int by = this.height - 66;
      this.addRenderableWidget(Button.builder(Component.literal("+ New"), b -> {
         Disguises.Profile n = new Disguises.Profile();
         n.saveName = "Profile " + (Disguises.profiles().size() + 1);
         Disguises.profiles().add(n);
         this.sel = Disguises.profiles().size() - 1;
         Disguises.save();
         this.rebuild();
      }).bounds(this.lx, by, 43, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("Copy"), b -> {
         if (p != null) {
            Disguises.profiles().add(p.copy());
            this.sel = Disguises.profiles().size() - 1;
            Disguises.save();
            this.rebuild();
         }
      }).bounds(this.lx + 47, by, 43, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("Delete").withStyle(ChatFormatting.RED), b -> {
         if (p != null) {
            Disguises.profiles().remove(p);
            Disguises.save();
            this.rebuild();
         }
      }).bounds(this.lx, by + 20, 90, 18).build());
      if (p == null) {
         this.status = "Make a profile with + New";
         this.bottom();
         return;
      }

      // --- editor
      int fw = this.editorW();
      this.saveName = this.box(this.ex + 44, y, fw - 44, p.saveName, "Profile name", v -> p.saveName = v);
      this.name = this.box(this.ex + 44, y + 20, fw - 44, p.name, "&6Robot (empty: keep)", v -> p.name = v);
      this.skin = this.box(this.ex + 44, y + 40, fw - 44, p.skin, "Player (empty: keep)", v -> p.skin = v);
      int cy = y + 62;
      int col = (fw - 8) / 3;
      this.cycle(this.cx(0, col), cy, col, "Tier", () -> p.tier.isEmpty() ? "None" : p.tier, () -> {
         int i = java.util.Arrays.asList(Disguises.TIERS).indexOf(p.tier.isEmpty() ? "None" : p.tier);
         String next = Disguises.TIERS[(i + 1) % Disguises.TIERS.length];
         p.tier = next.equals("None") ? "" : next;
      });
      this.cycle(this.cx(1, col), cy, col, "Mode", () -> modeTitle(p.mode), () -> {
         List<String> m = modes();
         p.mode = m.get((m.indexOf(p.mode) + 1) % m.size());
      });
      this.cycle(this.cx(2, col), cy, col, "Icon", () -> p.showIcon ? "On" : "Off", () -> p.showIcon = !p.showIcon);
      this.cycle(this.cx(0, col), cy + 20, col, "Tint", () -> p.colourIcon ? "On" : "Off", () -> p.colourIcon = !p.colourIcon);
      this.cycle(this.cx(1, col), cy + 20, col, "Style", () -> Disguises.TAGGER_STYLES[p.taggerStyle], () -> p.taggerStyle = (p.taggerStyle + 1) % Disguises.TAGGER_STYLES.length);
      this.cycle(this.cx(2, col), cy + 20, col, "Col", () -> Disguises.COLOUR_STYLES[p.colourStyle], () -> p.colourStyle = (p.colourStyle + 1) % Disguises.COLOUR_STYLES.length);
      this.cycle(this.cx(0, col), cy + 40, col, "Divider", () -> p.divider == 1 ? "●" : "|", () -> p.divider = (p.divider + 1) % Disguises.DIVIDERS.length);
      this.cycle(this.cx(1, col), cy + 40, col, "Key", () -> p.slot == 0 ? "-" : String.valueOf(p.slot), () -> p.slot = (p.slot + 1) % (Disguises.SLOTS + 1));
      this.cycle(this.cx(2, col), cy + 40, col, "Trim", () -> p.trimPattern.isEmpty() ? "None" : ClientTrims.label(p.trimPattern.replace("minecraft:", "")), () -> {
         List<String> pats = java.util.Arrays.asList(ClientTrims.PATTERNS);
         String cur = p.trimPattern.replace("minecraft:", "");
         String next = pats.get((pats.indexOf(cur) + 1) % pats.size());
         p.trimPattern = next.isEmpty() ? "" : "minecraft:" + next;
         if (!next.isEmpty() && p.trimMaterial.isEmpty()) {
            p.trimMaterial = "minecraft:amethyst";
         }
      });
      this.cycle(this.cx(0, col), cy + 60, col, "Mat", () -> p.trimMaterial.isEmpty() ? "None" : ClientTrims.label(p.trimMaterial.replace("minecraft:", "")), () -> {
         List<String> mats = java.util.Arrays.asList(ClientTrims.MATERIALS);
         String cur = p.trimMaterial.replace("minecraft:", "");
         p.trimMaterial = "minecraft:" + mats.get((mats.indexOf(cur) + 1) % mats.size());
      });
      this.bottom();
   }

   /** Target, apply and clear. */
   private void bottom() {
      int y = this.height - 46;
      int w = this.editorW() + 86;
      int third = 46;
      int tw = w - 3 * (third + 4);
      this.addRenderableWidget(Button.builder(Component.literal(this.font.plainSubstrByWidth("On: " + this.targetLabel(), tw - 8)), b -> {
         this.target = (this.target + 1) % (this.targets().size() + 1);
         this.rebuild();
      }).bounds(this.ex, y, tw, 18).build());
      int bx = this.ex + tw + 4;
      this.addRenderableWidget(Button.builder(Component.literal("✔ Apply").withStyle(ChatFormatting.GREEN), b -> {
         Disguises.Profile p = this.profile();
         UUID id = this.targetId();
         if (!Disguises.enabled()) {
            this.status = "Turn the module on first (Astra › Modules › Name & Skin Changer)";
         } else if (p == null || id == null) {
            this.status = "Nobody to put it on";
         } else {
            Disguises.save();
            Disguises.apply(id, p);
            this.status = "'" + p.title() + "' is on " + this.nameOf(id);
         }
      }).bounds(bx, y, third, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("Clear"), b -> {
         UUID id = this.targetId();
         Disguises.clear(id);
         this.status = id == null ? "" : this.nameOf(id) + " looks normal again";
      }).bounds(bx + third + 4, y, third, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("All off"), b -> {
         Disguises.clearAll();
         this.status = "Everyone looks normal again";
      }).bounds(bx + 2 * (third + 4), y, third, 18).build());
   }

   /** Width of the editor column (between the list and the preview). */
   private int editorW() {
      return this.px + this.pw - 8 - 80 - 6 - this.ex;
   }

   private int cx(int i, int col) {
      return this.ex + i * (col + 4);
   }

   private EditBox box(int x, int y, int w, String value, String hint, java.util.function.Consumer<String> set) {
      EditBox b = new EditBox(this.font, x, y, w, 16, Component.literal(hint));
      b.setMaxLength(64);
      b.setValue(value);
      b.setHint(Component.literal(hint).withStyle(ChatFormatting.DARK_GRAY));
      b.setResponder(v -> {
         set.accept(v);
         Disguises.save();
      });
      this.addRenderableWidget(b);
      return b;
   }

   private void cycle(int x, int y, int w, String label, java.util.function.Supplier<String> value, Runnable next) {
      this.addRenderableWidget(Button.builder(Component.literal(label + ": " + value.get()), b -> {
         next.run();
         Disguises.save();
         b.setMessage(Component.literal(label + ": " + value.get()));
      }).bounds(x, y, w, 18).build());
   }

   private void rebuild() {
      this.clearWidgets();
      this.init();
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         com.astra.gui.LabUi.sheet(ctx, this.px, 8.0F, this.pw, this.height - 16.0F, this.openedAt);
         if (this.profile() != null) {
            com.astra.gui.lab.Lab.begin(ctx);
            com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
            float r = Math.min(d.panelRadius * 0.5F, 10.0F);
            int vx = this.px + this.pw - 88;
            com.astra.gui.lab.Lab.rect(vx, 40.0F, 80.0F, this.height - 92.0F, r, d.panel, d.panelLow);
            com.astra.gui.lab.Lab.border(vx, 40.0F, 80.0F, this.height - 92.0F, r, 1.0F, d.panelLine, d.panelLineLow);
            com.astra.gui.lab.Lab.end();
         }

         return;
      }

      AstraScreen.round(ctx, this.px, 8, this.pw, this.height - 16, MenuTheme.panel());
      AstraScreen.outline(ctx, this.px, 8, this.pw, this.height - 16, MenuTheme.edge());
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      ctx.drawCenteredString(this.font, Component.literal("Name & Skin Changer").withStyle(ChatFormatting.BOLD), this.width / 2, 16, 0xFFFFFFFF);
      ctx.drawCenteredString(this.font, "Only on your screen - other names, skins, tiers and trims", this.width / 2, 27, 0xFF9A96AA);
      Disguises.Profile p = this.profile();
      if (p != null) {
         ctx.drawString(this.font, "Profile", this.ex, 44, 0xFF9A96AA, false);
         ctx.drawString(this.font, "Name", this.ex, 64, 0xFF9A96AA, false);
         ctx.drawString(this.font, "Skin of", this.ex, 84, 0xFF9A96AA, false);
         // preview: the name as it will look, and the target wearing it
         int vx = this.px + this.pw - 88;
         AstraScreen.round(ctx, vx, 40, 80, this.height - 92, 0x50000000);
         Component shown = Disguises.displayName(p, Component.literal(this.targetId() == null ? "Player" : this.nameOf(this.targetId())));
         int tw = this.font.width(shown);
         float s = Math.min(1.0F, 76.0F / Math.max(1, tw));
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, vx + 40 - tw * s / 2.0F, 46);
         com.astra.compat.Gui.scale(ctx, s, s);
         ctx.drawString(this.font, shown, 0, 0, 0xFFFFFFFF, true);
         com.astra.compat.Gui.pop(ctx);
         UUID id = this.targetId();
         net.minecraft.world.entity.player.Player ent = id == null || this.minecraft.level == null ? null : this.minecraft.level.getPlayerByUUID(id);
         if (ent != null) {
            int y1 = this.height - 56;
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(ctx, vx + 4, 58, vx + 76, y1, 30, 0.0625F, mx, my, ent);
         } else {
            ctx.drawCenteredString(this.font, "not in sight", vx + 40, 100, 0xFF6E6A80);
         }
      }

      if (!this.status.isEmpty()) {
         ctx.drawCenteredString(this.font, this.status, this.width / 2, this.height - 22, 0xFFB9F5C8);
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: sharp labels and title; the name preview and the player stay as the game draws them. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      Disguises.Profile p = this.profile();
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.LabUi.heading(this.width / 2.0F, 20.0F, "Name & Skin Changer", "Only on your screen - other names, skins, tiers and trims");
      if (p != null) {
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, "Profile", this.ex, 48.0F, d.muted);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, "Name", this.ex, 68.0F, d.muted);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.0F, "Skin of", this.ex, 88.0F, d.muted);
      }

      if (!this.status.isEmpty()) {
         com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, this.status, this.width / 2.0F, this.height - 18.0F, 0xFF6BE38A);
      }

      com.astra.gui.lab.Lab.end();
      if (p != null) {
         int vx = this.px + this.pw - 88;
         Component shown = Disguises.displayName(p, Component.literal(this.targetId() == null ? "Player" : this.nameOf(this.targetId())));
         int tw = this.font.width(shown);
         float s = Math.min(1.0F, 76.0F / Math.max(1, tw));
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, vx + 40 - tw * s / 2.0F, 46);
         com.astra.compat.Gui.scale(ctx, s, s);
         ctx.drawString(this.font, shown, 0, 0, 0xFFFFFFFF, true);
         com.astra.compat.Gui.pop(ctx);
         UUID id = this.targetId();
         net.minecraft.world.entity.player.Player ent = id == null || this.minecraft.level == null ? null : this.minecraft.level.getPlayerByUUID(id);
         if (ent != null) {
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(ctx, vx + 4, 58, vx + 76, this.height - 56, 30, 0.0625F, mx, my, ent);
         } else {
            com.astra.gui.lab.Lab.begin(ctx);
            com.astra.gui.LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "not in sight", vx + 40.0F, 104.0F, d.muted);
            com.astra.gui.lab.Lab.end();
         }
      }
   }

   @Override
   public void onClose() {
      Disguises.save();
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
