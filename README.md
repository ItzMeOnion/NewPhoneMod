# Hand Phone (Fabric, Minecraft 1.21.11)

Press **P** (rebindable under Controls > Hand Phone) to pull up a phone on the right-hand side of the screen. The game keeps running behind it. Press P again or Esc to close.

## Apps
- **Calc** — working calculator (buttons or keyboard digits, Enter = `=`, Backspace)
- **Snake** — arrow keys or the on-screen d-pad, R restarts
- **Flappy** — tap or Space/Up to flap
- **Chess** — you are white; tap a piece, then a highlighted square. Full rules (check, castling, en passant, promotion to queen). Bot plays black. The bot's strength is set in **Settings > Chess bot ELO** (400–2400, in steps of 100). Low ELO bots sometimes play random moves; strong bots search 3 moves ahead, so the top end is roughly club-to-strong-amateur level, not Stockfish.
- **Messages** — pre-written threads; type a reply and press Enter
- **Calls** — fake incoming/outgoing call with a running timer
- **Settings** — tap to cycle wallpapers and phone case colours

## Build
1. Install JDK 21.
2. `./gradlew build` (or `gradle build` if you don't have the wrapper)
3. Jar is in `build/libs/`. Put it in `mods/` with Fabric Loader 0.18.x and Fabric API for 1.21.11.

Versions live in `gradle.properties`. Check them against https://fabricmc.net/develop before building.

## Known limits
- The phone is drawn as a panel on the right side, not a model in your right hand. A real held-in-hand model needs a custom item model or first-person arm rendering, which is a separate piece of work.
- Wallpaper and case choices reset when you close the game.
- Chess bot searches only 3 moves deep, so it can miss long plans.
- Snake and Flappy are simple and not balanced.
