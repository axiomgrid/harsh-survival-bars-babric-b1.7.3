# Changelog

All notable changes to **HSB (Harsh Survival Bars)** for Minecraft Beta 1.7.3 (Babric + StationAPI) are documented here.

## [1.0.0] - Initial Release

### Core Survival Mechanics
- **Five 20-Point Survival Bars:** Left HUD holds the 3 instant-lethal bars — Hardcore Health (zero healing), Water/Hydration (3 MC days, `0` = instant death, below Temperature), and Temperature (`0..20`, starts `10`). Right HUD holds the 2 endurance/speed-scaling bars — Nutrition (5 MC days linearly, `0` at Dawn = `-1 HP`) and Rest (`0..20`, linear Dawn model, `0` at Dawn = `-2 HP`).
- **Locked Hardcore Settings & No Debug Overlays:** Difficulty permanently locked to Hard (`3`), Render Distance permanently locked to Tiny (`3`) across options, video settings, and `<F>` fog toggle, and both the vanilla `F3` debug screen and 3D temperature debug screen are permanently disabled.
- **Smooth Biome Climate & Counterplay:** Uses Beta 1.7.3's smooth `BiomeSource.getBiomesInArea` temperature and rainfall maps plus Nether heat, altitude, shelter, rain, swimming, and heat blocks. Leather armor slows hazardous drift by 15% per piece (up to 60%); drinking water cools overheating by `-4` toward neutral `10`.
- **Craftable Thermometer Item:** Craftable Thermometer (`2 Glass` over `1 Redstone Dust`) unlocks the exclusive graduated Celsius HUD (`-20 C..50 C` Air, `32 C..42 C` Body) and chat readout.
- **Food, Meat Drops & Water Purification:** Every food item (and Cake slice) restores `+1` Nutrition (Raw Meat / Raw Fish deal `-1 HP`; Mushroom Stew restores `+1` Nutrition + full Hydration safely). Vanilla Raw/Cooked Porkchops are renamed to **Raw Meat** and **Cooked Meat**, and **Pigs, Sheep, Cows, Chickens, and Squid** all drop Raw Meat alongside their normal drops. Dirty water requires Sneak + Right-Click; water can be collected from sources, rain, or snow and purified shapelessly with Sand, Gravel, Wool, Charcoal, or Sugar — or boiled via Furnace (metal Water Bucket only).

### Realistic Linear Rest, Night Sleep & Speed Scaling
- **Night-Only Sleep (Bed or Ground):** Sleep at any time after dusk (`tod >= 12,000`) on the ground (`Z` or empty-hand Sneak+RClick) or in a Bed and wake at Dawn (`24,000`).
- **Real-Life Linear Dawn Formula:** `ΔRest = (ticksSlept - 8,000) / 1,000` (`+4` for 12h dusk-to-dawn, `0` for 8h baseline, `-8` for staying awake through Dawn).
- **Zero-Rest & Zero-Nutrition Dawn Penalties:** Reaching `0` Rest at Dawn after `< 8h` sleep or pulling an all-nighter inflicts `-2` HP (`Died of sleep deprivation at dawn`); being at `0` Nutrition at Dawn inflicts `-1` HP (`Died of starvation at dawn`).
- **Linear Speed Scaling Across All Five Survival Bars (Health, Rest, Nutrition, Hydration & Two-Tailed Temperature):** Every bar scales walking/swimming speed `85%..100%` (`44%..100%` combined) and block mining speed `80%..100%` (`33%..100%` combined). Temperature is two-tailed around neutral `10.0` with half-span `10.0` (`20 / 2`), and critical HUD shake/warnings trigger at `<= 2` / `>= 18` (half of the one-tailed `<= 4` margin).
- **Fatal Outdoor Sleep:** Sleeping outdoors overlapping night (`13,000..23,000`) causes a fatal attack in your sleep without overwriting your checkpoint.

### Checkpoints, Co-op Multiplayer & Verification
- **Single Death-Only World Checkpoint (`<world>/hsb_saves/sleep_save/`):** Auto-saved on initial spawn/startup and overwritten only on surviving Bed sleep.
  - **Singleplayer:** Reloadable upon death from the Death Screen (`Load Save...`) or Spectator Ghost ESC menu (`Respawn Save`), with optional 40-char tags.
  - **Co-op Multiplayer:** Authoritative StationAPI networking; one shared world checkpoint updated only when every online player across all dimensions sleeps in a Bed on the same night; any single player dying triggers a 3-second warning and live full-world rollback.
- **Death Memorial, 8 Custom Stats & Spectator Ghost View:** Non-destructive post-death exploration, `hardcore_memorial.txt`, and 6-page in-game Survival Guide.
- **Lean 4 Formal Model (`formal/`):** 4-layer dependency-free Lean 4 specification proving cross-feature gameplay invariants.
