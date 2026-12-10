package com.example.baritoneai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Appel minimal à l'API Chat Completions d'OpenAI (sans dépendance externe). */
public final class OpenAiClient {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final String SYSTEM_PROMPT = """
            Tu pilotes le bot Baritone d'un joueur Minecraft. Réponds UNIQUEMENT avec un objet JSON :
            {"say": "courte phrase pour le joueur", "commands": ["commande1", "commande2"]}
            Règles :
            - Les commandes sont des commandes Baritone SANS le préfixe '#'.
            - Commandes autorisées : goto, goal, path, thisway, come, surface, top, mine, tunnel, farm,
              explore, find, follow, build, wp, stop, cancel, pause, resume, eta, proc, blacklist.
            - Exemples : "goto 100 64 -200", "mine 32 iron_ore", "follow player Steve", "wp save base", "stop".
            - Utilise les noms de blocs Minecraft en anglais (diamond_ore, oak_log...).
            - Maximum %d commandes. Si la demande est impossible ou floue, renvoie "commands": [] et explique dans "say".
            - Ne renvoie jamais de texte hors du JSON.
            """;

    private OpenAiClient() {}

    public static CompletableFuture<JsonObject> ask(String userInstruction, String gameState) {
        AiConfig cfg = AiConfig.get();
        if (cfg.apiKey == null || cfg.apiKey.isBlank()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Aucune clé API. Utilisez : @ai key <votre_clé>"));
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", cfg.model);
        body.addProperty("temperature", 0.2);
        JsonObject format = new JsonObject();
        format.addProperty("type", "json_object");
        body.add("response_format", format);

        JsonArray messages = new JsonArray();
        messages.add(message("system", SYSTEM_PROMPT.formatted(cfg.maxCommandsPerRequest)));
        messages.add(message("user", "État du jeu :\n" + gameState + "\n\nDemande : " + userInstruction));
        body.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder(URI.create(cfg.endpoint))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + cfg.apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(resp -> {
            if (resp.statusCode() / 100 != 2) {
                throw new IllegalStateException("OpenAI a répondu HTTP " + resp.statusCode()
                        + (resp.statusCode() == 401 ? " (clé API invalide)" : ""));
            }
            JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
            String content = root.getAsJsonArray("choices").get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString();
            return JsonParser.parseString(content).getAsJsonObject();
        });
    }

    private static JsonObject message(String role, String content) {
        JsonObject m = new JsonObject();
        m.addProperty("role", role);
        m.addProperty("content", content);
        return m;
    }
}
