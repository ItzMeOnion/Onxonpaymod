# Onxon's Race to 1B

A client-side Fabric mod for Minecraft Java **1.21.11** (DonutSMP): a full-screen race dashboard with a live balance, a top-10 payments leaderboard, recent payments, a progress bar to one billion, and tiered payment celebrations.

Client-only. It sends no packets and changes no server data.

## Build with GitHub Actions

1. Create a new GitHub repository and upload the contents of this ZIP (keep the folder structure, including `gradlew`, `gradle/` and `.github/`).
2. Open the **Actions** tab. The **Build** workflow runs on every push, or use **Run workflow**.
3. When it finishes, open the run and download the **onxons-race-to-1b** artifact. It contains the mod JAR from `build/libs/`.
4. Put the JAR in your `mods/` folder with Fabric Loader 0.20.1+ and Fabric API for 1.21.11.

The workflow runs `./gradlew clean build` on Java 21. Make sure `gradlew` is executable in git: `git update-index --chmod=+x gradlew`.

## Controls

- **Right Shift**: open the dashboard. The key can be changed in Controls under "Onxon's Race to 1B".
- **Esc**: close the dashboard.

## Settings

Click **Settings** in the dashboard. Settings are saved when you close the screen, to `config/onxons_race_to_1b.json`. Payment history is in `config/onxons_race_to_1b_payments.json`.

You can change the title and subtitle, snow density and speed, notification position and duration, the goal, which panels show, each celebration layer, and each tier (T1 to T9).

## Balance and payment detection

- **Balance** is read from the sidebar scoreboard, the same text you see on screen. It is never estimated. If it cannot be read, the dashboard shows "Balance unavailable".
- **Payments** are detected from chat lines that match a regular expression (`paymentPattern`). The default pattern is a placeholder. DonutSMP's exact message format must be checked and set in Settings, under "Payment chat pattern". Only lines that match are recorded.
- **Manual entry** is always available: click **+ Log Payment** in the dashboard and enter the player name and amount, for example `250000`, `5m` or `1.2b`.

## Tiers

| Amount | Tier |
| --- | --- |
| $100,000+ | Gold payment |
| $500,000+ | Golden rush |
| $1,000,000+ | Diamond drop |
| $5,000,000+ | Thunder payment |
| $10,000,000+ | Titan payment |
| $50,000,000+ | Legendary payment |
| $100,000,000+ | Mythic payment |
| $500,000,000+ | Mythical payment |
| $1,000,000,000+ | One billion milestone |

Milestones at $100M, $250M, $500M, $750M, $900M, $999M and $1B each trigger one celebration when they are first reached.

## Project layout

- `src/client/java/com/onxon/race1b/`: mod source
  - `RaceTo1BMod`: entrypoint, keybind, HUD and event wiring
  - `balance/`: sidebar balance reader and milestone checks
  - `payments/`: chat detection and the single payment recording path
  - `data/`: payment and milestone storage (JSON)
  - `fx/`: snow, celebrations, notifications and sounds
  - `ui/`: dashboard, manual entry, settings and drawing helpers
- `src/main/resources/fabric.mod.json`: mod metadata
- `.github/workflows/build.yml`: CI build

## Known limits

- Payment history is one shared file, not one per account. If you play on more than one account, the history mixes.
- The rounded-corner look is approximated with square panels, bevels and glows, because Minecraft's GUI has no rounded-rectangle primitive.
- The first CI run is the real compile check. Check the Actions log if it fails.
