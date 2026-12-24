package com.astra.mixin;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Crash fix (CompletionException: ConcurrentModificationException in getPlayerInfoIgnoreCase).
 * A player head known only by name (Astra's badges and head icons, server skulls) is resolved on a background
 * thread: LocalPlayerResolver walks the tab list's HashMap there while the game thread adds / removes players
 * from it, and the iterator throws. Off the game thread the walk now retries on a change, and gives up (no match,
 * so the name is looked up online as usual) instead of crashing the game. On the game thread nothing changes.
 */
@Mixin(ClientPacketListener.class)
public abstract class PlayerInfoLookupMixin {
   @Shadow
   @Final
   private Map<UUID, PlayerInfo> playerInfoMap;

   @Inject(method = "getPlayerInfoIgnoreCase", at = @At("HEAD"), cancellable = true)
   private void astra$offThreadLookup(String name, CallbackInfoReturnable<PlayerInfo> cir) {
      if (Minecraft.getInstance().isSameThread()) {
         return;
      }

      for (int attempt = 0; attempt < 4; attempt++) {
         try {
            List<PlayerInfo> infos = new ArrayList<>(this.playerInfoMap.values());
            for (PlayerInfo info : infos) {
               if (info != null && info.getProfile().name().equalsIgnoreCase(name)) {
                  cir.setReturnValue(info);
                  return;
               }
            }

            cir.setReturnValue(null);
            return;
         } catch (ConcurrentModificationException | ArrayIndexOutOfBoundsException | NullPointerException e) {
            // the tab list changed while it was copied: try again
            Thread.onSpinWait();
         }
      }

      cir.setReturnValue(null);
   }
}
