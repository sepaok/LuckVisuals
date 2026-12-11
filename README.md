# Luck Visuals (autor: sepa_ok)

Zielono-czarny mod wizualny dla Fabric 1.21.11 (mapowania Mojang), napisany od zera.

## Funkcje (v0.1)
- ClickGUI (Right Shift): przeciągany panel z przełącznikami i podpowiedziami
- Watermark (nazwa, ping, FPS), koordynaty
- Hit Marker po trafieniu, licznik combo
- Własny baner "GAME OVER" na ekranie śmierci

## Budowanie
Wymagane: JDK 21 i Gradle 8.12+ (albo wygeneruj wrapper: `gradle wrapper`).

    gradle build

Gotowy plik: `build/libs/luckvisuals-0.1.0.jar` (wrzuć do `mods/` razem z Fabric API).


## Budowanie bez instalowania niczego (GitHub Actions)
1. Załóż puste repo na GitHubie i wrzuć do niego całą zawartość tego folderu (razem z `.github`).
2. Wejdź w zakładkę **Actions** → przebieg "Build jar" → na dole **Artifacts** → pobierz `LuckVisuals-jar`.
3. W środku jest `luckvisuals-0.1.0.jar` (pomiń plik `-sources`, jeśli się pojawi).
