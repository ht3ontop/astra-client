package com.astra;

import java.util.UUID;
import net.minecraft.network.chat.Component;

/**
 * What Astra remembers about a living entity's render state while the frame is drawn (owner, wings, hat size,
 * nametag extras, 3D skin layer parts). The game makes a new render state for every entity every frame: these used
 * to be WeakHashMaps keyed by the state (an entry, a lock and GC clean-up per entity per frame); now they are fields
 * on the state itself (AstraRenderStateMixin). The static helpers take any object and act like a map without it.
 */
public interface AstraRenderState {
   UUID astra$owner();

   void astra$setOwner(UUID owner);

   Cosmetics.Cosmetic astra$wings();

   void astra$setWings(Cosmetics.Cosmetic wings);

   WingMotion.Pose astra$wingPose();

   void astra$setWingPose(WingMotion.Pose pose);

   /** NaN = no own hat size. */
   float astra$hatScale();

   void astra$setHatScale(float scale);

   boolean astra$tagCarrier();

   void astra$setTagCarrier(boolean carrier);

   float astra$tagLift();

   void astra$setTagLift(float lift);

   Component astra$totemLine();

   void astra$setTotemLine(Component line);

   /** 3D skin layers: the outer layer parts drawn in 3D (bits, 0 = none). */
   int astra$skinTake();

   void astra$setSkinTake(int take);

   /** Which player this render state belongs to this frame (set in HatMixin), or null. */
   static UUID owner(Object state) {
      return state instanceof AstraRenderState s ? s.astra$owner() : null;
   }

   static void setOwner(Object state, UUID owner) {
      if (state instanceof AstraRenderState s) {
         s.astra$setOwner(owner);
      }
   }

   static Cosmetics.Cosmetic wings(Object state) {
      return state instanceof AstraRenderState s ? s.astra$wings() : null;
   }

   static WingMotion.Pose wingPose(Object state) {
      return state instanceof AstraRenderState s ? s.astra$wingPose() : null;
   }

   static float hatScale(Object state) {
      return state instanceof AstraRenderState s ? s.astra$hatScale() : Float.NaN;
   }
}
