package com.astra.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the account switcher swap the signed-in account (these fields are final in Minecraft). */
@Mixin(Minecraft.class)
public interface MinecraftClientAccessor {
   @Mutable
   @Accessor("user")
   void astra$setUser(User user);

   @Mutable
   @Accessor("userApiService")
   void astra$setUserApiService(UserApiService api);

   @Mutable
   @Accessor("profileKeyPairManager")
   void astra$setProfileKeys(ProfileKeyPairManager keys);

   /** Minecraft's own idea of who you are (skin, name for the title screen and the wardrobe): new on a switch. */
   @Mutable
   @Accessor("profileFuture")
   void astra$setProfileFuture(CompletableFuture<com.mojang.authlib.yggdrasil.ProfileResult> profile);

   @Mutable
   @Accessor("userPropertiesFuture")
   void astra$setUserProperties(CompletableFuture<UserApiService.UserProperties> props);
}
