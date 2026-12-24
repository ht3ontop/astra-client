package com.astra.mixin;

import com.astra.ServerTags;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Search box at the top of the multiplayer list: filters by name, address and tag. */
@Mixin(JoinMultiplayerScreen.class)
public abstract class ServerSearchMixin extends Screen {
   @Shadow
   protected ServerSelectionList serverSelectionList;
   @Shadow
   private ServerList servers;
   @Unique
   private EditBox astra$search;
   @Unique
   private static final int ASTRA$ROW = 20;

   protected ServerSearchMixin(Component title) {
      super(title);
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   private void astra$fresh(Screen last, CallbackInfo ci) {
      ServerTags.query = "";
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void astra$addSearch(CallbackInfo ci) {
      this.astra$search = new EditBox(this.font, this.width / 2 - 100, 0, 200, 16, Component.literal("Search servers"));
      this.astra$search.setMaxLength(60);
      this.astra$search.setValue(ServerTags.query);
      this.astra$search.setHint(Component.literal("Search servers (name, address, tag)…").withStyle(ChatFormatting.DARK_GRAY));
      this.astra$search.setResponder(t -> {
         ServerTags.query = t;
         if (this.serverSelectionList != null && this.servers != null) {
            this.serverSelectionList.updateOnlineServers(this.servers);
            this.serverSelectionList.setScrollAmount(0.0);
         }
      });
      this.addRenderableWidget(this.astra$search);
      this.astra$layout();
   }

   @Inject(method = "repositionElements", at = @At("TAIL"))
   private void astra$place(CallbackInfo ci) {
      this.astra$layout();
   }

   /** The list gives up its top row for the search box. */
   @Unique
   private void astra$layout() {
      if (this.astra$search == null || this.serverSelectionList == null) {
         return;
      }

      ServerSelectionList l = this.serverSelectionList;
      if (l.getHeight() > ASTRA$ROW * 3) {
         int top = l.getY();
         l.updateSizeAndPosition(l.getWidth(), l.getHeight() - ASTRA$ROW, l.getX(), top + ASTRA$ROW);
         this.astra$search.setY(top + 2);
      }
   }

   /** For the game test. */
   @Unique
   public EditBox astra$searchBox() {
      return this.astra$search;
   }
}
