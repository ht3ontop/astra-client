package com.astra.gui;

import com.astra.Category;
import com.astra.CustomLooks;
import com.astra.MenuTheme;
import com.astra.Variant;
import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Looks › Add Item / an added item's page. Without an open item: every item of the game in a grid with
 * a search, a click adds it to the Looks list. With one: its looks from your packs, like the other look
 * pages (original first), each with a small picture of the texture.
 */
final class CustomLooksPanel extends PanelBase {
   private static final Map<String, Identifier> PICTURES = new ConcurrentHashMap<>();
   private static final Map<String, int[]> SIZES = new ConcurrentHashMap<>();
   private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

   /** Low Memory Mode: lets go of every picture (they load again when needed). Game thread. */
   public static void freeMemory() {
      var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
      PICTURES.values().forEach(tm::release);
      PICTURES.clear();
      LOADING.clear();
   }
   private EditBox search;
   private String query = "";
   private int scroll;
   private final Glide pickGlide = new Glide();
   private final Glide lookGlide = new Glide();
   private List<Item> allItems;

   CustomLooksPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      if (CustomLooks.opened == null) {
         this.search = this.field(this.x + 1, this.y + 20, this.w - 2, "Search items...", this.query, 40);
         this.search.setResponder(s -> {
            this.query = s;
            this.scroll = 0;
            this.pickGlide.jump(0);
         });
      } else {
         this.search = null;
      }
   }

   private List<Item> items() {
      if (this.allItems == null) {
         this.allItems = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).toList();
      }

      String q = this.query.trim().toLowerCase(Locale.ROOT);
      if (q.isEmpty()) {
         return this.allItems;
      }

      List<Item> out = new ArrayList<>();
      for (Item i : this.allItems) {
         if (new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(q) || BuiltInRegistries.ITEM.getKey(i).getPath().contains(q)) {
            out.add(i);
         }
      }

      return out;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      String open = CustomLooks.opened;
      if (open == null) {
         this.drawPicker(ctx, mx, my);
      } else {
         this.drawItem(ctx, mx, my, open);
      }
   }

   private void drawPicker(GuiGraphics ctx, int mx, int my) {
      this.text(ctx, "Add an item to your looks", this.x, this.y + 4, MenuTheme.text());
      List<Item> list = this.items();
      int top = this.y + 42;
      int cols = Math.max(1, this.w / 20);
      int rows = Math.max(1, (this.bottom - top) / 20);
      int maxScroll = Math.max(0, (list.size() + cols - 1) / cols - rows);
      this.scroll = Math.max(0, Math.min(this.scroll, maxScroll));
      Item hovered = null;
      List<String> added = CustomLooks.items();
      // Smooth scrolling: item rows glide, cut off at the edges of the grid.
      int drawn = this.beginList(ctx, this.pickGlide, this.scroll, 20, top, top + rows * 20);
      for (int i = drawn / 20 * cols; i < list.size() && i < (drawn / 20 + rows + 1) * cols; i++) {
         Item it = list.get(i);
         int ix = this.x + i % cols * 20;
         int iy = top + i / cols * 20 - drawn;
         String id = BuiltInRegistries.ITEM.getKey(it).toString();
         boolean hover = over(mx, my, ix, iy, 19, 19) && this.inList(my);
         boolean have = added.contains(id);
         roundBox(ctx, ix, iy, 19, 19, have ? AstraScreen.withAlpha(MenuTheme.accent(), 110) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         ctx.renderItem(new ItemStack(it), ix + 2, iy + 2);
         if (hover) {
            hovered = it;
            HoverSound.hover("additem:" + id);
         }

         this.hit(ix, iy, 19, 19, () -> this.add(id));
      }

      this.endList(ctx);
      if (list.isEmpty()) {
         this.text(ctx, "No item matches", this.x, top + 4, MenuTheme.subtext());
      }

      if (hovered != null) {
         ctx.setTooltipForNextFrame(this.font, new ItemStack(hovered).getHoverName(), mx, my);
      }
   }

   private void add(String id) {
      CustomLooks.add(id);
      CustomLooks.opened = id;
      Set<String> taken = new java.util.HashSet<>();
      for (MenuShell.Module m : MenuShell.modules()) {
         if (m.group() != com.astra.Group.CUSTOM_LOOK) {
            taken.add(m.name());
         }
      }

      MenuShell.openedModule = CustomLooks.moduleName(id, taken);
      this.screen.rebuild();
   }

   private void drawItem(GuiGraphics ctx, int mx, int my, String id) {
      ItemStack stack = new ItemStack(CustomLooks.item(id));
      ctx.renderItem(stack, this.x, this.y);
      this.text(ctx, this.fit(stack.getHoverName().getString() + " looks", this.w - 120), this.x + 20, this.y + 4, MenuTheme.text());
      this.button(ctx, this.x + this.w - 96, this.y, 96, 16, "Remove from list", mx, my, false, () -> {
         CustomLooks.select(id, Variant.VANILLA_ID);
         CustomLooks.remove(id);
         CustomLooks.opened = null;
         this.screen.applyLooks();
         this.screen.rebuild();
      });
      List<Variant> variants = CustomLooks.variants(id);
      int top = this.y + 22;
      int rowH = 22;
      if (variants.size() <= 1 + 1 + com.astra.Styles.ALL.size()) {
         this.text(ctx, this.fit("None of your packs has its own texture for this item - colour styles only", this.w), this.x, top + 2, MenuTheme.subtext());
         top += 14;
      }

      String picked = CustomLooks.picked(id);
      int visible = Math.max(1, (this.bottom - top) / rowH);
      this.scroll = Math.max(0, Math.min(this.scroll, variants.size() - visible));
      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.lookGlide, this.scroll, rowH, top, top + visible * rowH);
      for (int i = drawn / rowH; i < variants.size() && i <= drawn / rowH + visible; i++) {
         Variant v = variants.get(i);
         int ry = top + i * rowH - drawn;
         boolean on = v.id.equals(picked) || v.isVanilla() && Variant.VANILLA_ID.equals(picked);
         boolean hover = over(mx, my, this.x, ry, this.w, 20) && this.inList(my);
         if (hover) {
            HoverSound.hover("look:" + id + ":" + v.id);
         }

         roundBox(ctx, this.x, ry, this.w, 20, on ? AstraScreen.withAlpha(MenuTheme.accent(), 100) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         Identifier pic = this.picture(id, v);
         if (pic != null) {
            int[] s = SIZES.get(id + "|" + v.id);
            int fw = s[0];
            int fh = Math.min(s[1], s[0]);
            Gui.region(ctx, pic, this.x + 3, ry + 2, 16, 16, 0.0F, 0.0F, fw, fh, s[0], s[1]);
         } else if (v.isVanilla()) {
            ctx.renderItem(stack, this.x + 3, ry + 2);
         }

         this.text(ctx, this.fit(v.name, this.w / 2 - 24), this.x + 24, ry + 6, MenuTheme.text());
         this.text(ctx, this.fit(v.source == null ? "" : v.source, this.w / 2 - 60), this.x + this.w / 2, ry + 6, MenuTheme.subtext());
         if (on) {
            this.text(ctx, "✔ in use", this.x + this.w - 52, ry + 6, 0xFF7CE38B);
         } else {
            this.button(ctx, this.x + this.w - 50, ry + 2, 46, 16, "Use", mx, my, true, () -> {
               CustomLooks.select(id, v.isVanilla() ? Variant.VANILLA_ID : v.id);
               this.screen.applyLooks();
            });
         }
      }

      this.endList(ctx);
   }

   /** A small picture of the look's texture (loaded in the background; null until ready). */
   private Identifier picture(String item, Variant v) {
      if (v.isVanilla()) {
         return null;
      }

      String key = item + "|" + v.id;
      Identifier have = PICTURES.get(key);
      if (have != null || !LOADING.add(key)) {
         return have;
      }

      Thread t = new Thread(() -> {
         for (Category.Target target : CustomLooks.targets(item)) {
            try {
               NativeImage img = v.loadImage(target);
               if (img != null) {
                  Minecraft.getInstance().execute(() -> {
                     Identifier id = Identifier.fromNamespaceAndPath("astra", "custom_look/" + Integer.toHexString(key.hashCode()));
                     SIZES.put(key, new int[]{img.getWidth(), img.getHeight()});
                     Minecraft.getInstance().getTextureManager().register(id, Gui.dynamicTexture("custom look", img));
                     PICTURES.put(key, id);
                  });
                  return;
               }
            } catch (Exception ignored) {
               // no picture for this target: try the next
            }
         }
      }, "Astra look picture");
      t.setDaemon(true);
      t.start();
      return null;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * (CustomLooks.opened == null ? 2 : 1));
      return true;
   }
}
