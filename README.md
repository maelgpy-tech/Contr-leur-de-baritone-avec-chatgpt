# Baritone AI (Fabric, Minecraft 26.1.x, Java 25)

Pilote Baritone en langage naturel via l'API OpenAI.

## Prérequis
- JDK 25
- Un jar Baritone compatible avec votre version de Minecraft (API ou standalone), à placer dans `libs/` pour compiler
  et dans `.minecraft/mods/` pour jouer. Les builds officiels cabaletta ne couvrent pas 26.x : il faut un fork/port
  communautaire (ex. `dekrom/baritone`, `XMRhapsody0807/NewBaritone`).
- Fabric Loader >= 0.19.1 et Fabric API pour votre version.

## Compiler
```
gradle wrapper --gradle-version 9.4.0   # une seule fois (Gradle installé requis)
./gradlew build
```
Le jar est dans `build/libs/`. Copiez-le dans `.minecraft/mods/` avec Fabric API et Baritone.

## Utiliser (dans le chat du jeu)
- `@ai key sk-...`  : enregistre votre clé OpenAI (stockée dans `config/baritone_ai.json`)
- `@ai model gpt-4o` : change de modèle (défaut : gpt-4o-mini)
- `@ai stop` : arrête Baritone immédiatement, sans appel réseau
- `@ai va miner 32 fer puis reviens à la base` : l'IA traduit en commandes Baritone

## Sécurité
- Seules les commandes de la liste blanche (`ALLOWED` dans `BaritoneAiMod`) sont exécutées ; `#set` est exclu.
- Votre message `@ai ...` n'est jamais envoyé au serveur, donc votre clé n'apparaît pas dans le chat public.
- Si vous partagez le dossier `config/`, supprimez la clé avant.

## Attention
L'automatisation (Baritone) est interdite sur de nombreux serveurs multijoueurs : vérifiez le règlement avant
de l'utiliser hors solo ou serveur privé.
