# Luck Visuals (autor: sepa_ok)

Zielono-czarny mod wizualny dla Fabric 1.21.11 (mapowania Mojang), napisany od zera.

## Funkcje (v0.2)
- ClickGUI (Right Shift): panele kategorii (Combat, HUD, World, Sound, Client); LPM włącza moduł, PPM rozwija ustawienia (suwaki, przełączniki, tryby); config zapisuje się sam
- Combat: Hit Marker, Hit Particles, Kill Effect, Target Ring
- HUD: Watermark, Koordynaty, Target HUD, Potions, Cooldowns, Combo Counter, Dynamic Island
- World: Jump Circles
- Sound: Hit Sounds
- Client: Death Screen (własny baner, 3 napisy do wyboru)

## Budowanie
Wymagane: JDK 21 i Gradle 9.2+ (albo wygeneruj wrapper: `gradle wrapper`).

    gradle build

Gotowy plik: `build/libs/luckvisuals-0.1.0.jar` (wrzuć do `mods/` razem z Fabric API).


## Budowanie bez instalowania niczego (GitHub Actions)
1. Załóż puste repo na GitHubie i wrzuć do niego całą zawartość tego folderu (razem z `.github`).
2. Wejdź w zakładkę **Actions** → przebieg "Build jar" → na dole **Artifacts** → pobierz `LuckVisuals-jar`.
3. W środku jest `luckvisuals-0.1.0.jar` (pomiń plik `-sources`, jeśli się pojawi).
