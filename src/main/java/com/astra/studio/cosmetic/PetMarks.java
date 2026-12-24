package com.astra.studio.cosmetic;

final class PetMarks {
   private PetMarks() {
   }

   static int color(PetSkin.Spot s, Cosmetics.Mat mat) {
      int b = mat.base();
      String var3 = s.id();
      switch (var3) {
         case "pet_kitten":
            if (mat == WalkingPets.KITTEN) {
               return tabby(s, b, 0.78F);
            }
            break;
         case "pet_puppy":
            if (mat == WalkingPets.PUPPY) {
               if (s.group().equals("head") && s.x() > 0.3F && s.y() < -1.3F + rough(s, 0.8F) && s.z() < -1.2F + rough(s, 1.0F)) {
                  return WalkingPets.PUPPY_EAR.base();
               }

               if (s.group().equals("body") && s.y() < -0.7F + rough(s, 1.3F) && s.z() > -1.6F + rough(s, 1.6F) && s.z() < 2.4F + rough(s, 1.2F)) {
                  return dark(b, 0.8F);
               }
            }
            break;
         case "pet_fox":
            if (mat == TailsAndPets.FOX_FUR) {
               if (s.group().equals("body") && Math.abs(s.x()) < 0.8F + rough(s, 0.6F) && s.y() < -1.0F) {
                  return dark(b, 0.84F);
               }

               if (s.group().equals("t1") && s.z() > 1.6F + rough(s, 0.9F)) {
                  return TailsAndPets.FOX_INNER.base();
               }

               if (s.group().startsWith("leg") && s.y() > 0.9F + rough(s, 1.0F)) {
                  return TailsAndPets.FOX_TIP.base();
               }
            }
            break;
         case "pet_raccoon":
            if (mat == WalkingPets.RACCOON) {
               if (s.group().equals("body") && Math.abs(s.x()) < 1.0F + rough(s, 0.8F) && s.y() < -1.0F) {
                  return dark(b, 0.72F);
               }

               if (s.group().startsWith("leg") && s.y() > 1.6F + rough(s, 0.9F)) {
                  return dark(b, 0.6F);
               }

               if (s.group().equals("head") && s.front() && Math.abs(s.x()) < 0.4F) {
                  return dark(b, 0.6F);
               }
            }

            if (mat == WalkingPets.RACCOON_TAIL) {
               return Math.floorMod((int)Math.floor(s.pz() / 1.05F), 2) == 0 ? b : WalkingPets.RACCOON_MASK.base();
            }
            break;
         case "pet_bunny":
            if (mat == WalkingPets.BUNNY) {
               if (s.group().startsWith("bear") && s.y() < -2.9F + rough(s, 0.6F)) {
                  return dark(b, 0.66F);
               }

               if (s.group().equals("head") && s.front() && s.y() < -2.0F && Math.abs(s.x()) < 0.45F) {
                  return WalkingPets.BUNNY_LIGHT.base();
               }

               if (s.group().equals("body") && s.y() < -1.0F && Math.abs(s.x()) < 0.9F + rough(s, 0.9F)) {
                  return dark(b, 0.88F);
               }
            }
            break;
         case "pet_hedgehog":
            if (mat == WalkingPets.SPINES) {
               int v = Math.floorMod(Math.round(s.px() * 2.0F) + Math.round(s.pz() * 2.0F) * 2 + Math.round(s.py() * 2.0F), 5);
               return v == 0 ? mat.second() : (v == 1 ? mix(b, mat.second(), 0.45F) : (v == 3 ? dark(b, 0.75F) : b));
            }
            break;
         case "pet_reindeer":
            if (mat == WalkingPets.REINDEER) {
               if (s.group().equals("body") && !s.front() && s.y() < 0.4F && spots(s, 1.45F, 0.26F)) {
                  return WalkingPets.REINDEER_LIGHT.base();
               }

               if (s.group().equals("body") && Math.abs(s.x()) < 0.5F && s.top()) {
                  return dark(b, 0.78F);
               }

               if (s.group().startsWith("leg") && s.y() > 2.9F + rough(s, 0.8F)) {
                  return dark(b, 0.8F);
               }
            }
            break;
         case "pet_elephant":
            if (mat == WalkingPets.ELEPHANT) {
               if (s.group().startsWith("trunk") && wave(s.py(), 1.0F) < 0.45F && !s.top()) {
                  return dark(b, 0.86F);
               }

               if (s.group().equals("head") && s.front() && s.y() < -2.9F && wave(s.y(), 1.0F) < 0.5F && Math.abs(s.x()) < 1.0F) {
                  return dark(b, 0.9F);
               }
            }
            break;
         case "pet_hippo":
            if (mat == WalkingPets.HIPPO) {
               if ((s.group().equals("body") || s.group().startsWith("leg")) && s.py() > -4.2F + rough(s, 1.2F) && !s.top()) {
                  return mix(b, WalkingPets.HIPPO_PINK.base(), 0.4F);
               }

               if (s.group().equals("head") && s.front() && s.y() > -1.0F) {
                  return mix(b, WalkingPets.HIPPO_PINK.base(), 0.45F);
               }
            }
            break;
         case "pet_penguin":
            if (mat == WalkingPets.PENGUIN_WHITE && s.group().equals("body") && s.y() < -1.5F + rough(s, 0.8F)) {
               return -9846;
            }

            if (mat == WalkingPets.PENGUIN && s.nz() > 0) {
               return mix(b, -11904378, 0.35F);
            }
            break;
         case "pet_turtle":
            if (mat == WalkingPets.SHELL) {
               float u = wave(s.px() + 1.0F, 2.0F);
               float v = s.top() ? wave(s.pz() + 1.0F, 2.0F) : wave(s.ny() != 0 ? s.pz() : (s.side() ? s.pz() + 1.0F : s.px() + 1.0F), 2.0F);
               float e = s.top() ? Math.min(Math.min(u, 1.0F - u), Math.min(v, 1.0F - v)) : Math.min(v, 1.0F - v);
               return e < 0.2F ? dark(b, 0.66F) : (e > 0.3F ? mix(b, -6502310, 0.45F) : b);
            }

            if (mat == WalkingPets.TURTLE_SKIN && spots(s, 1.3F, 0.2F) && !s.front()) {
               return dark(b, 0.78F);
            }
            break;
         case "pet_dino":
            if (mat == WalkingPets.DINO && !s.group().startsWith("arm") && !s.group().equals("djaw")) {
               boolean back = !s.group().startsWith("t") && !s.group().equals("head") ? s.y() < -0.2F : s.y() < 0.0F;
               if (back && !s.front() && wave(s.pz() + 0.2F * s.y(), 2.1F) < 0.34F && !s.group().startsWith("leg")) {
                  return dark(b, 0.74F);
               }
            }
            break;
         case "pet_frog":
            if (mat == WalkingPets.FROG && !s.front() && s.group().matches("body|head|leg..") && spots(s, 1.7F, 0.27F)) {
               return dark(b, 0.72F);
            }
            break;
         case "pet_octopus":
            if (mat == WalkingPets.OCTO && s.group().equals("head") && !s.front() && s.y() < -1.0F && spots(s, 1.9F, 0.24F)) {
               return WalkingPets.OCTO_LIGHT.base();
            }
            break;
         case "pet_duck":
            if (mat == WalkingPets.DUCK_WING && s.side()) {
               return wave(s.y() + (s.z() > 1.5F ? 0.3F : 0.0F), 1.0F) < 0.45F ? dark(b, 0.86F) : b;
            }
            break;
         case "pet_bee":
            if (mat == TailsAndPets.BEE_BODY) {
               return (!(s.pz() > -0.4F) || !(wave(s.pz() + 0.4F, 1.9F) > 0.5F)) && !(s.pz() > 2.6F) ? b : -12966380;
            }
            break;
         case "pet_egg":
            if (mat == SeasonCosmetics.EGG_A) {
               float along = s.nx() != 0 ? s.pz() : s.px();
               if (s.ny() != 0) {
                  return s.n() > 0.8F ? -1 : b;
               }

               float y = s.y() + (s.group().equals("lid") ? 1.0F : 0.95F);
               if (y < 0.45F) {
                  return -1;
               }

               if (y < 1.5F) {
                  return Math.abs(wave(along, 1.5F) - 0.5F) * 1.6F + 0.55F > y - 0.1F ? b : -8054;
               }

               if (y < 1.95F) {
                  return -7677720;
               }

               return wave(along + 0.25F, 1.5F) < 0.34F && y > 2.2F && y < 2.75F ? -1 : b;
            }
            break;
         case "pet_crystal":
            if (mat == TailsAndPets.CRYSTAL) {
               float v = wave((s.nx() != 0 ? s.pz() : s.px()) * 0.8F + s.py() * 0.55F, 2.6F);
               return v < 0.16F ? mat.second() : (v < 0.42F ? mix(b, mat.second(), 0.4F) : (v > 0.8F ? dark(b, 0.72F) : b));
            }
            break;
         case "pet_ghost":
            if (mat == TailsAndPets.GHOST && !s.top()) {
               return mix(b, -6311182, Math.max(0.0F, Math.min(1.0F, (s.py() + rough(s, 0.7F) - 0.4F) / 2.8F)) * 0.75F);
            }
            break;
         case "pet_wisp":
            if (mat == TailsAndPets.WISP_CORE) {
               return mix(mat.second(), b, Math.min(1.0F, (Math.abs(s.px()) + Math.abs(s.py()) + Math.abs(s.pz())) / 3.6F + rough(s, 0.3F)));
            }
            break;
         case "pet_owl":
            if (mat == TailsAndPets.OWL_FACE && s.y() > 0.5F && s.group().equals("pet")) {
               return wave(s.y(), 1.0F) < 0.5F && wave(s.x() + (wave(s.y(), 2.0F) < 0.5F ? 0.5F : 0.0F), 1.0F) < 0.5F ? dark(b, 0.68F) : b;
            }

            if (mat == TailsAndPets.OWL && s.side() && s.group().startsWith("wing")) {
               return wave(s.y() + 0.3F * s.z(), 1.2F) < 0.35F ? mix(b, TailsAndPets.OWL_FACE.base(), 0.4F) : b;
            }
            break;
         case "pet_slime":
            if (mat == TailsAndPets.SLIME && !s.front() && spots(s, 1.9F, 0.14F)) {
               return mix(b, -1507368, 0.6F);
            }
            break;
         case "pet_dragon":
            if (mat == TailsAndPets.DRAKE && s.n() > 0.93F) {
               return mix(b, -2508545, 0.5F);
            }
            break;
         case "pet_squirrel":
            if (mat == ClimbingPets.SQUIRREL) {
               if (s.group().startsWith("t") && s.top() && Math.abs(s.x()) < 0.45F) {
                  return dark(b, 0.72F);
               }

               if (s.group().equals("t2") && s.z() > 1.0F + rough(s, 0.7F)) {
                  return mix(b, ClimbingPets.SQUIRREL_LIGHT.base(), 0.55F);
               }
            }
            break;
         case "pet_koala":
            if (mat == ClimbingPets.KOALA && (s.group().startsWith("arm") && s.z() < -1.9F || s.group().startsWith("leg") && s.z() < -1.2F)) {
               return dark(b, 0.72F);
            }
            break;
         case "pet_monkey":
            if (mat == MonkeyPet.MONKEY && s.group().equals("head") && s.top() && Math.abs(s.x()) < 0.6F) {
               return dark(b, 0.8F);
            }
            break;
         case "pet_capybara":
            if (mat == NewPets.CAPY) {
               if (s.group().equals("body") && s.y() < -1.2F + rough(s, 1.5F)) {
                  return dark(b, 0.82F);
               }

               if (s.group().startsWith("leg") && s.y() > 1.3F + rough(s, 1.0F)) {
                  return dark(b, 0.74F);
               }

               if (s.group().equals("head") && s.y() > -1.0F + rough(s, 0.6F) && !s.top()) {
                  return mix(b, -2510461, 0.4F);
               }
            }

            if (mat == NewPets.ORANGE) {
               return s.n() > 0.9F ? -15782 : b;
            }
            break;
         case "pet_axolotl":
            if (mat == NewPets.AXO && !s.front() && s.y() < 0.2F && s.group().matches("body|head|t0") && spots(s, 1.8F, 0.2F)) {
               return mix(b, NewPets.AXO_GILL.base(), 0.4F);
            }

            if (mat == NewPets.AXO_GILL && s.group().startsWith("t")) {
               return mix(b, NewPets.AXO.base(), wave(s.y() + s.z(), 1.0F) < 0.5F ? 0.35F : 0.6F);
            }
            break;
         case "pet_unicorn":
            if (mat == NewPets.UNI) {
               if (s.group().startsWith("leg")) {
                  return mix(b, -2505484, Math.max(0.0F, Math.min(1.0F, (s.y() - 0.8F + rough(s, 1.0F)) / 3.0F)) * 0.7F);
               }

               if (s.group().equals("body") && s.y() + rough(s, 0.8F) > 0.8F) {
                  return mix(b, -798748, 0.5F);
               }
            }

            for (Cosmetics.Mat hair : NewPets.MANE) {
               if (mat == hair) {
                  float v = wave(s.group().startsWith("t") ? s.x() + 0.25F : (s.side() ? s.pz() : s.px() + 0.25F), 1.5F);
                  return v < 0.34F ? dark(b, 0.86F) : (v > 0.66F ? mix(b, -1, 0.28F) : b);
               }
            }
            break;
         case "pet_lion":
            if (mat == NewPets.LION) {
               if (s.group().startsWith("leg")) {
                  return mix(b, NewPets.LION_LIGHT.base(), Math.max(0.0F, Math.min(1.0F, (s.y() - 1.2F + rough(s, 1.0F)) / 2.0F)) * 0.5F);
               }

               if (s.group().equals("body") && s.y() < -1.2F + rough(s, 0.8F)) {
                  return dark(b, 0.88F);
               }

               if (s.group().equals("head") && s.front() && s.y() > -1.5F + rough(s, 0.4F)) {
                  return mix(b, NewPets.LION_LIGHT.base(), 0.5F);
               }
            }

            if (mat != NewPets.LION_MANE && mat != NewPets.LION_MANE_LIGHT) {
               break;
            }

            boolean across = s.group().equals("mane") && Math.abs(s.x()) > Math.abs(s.y() + 1.6F);
            float v = wave((s.side() ? s.pz() : (across ? s.y() : s.x())) + 0.25F + (s.n() - 0.5F) * 0.5F, 1.5F);
            return v < 0.34F ? dark(b, 0.78F) : (v > 0.7F ? mix(b, -2057656, 0.3F) : b);
         case "pet_red_panda":
            if (mat == NewPets.RED) {
               if (s.group().matches("t[0-3]")) {
                  return wave(s.pz() + 0.6F, 2.4F) < 0.42F ? mix(b, -999286, 0.75F) : b;
               }

               if (s.group().equals("head") && s.front() && s.y() > -1.4F) {
                  float a = Math.abs(s.x());
                  return a > 0.9F && a < 1.7F ? dark(b, 0.8F) : NewPets.RED_WHITE.base();
               }

               if (s.group().equals("body") && Math.abs(s.x()) < 0.8F + rough(s, 0.8F) && s.top()) {
                  return dark(b, 0.84F);
               }
            }
            break;
         case "pet_shark":
            if (mat == NewPets.SHARK) {
               boolean trunk = s.group().matches("pet|head|tail0");
               if (trunk && s.y() + rough(s, 0.5F) > (s.group().equals("head") ? 0.2F : 0.45F) && !s.top()) {
                  return NewPets.SHARK_WHITE.base();
               }

               if (s.group().startsWith("fin") && s.ny() > 0) {
                  return NewPets.SHARK_WHITE.base();
               }

               if (trunk && s.top() && spots(s, 1.9F, 0.16F)) {
                  return mix(b, -4730654, 0.5F);
               }

               if (s.py() < -2.6F || s.group().startsWith("fin") && Math.abs(s.x()) > 1.9F) {
                  return dark(b, 0.82F);
               }
            }
            break;
         case "vip_wolf":
            if (mat.base() == -8616557) {
               if (s.group().startsWith("leg")) {
                  return mix(b, -2762014, Math.max(0.0F, Math.min(1.0F, (s.y() - 1.2F + rough(s, 1.1F)) / 2.2F)) * 0.7F);
               }

               if (s.group().equals("body")) {
                  float down = s.y() + rough(s, 1.4F);
                  return down < -1.1F ? mix(b, -11906722, 0.75F) : (down > 1.3F ? mix(b, -1117707, 0.5F) : b);
               }

               if (s.group().equals("head") && s.front() && s.y() > -1.9F + rough(s, 0.5F)) {
                  return mix(b, -1117707, 0.45F);
               }
            }
            break;
         case "vip_tiger":
            if (mat.base() == -1013204) {
               if (s.group().startsWith("leg")) {
                  if (wave(s.y() + 0.2F, 1.5F) < 0.26F && s.x() * s.nx() >= 0.0F && !s.front()) {
                     return -14017514;
                  }

                  return mix(b, -2328, Math.max(0.0F, Math.min(1.0F, (s.y() - 1.8F + rough(s, 0.8F)) / 2.2F)) * 0.6F);
               }

               if (s.group().equals("body") && s.y() + rough(s, 0.9F) > 1.2F) {
                  return mix(b, -2328, 0.6F);
               }

               if (s.group().equals("body") && s.y() < -1.4F) {
                  return mix(b, -3646960, 0.4F);
               }

               if (s.group().equals("head") && s.y() + rough(s, 0.5F) > 0.1F) {
                  return mix(b, -2328, 0.75F);
               }
            }
            break;
         case "vip_drache":
            if (mat.base() == -12965274) {
               float back = !s.group().equals("body") && !s.group().startsWith("t") ? 0.0F : -s.y();
               if (s.n() > 0.95F) {
                  return -5213953;
               }

               return back > 0.9F + rough(s, 0.8F) ? mix(b, -9551920, 0.35F) : b;
            }
            break;
         case "prem_pet_phoenix":
            if (mat.base() == -1552358 && s.group().equals("pet")) {
               return mix(b, -24530, Math.max(0.0F, Math.min(1.0F, (s.py() + rough(s, 1.2F) + 0.2F) / 2.4F)) * 0.8F);
            }
            break;
         case "bee_hat":
            if (mat == MoreCosmetics.BEE) {
               return wave(s.z() + 2.6F, 4.4F) < 0.45F && s.z() > -2.2F && !s.front() ? -12966380 : b;
            }

            if (mat == MoreCosmetics.BEE_WING) {
               return wave(s.x() * 0.9F + s.z() * 0.6F, 2.2F) < 0.25F ? -4203024 : b;
            }
            break;
         case "bear_hat":
            if (mat == MoreCosmetics.BEAR && s.front() && s.group().equals("main") && Math.abs(s.x()) < 0.5F && s.y() < -9.6F) {
               return dark(b, 0.82F);
            }
            break;
         case "fox_hat":
            if (mat == MoreCosmetics.FOX_ORANGE && s.y() > -11.2F) {
               if ((s.front() || s.side() && s.z() < -1.5F) && s.y() > -8.6F + rough(s, 0.5F) + (Math.abs(s.x()) < 1.5F && s.front() ? 9.0F : 0.0F)) {
                  return MoreCosmetics.SNOW.base();
               }

               if (s.front() && s.z() > -5.5F && Math.abs(s.x()) < 0.5F && s.y() < -9.4F) {
                  return dark(b, 0.82F);
               }
            }
            break;
         case "axolotl_hat":
            if (mat == MoreCosmetics.AXO && !s.front() && spots(s, 2.3F, 0.17F)) {
               return mix(b, MoreCosmetics.AXO_GILL.base(), 0.45F);
            }

            if (mat == MoreCosmetics.AXO_GILL) {
               return wave(s.x(), 1.0F) < 0.5F ? dark(b, 0.8F) : b;
            }
            break;
         case "chick_nest":
            if (mat == Cosmetics.STRAW_BRIM
               || mat == Cosmetics.STRAW_LIGHT && s.box().w() > 3.0F
               || mat == Cosmetics.STRAW
               || mat == Cosmetics.STRAW_STRAND && s.box().w() * s.box().d() > 10.0F) {
               boolean flat = s.ny() != 0;
               float ring = flat ? Math.max(Math.max(Math.abs(s.px()), Math.abs(s.pz())), (Math.abs(s.px()) + Math.abs(s.pz())) * 0.72F) : s.py();
               float alongx = flat ? (Math.abs(s.px()) > Math.abs(s.pz()) ? s.pz() : s.px()) : (s.side() ? s.pz() : s.px());
               int row = (int)Math.floor(ring / 1.5F);
               int step = Math.floorMod((int)Math.floor(alongx * 2.0F) + (int)Math.floor(wave(ring, 1.5F) * 3.0F) * ((row & 1) == 0 ? 1 : -1), 4);
               return step == 0 ? dark(b, 0.76F) : (step == 1 ? dark(b, 0.9F) : (step == 3 ? mix(b, -3912, 0.35F) : b));
            }

            if (mat == Cosmetics.HAT_BAND_DARK) {
               return !(s.y() < -7.7F) && !(s.y() > -6.9F) ? b : dark(b, 0.8F);
            }
            break;
         case "cat_tail":
            int part = s.group().charAt(1) - '0';
            return part != 7 && !(wave(s.z() + part * 1.35F, 2.2F) < 0.4F) ? mix(b, -7697764, 0.3F) : b;
         case "fox_tail":
            if (s.group().equals("t4") || s.group().equals("t3") && s.z() > 1.1F + rough(s, 1.2F)) {
               return Cosmetics.FUR_WHITE.base();
            }

            if (s.top() && Math.abs(s.x()) < 0.5F) {
               return dark(b, 0.82F);
            }
            break;
         case "wolf_tail":
            if (s.group().equals("t4") && s.z() > 0.3F + rough(s, 1.2F)) {
               return -12696756;
            }

            if (s.top() && Math.abs(s.x()) < 0.8F + rough(s, 0.6F)) {
               return dark(b, 0.68F);
            }

            if (s.ny() > 0) {
               return mix(b, -1117707, 0.5F);
            }
            break;
         case "dragon_tail":
            if (mat == TailsAndPets.SCALES) {
               return s.n() > 0.94F ? mix(b, -2049793, 0.5F) : b;
            }
            break;
         case "devil_tail":
            return s.group().equals("tip") ? mat.second() : (wave(s.z(), 0.75F) < 0.4F ? dark(b, 0.82F) : b);
         case "wolf_ears":
            if (mat == TailsAndPets.WOLF_FUR && s.y() < -3.6F + rough(s, 0.8F)) {
               return dark(b, 0.6F);
            }
            break;
         case "cat_ears":
            return mat == Cosmetics.FUR_DARK && s.n() > 0.8F ? mix(b, -7697764, 0.22F) : b;
      }

      return 0;
   }

