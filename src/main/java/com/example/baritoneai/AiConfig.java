package com.example.baritoneai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Config stockée dans .minecraft/config/baritone_ai.json (la clé reste sur votre machine). */
public final class AiConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("baritone_ai.json");

    public String apiKey = "";
    public String model = "gpt-4o-mini";
    public String endpoint = "https://api.openai.com/v1/chat/completions";
    public int maxCommandsPerRequest = 5;

    private static AiConfig instance;

    public static AiConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static AiConfig load() {
        try {
            if (Files.exists(FILE)) {
                AiConfig c = GSON.fromJson(Files.readString(FILE), AiConfig.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            BaritoneAiMod.LOGGER.warn("Lecture de la config impossible : {}", e.toString());
        }
        AiConfig c = new AiConfig();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            BaritoneAiMod.LOGGER.warn("Écriture de la config impossible : {}", e.toString());
        }
    }
}
