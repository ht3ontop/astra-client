package com.astra.studio.hit;

import com.astra.studio.emote.Pose;
import com.astra.studio.online.OnlineCosmetics;

public interface HurtProgress {
   float astra$getHurtProgress();

   void astra$setHurtProgress(float var1);

   boolean astra$isSelf();

   void astra$setSelf(boolean var1);

   boolean astra$hidden();

   void astra$setHidden(boolean var1);

   int astra$shieldTint();

   void astra$setShieldTint(int var1);

   OnlineCosmetics.Remote astra$remote();

   void astra$setRemote(OnlineCosmetics.Remote var1);

   Pose.Shot astra$emote();

   void astra$setEmote(Pose.Shot var1);
}