   private static int tabby(PetSkin.Spot s, int b, float k) {
      String g = s.group();
      boolean on;
      if (g.equals("body")) {
         float way = Math.max(0.0F, s.y() + 1.7F) / 3.4F;
         on = wave(s.z() + 0.25F * (float)Math.sin(s.y() * 1.6F), 1.75F) < 0.42F - way * 0.34F || s.top() && Math.abs(s.x()) < 0.5F;
      } else if (g.startsWith("leg")) {
         on = wave(s.y(), 1.1F) < 0.4F;
      } else if (g.startsWith("t")) {
         on = wave(s.pz(), 1.5F) < 0.45F || s.pz() > 10.0F;
      } else if (g.equals("head") && s.front()) {
         on = s.y() < -2.4F && wave(Math.abs(s.x()) + 0.25F, 1.0F) < 0.5F && Math.abs(s.x()) < 1.8F || Math.abs(s.x()) > 1.7F && wave(s.y(), 1.0F) < 0.45F;
      } else if (g.equals("head") && s.top()) {
         on = s.z() < 0.0F && wave(Math.abs(s.x()) + 0.25F, 1.5F) < 0.4F;
      } else if (g.equals("head") && s.side()) {
         on = wave(s.y() + s.z() * 0.25F, 1.5F) < 0.38F;
      } else {
         on = false;
      }

      return on ? dark(b, k) : b;
   }

