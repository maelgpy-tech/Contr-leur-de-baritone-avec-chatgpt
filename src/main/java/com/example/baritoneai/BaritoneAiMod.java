package com.example.baritoneai;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Set;

/**
 * Utilisation dans le chat :
 *   @ai key sk-...        -> enregistre la clé OpenAI
 *   @ai model gpt-4o      -> change de modèle
 *   @ai stop              -> arrêt immédiat de Baritone (sans appeler l'IA)
 *   @ai va chercher 32 de fer et reviens à la base
 */
public class BaritoneAiMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("baritone_ai");
    private static final String PREFIX = "@ai ";

    /** Liste blanche : seules ces commandes Baritone peuvent être lancées par l'IA. */
    private static final Set<String> ALLOWED = Set.of(
            "goto", "goal", "path", "thisway", "come", "surface", "top", "mine", "tunnel", "farm",
            "explore", "find", "follow", "build", "wp", "stop", "cancel", "pause", "resume",
            "eta", "proc", "blacklist");

    @Override
    public void onInitializeClient() {
        AiConfig.get();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.startsWith(PREFIX) && !message.equals("@ai")) return true;
            handle(message.length() > 3 ? message.substring(PREFIX.length()).trim() : "");
            return false; // ne pas envoyer au serveur
        });
    }

    private void handle(String input) {
        if (input.isEmpty()) {
            info("Usage : @ai <demande> | @ai key <clé> | @ai model <nom> | @ai stop");
            return;
        }
        String lower = input.toLowerCase(Locale.ROOT);

        if (lower.equals("stop")) {
            runBaritone("stop");
            info("Baritone arrêté.");
            return;
        }
        if (lower.startsWith("key ")) {
            AiConfig.get().apiKey = input.substring(4).trim();
            AiConfig.get().save();
            info("Clé API enregistrée (config/baritone_ai.json).");
            return;
        }
        if (lower.startsWith("model ")) {
            AiConfig.get().model = input.substring(6).trim();
            AiConfig.get().save();
            info("Modèle : " + AiConfig.get().model);
            return;
        }

        info("Réflexion…");
        OpenAiClient.ask(input, describeState()).whenComplete((json, err) ->
                Minecraft.getInstance().execute(() -> {
                    if (err != null) {
                        Throwable t = err.getCause() != null ? err.getCause() : err;
                        info("Erreur : " + t.getMessage());
                        return;
                    }
                    apply(json);
                }));
    }

    private void apply(JsonObject json) {
        if (json.has("say")) info(json.get("say").getAsString());
        if (!json.has("commands") || !json.get("commands").isJsonArray()) return;

        JsonArray cmds = json.getAsJsonArray("commands");
        int max = AiConfig.get().maxCommandsPerRequest;
        int count = 0;
        for (JsonElement el : cmds) {
            if (count++ >= max) break;
            String cmd = el.getAsString().trim();
            if (cmd.startsWith("#")) cmd = cmd.substring(1).trim();
            String name = cmd.split("\\s+")[0].toLowerCase(Locale.ROOT);
            if (!ALLOWED.contains(name)) {
                info("Commande refusée : " + cmd);
                continue;
            }
            info("> #" + cmd);
            runBaritone(cmd);
        }
    }

    private void runBaritone(String command) {
        try {
            IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
            baritone.getCommandManager().execute(command);
        } catch (Throwable t) {
            info("Baritone indisponible : " + t.getMessage());
        }
    }

    private String describeState() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return "(pas de joueur)";
        return "Position : %.0f %.0f %.0f\nDimension : %s\nVie : %.0f/20\nFaim : %d/20\nMain : %s".formatted(
                p.getX(), p.getY(), p.getZ(),
                p.level().dimension().identifier(),
                p.getHealth(),
                p.getFoodData().getFoodLevel(),
                p.getMainHandItem().getHoverName().getString());
    }

    private void info(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[AI] " + text));
    }
}
