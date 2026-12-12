# Luck Visuals (autor: sepa_ok)

Zielono-czarny mod wizualny dla Fabric 1.21.11 (mapowania Mojang), napisany od zera.

## Funkcje (v0.3)
- ClickGUI (Right Shift): szklane panele, animacje, rozmyte tło, wyszukiwarka, przewijanie; LPM włącza moduł, PPM rozwija ustawienia
- Combat: Hit Marker, Damage Numbers, Hit Particles, Hit Bubbles, Target ESP (4 tryby), Kill Effect (5 stylów), Shark Kill (rekin wyskakuje z ziemi i zjada cel), Kill Explosion (wybuch + piorun), Totem Pop
- HUD: HUD Style, Watermark, Koordynaty, Target HUD, Potions, Cooldowns, Combo, Dynamic Island, Crosshair, Cooldown Ring, Cinematic Bars
- World: Jump Circles, Jump Particles, Ambient Particles, Trails, Halo, China Hat, Atmosphere
- Sound: Hit Sounds (6 dźwięków, osobny dla krytyków)
- Client: Click GUI (akcent, blur), Death Screen
- Każdy moduł ma kilka–kilkanaście opcji; config zapisuje się sam w `config/luckvisuals.json`

## Budowanie
Wymagane: JDK 21 i Gradle 9.2+ (albo wygeneruj wrapper: `gradle wrapper`).

    gradle build

Gotowy plik: `build/libs/luckvisuals-0.1.0.jar` (wrzuć do `mods/` razem z Fabric API).


## Budowanie bez instalowania niczego (GitHub Actions)
1. Załóż puste repo na GitHubie i wrzuć do niego całą zawartość tego folderu (razem z `.github`).
2. Wejdź w zakładkę **Actions** → przebieg "Build jar" → na dole **Artifacts** → pobierz `LuckVisuals-jar`.
3. W środku jest `luckvisuals-0.1.0.jar` (pomiń plik `-sources`, jeśli się pojawi).
