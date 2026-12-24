package com.astra.studio.ui;

import com.astra.studio.preview.PreviewTextures;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ItemIcons {
   public static boolean stacksReady() {
      return true;
   }

   public static void draw(GuiGraphics ctx, Item item, int x, int y) {
      if (stacksReady()) {
         ctx.renderItem(new ItemStack(item), x, y);
      } else {
         PreviewTextures.Lookup l = PreviewTextures.itemIcon(null, BuiltInRegistries.ITEM.getKey(item).getPath());
         if (l.ready()) {
            PreviewTextures.Tex t = l.tex();
            int s = t.width();
            ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), x, y, 0.0F, 0.0F, 16, 16, s, s, t.width(), t.height());
         }
      }
   }

   public static String name(Item item) {
      return stacksReady() ? new ItemStack(item).getHoverName().getString() : Component.translatable(item.getDescriptionId()).getString();
   }

   private ItemIcons() {
   }
}
