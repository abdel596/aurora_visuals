package dev.aurora.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Tiny JSON config saved in .minecraft/config/aurora-visuals.json */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static int theme = 0;

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aurora-visuals.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if (o.has("theme")) theme = o.get("theme").getAsInt();
            if (o.has("features")) {
                JsonObject feats = o.getAsJsonObject("features");
                for (Feature ft : Feature.values()) {
                    if (feats.has(ft.name())) ft.enabled = feats.get(ft.name()).getAsBoolean();
                }
            }
        } catch (Exception e) {
            AuroraClient.LOG.warn("Could not read config, using defaults", e);
        }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("theme", theme);
            JsonObject feats = new JsonObject();
            for (Feature ft : Feature.values()) feats.addProperty(ft.name(), ft.enabled);
            o.add("features", feats);
            Files.writeString(file(), GSON.toJson(o));
        } catch (Exception e) {
            AuroraClient.LOG.warn("Could not save config", e);
        }
    }
}
