package com.astra.styles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Which sky effects are on (all off to begin with; the Sky Effects module is the master switch) and the time override. */
public final class SkyConfig {
    public static boolean skyShooting;
    public static boolean skyShower;
    public static boolean skyAurora;
    public static boolean skyMilky;
    public static boolean skyTwinkle;
    public static boolean skyComet;
    public static boolean skyConstellations;
    public static boolean skyBlood;
    public static boolean skyFireworks;
    public static boolean skySleigh;
    public static boolean skySnow;
    public static boolean skyPlanet;
    public static boolean skyNebula;
    public static boolean skyLanterns;
    public static boolean skyHalo;
    /** Time of day shown instead of the real one (ticks, -1 = off); the preview sets 18000 for a moment. */
    public static int timeOverride = -1;
    private static boolean loaded;

    private SkyConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("sky_effects.json");
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }

        loaded = true;
        try {
            if (Files.isRegularFile(file())) {
                JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
                skyShooting = o.has("shooting") && o.get("shooting").getAsBoolean();
                skyShower = o.has("shower") && o.get("shower").getAsBoolean();
                skyAurora = o.has("aurora") && o.get("aurora").getAsBoolean();
                skyMilky = o.has("milky") && o.get("milky").getAsBoolean();
                skyTwinkle = o.has("twinkle") && o.get("twinkle").getAsBoolean();
                skyComet = o.has("comet") && o.get("comet").getAsBoolean();
                skyConstellations = o.has("constellations") && o.get("constellations").getAsBoolean();
                skyBlood = o.has("blood") && o.get("blood").getAsBoolean();
                skyFireworks = o.has("fireworks") && o.get("fireworks").getAsBoolean();
                skySleigh = o.has("sleigh") && o.get("sleigh").getAsBoolean();
                skySnow = o.has("snow") && o.get("snow").getAsBoolean();
                skyPlanet = o.has("planet") && o.get("planet").getAsBoolean();
                skyNebula = o.has("nebula") && o.get("nebula").getAsBoolean();
                skyLanterns = o.has("lanterns") && o.get("lanterns").getAsBoolean();
                skyHalo = o.has("halo") && o.get("halo").getAsBoolean();
            }
        } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Couldn't read the sky effects: {}", e.toString());
        }
    }

    public static synchronized void save() {
        JsonObject o = new JsonObject();
        o.addProperty("shooting", skyShooting);
        o.addProperty("shower", skyShower);
        o.addProperty("aurora", skyAurora);
        o.addProperty("milky", skyMilky);
        o.addProperty("twinkle", skyTwinkle);
        o.addProperty("comet", skyComet);
        o.addProperty("constellations", skyConstellations);
        o.addProperty("blood", skyBlood);
        o.addProperty("fireworks", skyFireworks);
        o.addProperty("sleigh", skySleigh);
        o.addProperty("snow", skySnow);
        o.addProperty("planet", skyPlanet);
        o.addProperty("nebula", skyNebula);
        o.addProperty("lanterns", skyLanterns);
        o.addProperty("halo", skyHalo);
        try {
            Files.createDirectories(file().getParent());
            com.astra.AtomicIo.writeString(file(), o.toString(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Couldn't save the sky effects: {}", e.toString());
        }
    }
}
