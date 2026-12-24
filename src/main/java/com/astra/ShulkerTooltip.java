package com.astra;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/**
 * Shulker Box Tooltip (MisterPeModder, MIT — see licenses/shulkerboxtooltip-MIT.txt), its behaviour
 * in Astra: container items get "Contains N stack(s)" and "Shift: view contents"; holding Shift shows
 * the contents merged (compact), Alt+Shift every slot (full), in the window texture of the mod, tinted
 * in the shulker box's colour. Minecraft's own "first five items" list is hidden.
 * Holding Ctrl as well locks the tooltip where it is (like the mod's lock key): the mouse can then go
 * over the items in it and each one shows its own tooltip, enchantments included.
 */
public final class ShulkerTooltip {
   private static final Identifier WINDOW = Identifier.fromNamespaceAndPath("astra", "shulker_box_tooltip");
   private static final int SHIFT = 340;
   private static final int RIGHT_SHIFT = 344;
   private static final int ALT = 342;
   private static final int CTRL = 341;
   private static final int RIGHT_CTRL = 345;
   /** The last tooltip with a preview (its lines and box) and where its preview was drawn. */
   private static List<Component> lastLines;
   private static ItemStack lastStack = ItemStack.EMPTY;
   private static Preview drawn;
   private static int drawnX;
   private static int drawnY;
   private static long drawnAt;
   /** Ctrl held: the tooltip stays put and the items in it can be looked at. */
   private static boolean locked;
   private static List<Component> lockLines;
   private static int lockX;
   private static int lockY;
   private static int mouseX = -1;
   private static int mouseY = -1;
   /** Game test: Ctrl held / where the mouse is. */
   public static boolean testCtrl;
   public static int[] testMouse;

   private ShulkerTooltip() {
   }

   public static boolean on() {
      return Effects.shulkerTooltip && !MiniMods.installed("shulkerboxtooltip");
   }

   /** Game test: 1 = Shift held, 2 = Alt+Shift held. */
   public static int testKeys;

   private static boolean shift() {
      return testKeys > 0 || com.astra.compat.Keys.down(com.astra.compat.Keys.of(SHIFT)) || com.astra.compat.Keys.down(com.astra.compat.Keys.of(RIGHT_SHIFT));
   }

   private static boolean ctrl() {
      return testCtrl || com.astra.compat.Keys.down(com.astra.compat.Keys.of(CTRL)) || com.astra.compat.Keys.down(com.astra.compat.Keys.of(RIGHT_CTRL));
   }

   /**
    * Container screens, instead of the normal tooltip: while Ctrl is held over a box whose contents are
    * shown, that tooltip stays where it was and the item under the mouse gets its own tooltip.
    * True = drawn here (the normal tooltip is skipped).
    */
   public static boolean renderLocked(GuiGraphics ctx, Font font, ItemStack hovered, int mx, int my) {
      if (testMouse != null) {
         mx = testMouse[0];
         my = testMouse[1];
      }

      if (!on() || !ctrl()) {
         locked = false;
         return false;
      }

      if (!locked) {
         boolean fresh = System.currentTimeMillis() - drawnAt < 400L && lastLines != null;
         if (!fresh || hovered == null || hovered.isEmpty() || hovered != lastStack && !ItemStack.matches(hovered, lastStack)) {
            return false;
         }

         locked = true;
         lockLines = List.copyOf(lastLines);
         lockX = mx;
         lockY = my;
      }

      mouseX = mx;
      mouseY = my;
      List<ClientTooltipComponent> parts = new ArrayList<>();
      for (Component line : lockLines) {
         parts.add(ClientTooltipComponent.create(line.getVisualOrderText()));
      }

      ctx.renderTooltip(font, parts, lockX, lockY, net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE, null);
      ItemStack inner = innerForTest();
      if (!inner.isEmpty()) {
         ctx.setTooltipForNextFrame(font, inner, mx, my);
      }

      return true;
   }

   /** The item in the locked tooltip under the mouse (empty if none). */
   public static ItemStack innerForTest() {
      return !locked || drawn == null ? ItemStack.EMPTY : drawn.at(drawnX, drawnY, mouseX, mouseY);
   }

   /** Game test: lock the tooltip of this box at (x, y) as if Ctrl was pressed over it. */
   public static void lockForTest(ItemStack box, int x, int y) {
      net.minecraft.client.gui.screens.Screen.getTooltipFromItem(net.minecraft.client.Minecraft.getInstance(), box);
      locked = true;
      lockLines = List.copyOf(lastLines);
      lockX = x;
      lockY = y;
   }

   public static boolean lockedForTest() {
      return locked;
   }