   private static float wave(float v, float step) {
      float f = v / step;
      return f - (float)Math.floor(f);
   }

   private static float rough(PetSkin.Spot s, float a) {
      return (s.n() - 0.5F) * a;
   }

   private static boolean spots(PetSkin.Spot s, float step, float size) {
      float a = s.top() ? s.px() : s.py();
      float b = s.pz();
      int r = (int)Math.floor(b / step);
      float fa = wave(a + (r & 1) * step / 2.0F, step) - 0.5F;
      float fb = wave(b, step) - 0.5F;
      return Math.abs(fa) < size && Math.abs(fb) < size;
   }

   private static int dark(int c, float k) {
      return 0xFF000000 | Math.round((c >> 16 & 0xFF) * k) << 16 | Math.round((c >> 8 & 0xFF) * (k * 0.97F)) << 8 | Math.round((c & 0xFF) * (k * 0.96F));
   }

   private static int mix(int a, int b, float t) {
      return ArtCapes.mix(a, b, t);
   }

   static PetSkin.Kind kind(String id, Cosmetics.Mat m) {
      if (m == WalkingPets.BROWN_EYE || m == WalkingPets.MOUTH) {
         return PetSkin.Kind.FLAT;
      } else if (m == WalkingPets.BLUSH) {
         return PetSkin.Kind.SKIN;
      } else if (m == WalkingPets.SHELL) {
         return PetSkin.Kind.SKIN;
      } else if (m == MoreCosmetics.AXO || m == MoreCosmetics.AXO_GILL || m == MoreCosmetics.AXO_CUFF) {
         return PetSkin.Kind.SKIN;
      } else if (m == TailsAndPets.WOLF_TAIL || m == MoreCosmetics.BEE_CUFF) {
         return PetSkin.Kind.FUR;
      } else if (m != MoreCosmetics.AXO_EYE && m != MoreCosmetics.AXO_MOUTH) {
         return switch (id) {
            case "pet_elephant", "pet_hippo", "pet_frog", "pet_octopus", "pet_turtle", "pet_snowman", "pet_penguin", "pet_axolotl", "pet_shark" -> m.pattern()
                  == Cosmetics.Pattern.NOISE
               ? PetSkin.Kind.SKIN
               : null;
            default -> null;
         };
      } else {
         return PetSkin.Kind.FLAT;
      }
   }
}
