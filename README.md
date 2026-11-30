<p align="center">
  <img src="logo.png" alt="HSB (Harsh Survival Bars) Logo" width="180" />
</p>

# HSB (Harsh Survival Bars) — Babric + StationAPI Mod for Minecraft Beta 1.7.3

*Vibecoded by Lorenzo Granado*

A harsh wilderness-survival mod for Minecraft Beta 1.7.3 with **five survival bars**, **locked Hard difficulty & Tiny render distance**, **smooth biome temperature mechanics & craftable Thermometer**, **realistic linear Dawn Rest & speed scaling**, **water purification**, **single Death-only Bed checkpoints with co-op world rollback**, **custom Statistics**, an **in-game Survival Guide**, a **Death Memorial**, **non-destructive Spectator Ghost View**, and a **4-layer Lean 4 formal model**.

Download on **[Modrinth](https://modrinth.com/mod/harsh-survival-bars)** • See [`index.html`](index.html) ([live docs](https://axiomgrid.github.io/harsh-survival-bars-babric-b1.7.3/)) for the full tabbed documentation site with embedded sprites and an interactive Dawn Rest simulator.

## Key Features
1. **Five Survival Bars (All 20 pts / 10 Icons):**
   - **Left HUD (Instant-Lethal Bars):**
     - **Health (`h - 32`):** Angry dark-outlined Hardcore Hearts. Never regenerates or heals; all damage & poisoning permanently reduces current Health. Low Health also slows walking & mining speeds (same per-bar penalty as the other 4 bars).
     - **Water / Hydration (`h - 42`, shifts to `h - 52` underwater, below Temperature):** Drains over **3 Minecraft days** (`72,000` ticks / 1 real hour). Low Hydration linearly slows walking & mining speeds (same per-bar penalty as Rest & Nutrition), shakes/warns at `<= 4`, and reaching `0` **immediately kills you** (dehydration).
     - **Temperature (`h - 52`, shifts to `h - 62` underwater, above Water):** Starts at half (`10/20`) and reads Beta 1.7.3's smooth biome temperature + rainfall maps (`BiomeSource.getBiomesInArea`), plus Nether heat (`1.0`), so Tundra/Taiga are cold, Plains/Forest/Shrubland/Swampland/Seasonal Forest form a broad safe zone, Savanna is warm/borderline, and Desert/Nether overheat. Drifts proportionally below `0.35` or above `0.70` (~3 Minecraft hours / `3,000` ticks from `10` to `0` or `20` at maximum extreme without precautions). Leather Armor slows hazardous drift by 15% per piece (up to 60%), and drinking water cools overheating by 4 points toward neutral `10` (even when Hydration is full). Because Temperature is **two-tailed** around neutral `10.0`, its half-span is divided by 2 (`10.0` per tail): drifting cold or hot applies the exact same speed penalty (`1 - |T - 10| / 10`), and critical warning/HUD shake triggers at `<= 2` (cold) or `>= 18` (hot) — exact half of the `<= 4` one-tailed margin. A centered HUD indicator between Hearts and Drumsticks shows a Grey Circle (comfortable), Fire (overheating), or Snowflake (too cold). Craft a **Thermometer** (`2 Glass` stacked vertically over `1 Redstone Dust`) and hold it to reveal an exclusive precision **Celsius** scale (Air `-20.0 C` to `50.0 C` with cold/safe/hot zones & live needle, plus Body `32.0 C` to `42.0 C`; right-click to log a reading in chat). Reaching `0` (Hypothermia) or `20` (Heatstroke) **immediately kills you**.
   - **Right HUD (Dawn-Penalty Endurance Bars, shifted up 10px when wearing armor):**
     - **Nutrition (`h - 32`):** Drains linearly over **5 Minecraft days** (`120,000` ticks = `4.0` pts/day). Every food item (and Cake slice) restores **`+1` Nutrition** instead of Health (blocked at `20/20`). Raw & Cooked Porkchops are renamed to **Raw Meat** & **Cooked Meat**, and **Pigs, Sheep, Cows, Chickens, and Squid** all drop Raw Meat (alongside their normal Wool/Leather/Feather/Ink drops); eating Raw Meat or Raw Fish inflicts 1 Health poison damage. Low Nutrition linearly slows walking & mining speeds (just like Rest), and being at **`0` Nutrition at Dawn costs `-1` HP** (half a heart, showing *Died of starvation at dawn* on the Death Screen if fatal).
     - **Rest (`h - 42`):** Realistic cumulative sleep level (`0–20` pts / 10 Moons) updated linearly at Dawn relative to an 8-hour (`8,000`-tick) sleep baseline. Low Rest linearly slows walking & mining speeds, and reaching **`0` Rest at Dawn** after `< 8h` sleep or pulling an all-nighter costs **`-2` HP** (1 full Heart, showing *Died of sleep deprivation at dawn* on the Death Screen if fatal).
2. **Realistic Linear Night Sleep, Dawn Penalty, Speed Scaling & Fatal Outdoor Attacks:**
   - You can sleep at **any time at night** (`tod >= 12,000`, Dusk through Dawn) on the **Ground** (`Z` or empty-hand Sneak + Right-Click) or on a **Bed** regardless of your current Rest, and always wake up at **Dawn (`24,000`)** (integrating Nutrition, Hydration, and Temperature across the sleep window).
   - **Ground Sleep** and **Bed Sleep** produce the **exact same Rest update**; the difference is that **Bed Sleep** updates your single Death-only world checkpoint.
   - **Real-Life Linear Dawn Formula (`ΔRest = (ticksSlept - 8,000) / 1,000` = 1.0 Rest point per MC hour relative to 8h):**
     - `12h` (Dusk `12,000` → Dawn): **`+4.0` Rest** (+2 moons recovery)
     - `8h` (`16,000` / 10 PM → Dawn, baseline): **`0.0` Rest** (no loss)
     - `6h` (Midnight → Dawn): **`-2.0` Rest** | `4h`: **`-4.0` Rest** | `2h`: **`-6.0` Rest**
     - **`0h` (Dawn breaks without sleeping):** **`-8.0` Rest** (-4 moons — exact same formula as sleeping 0 hours!)
   - **Zero-Rest & Zero-Nutrition Dawn Penalties:** Reaching `0` Rest at Dawn (after sleeping `< 8h` or pulling an all-nighter) inflicts **`-2` permanent HP (`1` Heart)**; being at `0` Nutrition at Dawn inflicts **`-1` permanent HP (`0.5` Heart)**. Both display their exact cause on the Death Screen (*Died of sleep deprivation at dawn* / *Died of starvation at dawn*).
   - **Speed Scaling Tied Across All Five Survival Bars (Health, Rest, Nutrition, Hydration & Two-Tailed Temperature):** Every bar has equal per-bar weight — walking & swimming speed scale linearly `85%..100%` per bar (**`44%..100%`** combined), and block mining speed scales `80%..100%` per bar (**`33%..100%`** combined). Temperature uses half-span `10.0` (`20 / 2`) symmetrically around neutral `10.0` (`1 - |T - 10| / 10`), so `T = 5` or `15` equals `10/20` on Health/Rest/Nutrition/Hydration.
   - **Indoors (`!hasSkyLight`):** Always safe.
   - **Outdoors (`hasSkyLight`) overlapping night (`13,000–23,000`):** Fatal monster attack in your sleep — you die in your sleep and your previous checkpoint is untouched.
3. **Locked Hardcore Settings & Disabled Debug Overlays:**
   - **Difficulty** is permanently locked to **Hard (`3`)** (button disabled in Options).
   - **Render Distance** is permanently locked to **Tiny (`3`)** (button disabled in Video Settings; `F` fog key overridden).
   - **F3 & Temperature Debug Overlays Disabled:** Both the vanilla `F3` debug screen (coordinates, lagometer, entity IDs) and the 3D temperature debug overlay are permanently disabled — rely on the craftable **Thermometer** and compass/landmarks instead.
4. **Water Collection, Purification & Boiling:**
   - All dirty water drinking (empty hand on water source, Water Bucket, Dirty Water Bowl) requires **Sneak + Right-Click** while thirsty (restores Hydration to `20/20`, deals 1 Health damage). Normal Right-Click with a Water Bucket places water like vanilla.
   - Fill empty Bowls/Buckets from water sources, outdoors in **Rain**, or by crafting with **Snowballs / Snow Blocks**.
   - Purify dirty Water Buckets or Water Bowls shapelessly with **Sand, Gravel, any Wool, Charcoal, or Sugar**, or boil a metal **Water Bucket** in a **Furnace** (wooden Water Bowls excluded).
   - **Mushroom Stew** restores `+1` Nutrition AND full Hydration safely.
5. **World Save Files, In-Game Guide, Death Memorial, Statistics & Ghost View:**
   - **Death-Only Single World Checkpoint (Singleplayer & Multiplayer — `<world>/hsb_saves/sleep_save/`):**
     - **Singleplayer:** One full world snapshot auto-created on first spawn and overwritten only on Bed sleep; reloadable only upon death (`Death Screen → Load Save...` or `Spectator Ghost ESC → Respawn Save`).
     - **Multiplayer (Co-op Shared World Checkpoint & Automatic Rollback):** Dedicated Babric servers run all survival bars, Hard difficulty lock, Sleep Debt, and ground sleep authoritatively via StationAPI networking (`HardcoreNetworking`). There is **one shared world checkpoint** auto-saved at server world startup and overwritten **only when every online player sleeps in a Bed on the same night** and survives (if anyone sleeps on the ground, is in the Nether, or dies during sleep, the checkpoint is not updated). If **any single player dies**, the server broadcasts a 3-second warning, cleanly disconnects clients, restores `<world>/hsb_saves/sleep_save/` (world chunks, Nether, `level.dat`, and all `players/*.dat`), and hot-reloads the world live so everyone can immediately reconnect to the restored checkpoint.
   - **Survival Guide** (6 pages + live stats) in both the **ESC Pause Menu** (directly above *Save and quit to title*) and the **Title Screen**.
   - **Death Memorial Summary** displayed on the Death Screen and saved to `hardcore_memorial.txt` in the world folder without altering world saves.
   - **8 Custom Survival Statistics** displayed in `Statistics → General`.
   - **Spectator Ghost View** replaces Respawn on the Death Screen (`Space` up, `Shift` down, no inside-block overlay, ignored by hostile mobs/spiders, no item drop/pickup or world interaction).

## Building the `.jar` (Windows PowerShell, Java 17)
```powershell
$env:JAVA_HOME = (Get-ChildItem ".gradle-local\jdk17" -Directory | Select-Object -First 1).FullName
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\.gradle-local\gradle-8.10.2\bin\gradle.bat build --no-daemon
```
Copy `build/libs/harsh-survival-bars-b1.7.3-1.0.0.jar` into your Babric Beta 1.7.3 `mods/` folder alongside **StationAPI**.

## Formal Verification (Lean 4)
A 4-layer, dependency-free Lean 4 formal specification of HSB's gameplay invariants lives in [`formal/`](formal/README.md) (`HSB/State.lean` → `HSB/Transitions.lean` → `HSB/Lemmas/` → `HSB/Specs/`). Run `lake build` inside `formal/` to verify all cross-feature contracts.