   public static int[] drawnForTest() {
      return new int[]{drawnX, drawnY};
   }

   private static boolean alt() {
      return testKeys == 2 || com.astra.compat.Keys.down(com.astra.compat.Keys.of(ALT));
   }

   /** How many slots the container has and how many go in a row. */
   private static int[] layout(ItemStack stack, int used) {
      if (stack.is(Items.DISPENSER) || stack.is(Items.DROPPER) || stack.is(Items.CRAFTER)) {
         return new int[]{9, 3};
      }

      if (stack.is(Items.HOPPER) || stack.is(Items.BREWING_STAND)) {
         return new int[]{5, 5};
      }

      if (stack.is(Items.FURNACE) || stack.is(Items.SMOKER) || stack.is(Items.BLAST_FURNACE)) {
         return new int[]{3, 3};
      }

      if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock) {
         return new int[]{27, 9};
      }

      return new int[]{Math.max(27, (used + 8) / 9 * 9), 9};
   }

   /** The window colour: a dyed shulker box its dye (at least a little bright), the plain one purple. */
   private static int colour(ItemStack stack) {
      if (!Effects.shulkerTooltipColoured) {
         return 0xFFFFFFFF;
      }

      if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock box) {
         DyeColor dye = box.getColor();
         if (dye == null) {
            return 0xFF976797;
         }

         int c = dye.getTextureDiffuseColor();
         int r = Math.max(38, c >> 16 & 255);
         int g = Math.max(38, c >> 8 & 255);
         int b = Math.max(38, c & 255);
         return 0xFF000000 | r << 16 | g << 8 | b;
      }

      return 0xFFFFFFFF;
   }

   /** 1234 -> "1.2k", 1000000 -> "1M" (compact counts). */
   static String shortCount(int n) {
      if (n < 1000) {
         return String.valueOf(n);
      }

      double v = n < 1_000_000 ? n / 1000.0 : n / 1_000_000.0;
      String s = String.format(Locale.ROOT, "%.1f", v);
      if (s.endsWith(".0")) {
         s = s.substring(0, s.length() - 2);
      }

      return s + (n < 1_000_000 ? "k" : "M");
   }

   /** Fabric's tooltip event: the lines and (while Shift is held) the preview. */
   public static void onTooltip(ItemStack stack, List<Component> lines) {
      if (!on() || stack == null || stack.isEmpty()) {
         return;
      }

      ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
      if (contents == null) {
         return;
      }

      //#if MC >= 26.3
      //$$ List<ItemStack> slots = contents.itemCopies().toList();
      //#elseif MC >= 26.1
      //$$ List<ItemStack> slots = contents.allItemsCopyStream().toList();
      //#else
      List<ItemStack> slots = contents.stream().toList();
      //#endif
      int[] layout = layout(stack, slots.size());
      NonNullList<ItemStack> full = NonNullList.withSize(Math.max(layout[0], slots.size()), ItemStack.EMPTY);
      for (int i = 0; i < slots.size(); i++) {
         full.set(i, slots.get(i));
      }

      List<ItemStack> compact = merge(full);
      boolean previewing = shift();
      boolean fullMode = previewing && alt();
      if (compact.isEmpty()) {
         lines.add(Component.literal("Empty").withStyle(ChatFormatting.GRAY));
         return;
      }

      if (!fullMode) {
         lines.add(Component.literal("Contains " + compact.size() + " stack(s)").withStyle(ChatFormatting.GRAY));
      }

      if (!previewing) {
         lines.add(Component.literal("Shift").withStyle(ChatFormatting.GOLD).append(Component.literal(": view contents").withStyle(ChatFormatting.GRAY)));
         return;
      }

      if (!fullMode) {
         lines.add(Component.literal("Alt+Shift").withStyle(ChatFormatting.GOLD).append(Component.literal(": view full contents").withStyle(ChatFormatting.GRAY)));
      }

      lines.add(Component.literal("Ctrl").withStyle(ChatFormatting.GOLD).append(Component.literal(": lock, then look at the items").withStyle(ChatFormatting.GRAY)));
      List<ItemStack> shown = fullMode ? full : compact;
      int cols = fullMode ? layout[1] : 9;
      lines.add(new Line(new Preview(shown, Math.max(1, Math.min(cols, shown.size())), colour(stack), !fullMode)));
      lastLines = new ArrayList<>(lines);
      lastStack = stack;
   }

   /** Same items (and same data) in one stack each, biggest first, ties by first slot. */
   static List<ItemStack> merge(List<ItemStack> slots) {
      List<ItemStack> merged = new ArrayList<>();
      List<Integer> first = new ArrayList<>();
      for (int i = 0; i < slots.size(); i++) {
         ItemStack s = slots.get(i);
         if (s.isEmpty()) {
            continue;
         }

         boolean done = false;
         for (int k = 0; k < merged.size(); k++) {
            if (ItemStack.isSameItemSameComponents(merged.get(k), s)) {
               merged.get(k).grow(s.getCount());
               done = true;
               break;
            }
         }

         if (!done) {
            merged.add(s.copy());
            first.add(i);
         }
      }

      List<Integer> order = new ArrayList<>();
      for (int i = 0; i < merged.size(); i++) {
         order.add(i);
      }

      order.sort((a, b) -> {
         int d = merged.get(b).getCount() - merged.get(a).getCount();
         return d != 0 ? d : first.get(a) - first.get(b);
      });
      List<ItemStack> out = new ArrayList<>();
      for (int i : order) {
         out.add(merged.get(i));
      }

      return out;
   }

   /** The preview window: the mod's frame, tinted, and the items 18 px apart. */
   public static final class Preview implements ClientTooltipComponent {
      private final List<ItemStack> items;
      private final int cols;
      private final int rows;
      private final int colour;
      private final boolean shortCounts;

      Preview(List<ItemStack> items, int cols, int colour, boolean shortCounts) {
         this.items = items;
         this.cols = cols;
         this.rows = (items.size() + cols - 1) / cols;
         this.colour = colour;
         this.shortCounts = shortCounts;
      }

      /** The item in the slot at (mx, my) when the preview is drawn at (x, y). */
      ItemStack at(int x, int y, int mx, int my) {
         if (mx < x + 7 || my < y + 7) {
            return ItemStack.EMPTY;
         }

         int cx = (mx - (x + 7)) / 18;
         int cy = (my - (y + 7)) / 18;
         int i = cy * this.cols + cx;
         return cx < this.cols && cy < this.rows && i < this.items.size() ? this.items.get(i) : ItemStack.EMPTY;
      }

      @Override
      public int getHeight(Font font) {
         return 14 + this.rows * 18 + 2;
      }

      @Override
      public int getWidth(Font font) {
         return 14 + this.cols * 18;
      }

      @Override
      //#if MC >= 26.1
      //$$ public void extractImage(Font font, int x, int y, int width, int height, GuiGraphics ctx) {
      //#else
      public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics ctx) {
      //#endif
         ctx.blitSprite(RenderPipelines.GUI_TEXTURED, WINDOW, x, y, 14 + this.cols * 18, 14 + this.rows * 18, this.colour);
         drawn = this;
         drawnX = x;
         drawnY = y;
         drawnAt = System.currentTimeMillis();
         // locked: the slot under the mouse lights up
         if (locked) {
            int cx = (mouseX - (x + 7)) / 18;
            int cy = (mouseY - (y + 7)) / 18;
            if (mouseX >= x + 7 && mouseY >= y + 7 && cx < this.cols && cy < this.rows) {
               int hx = x + 7 + cx * 18;
               int hy = y + 7 + cy * 18;
               ctx.fill(hx, hy, hx + 16, hy + 16, 0x80FFFFFF);
            }
         }
         for (int i = 0; i < this.items.size(); i++) {
            ItemStack s = this.items.get(i);
            if (s.isEmpty()) {
               continue;
            }

            int sx = x + 8 + 18 * (i % this.cols) - 1;
            int sy = y + 8 + 18 * (i / this.cols) - 1;
            String label = s.getCount() == 1 ? "" : this.shortCounts ? shortCount(s.getCount()) : String.valueOf(s.getCount());
            ctx.renderItem(s, sx, sy);
            ctx.renderItemDecorations(font, s, sx, sy, label);
         }
      }
   }

   /** The empty tooltip line standing for the preview. */
   public static final class Line implements Component, FormattedCharSequence, TooltipImageLine {
      private static final List<Component> NONE = new ArrayList<>();
      private final Preview preview;

      Line(Preview preview) {
         this.preview = preview;
      }

      @Override
      public ClientTooltipComponent image() {
         return this.preview;
      }

      @Override
      public Style getStyle() {
         return Style.EMPTY;
      }

      @Override
      public ComponentContents getContents() {
         return PlainTextContents.EMPTY;
      }

      @Override
      public List<Component> getSiblings() {
         return NONE;
      }

      @Override
      public FormattedCharSequence getVisualOrderText() {
         return this;
      }

      @Override
      public boolean accept(FormattedCharSink sink) {
         return StringDecomposer.iterateFormatted(this, this.getStyle(), sink);
      }
   }
}
