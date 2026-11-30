# HSB (Harsh Survival Bars) — Formal Specification in Lean 4

A layered, dependency-free (zero Mathlib) Lean 4 formal model of HSB's gameplay rules and cross-feature invariants.

## 4-Layer Architecture

1. **Layer 1 — `HSB/State.lean`**: Core data types, scaled integer constants (bars in tenths `0..200` for `0.0..20.0`, ambient climate in thousandths `0..1000`), and derived read-only queries.
2. **Layer 2 — `HSB/Transitions.lean`**: Pure transition functions (`attemptHeal`, `takeDamage`, `eatFood`, `drinkCleanWater`, `drinkDirtyWater`, `attemptSleep`, `reloadCheckpoint`, etc.) unified under `step : GameState → HSBAction → GameState`.
3. **Layer 3 — `HSB/Lemmas/`**: Internal arithmetic and case-splitting proof helpers.
4. **Layer 4 — `HSB/Specs/`**: Human-readable top-level theorems grouped by feature. Review only `HSB/Specs/*.lean` to audit every mod guarantee without proof clutter:
   - `HealthSpec.lean` — zero healing, monotonic health, Ghost immunity, locked Hard/Tiny settings
   - `TemperatureSpec.lean` — Celsius mapping, HUD indicator thresholds, water cooling bounds, two-tailed symmetry & `<= 2.0` / `>= 18.0` critical threshold
   - `HydrationFoodSpec.lean` — full-bar guards, `+1` Nutrition per food, Dawn `-1 HP` starvation with Death Screen cause, instant `0` Hydration death, raw food poisoning, Sneak+RClick dirty water protection
   - `ThermometerSpec.lean` — Celsius HUD exclusivity; F3 & 3D Temperature debug overlays permanently disabled
   - `RestAndSleepSpec.lean` — night-only sleep (Dusk→Dawn), linear real-life Dawn Rest formula (8h baseline, 0h all-nighter), Dawn `-2 HP` sleep deprivation with Death Screen cause, unified 5-bar walk/mining speed scaling & parity, equal Ground/Bed rest, fatal outdoor night sleep
   - `CheckpointSpec.lean` — auto initial spawn save, Bed-only overwrite, Death/Ghost-only reload (SP), shared all-in-bed checkpoint & single-death world rollback (co-op MP)

## Running the Proof Check

Install Lean 4 via [elan](https://github.com/leanprover/elan), then from `formal/`:

```bash
lake build
```

If `lake build` succeeds with exit code `0`, every cross-feature invariant in `HSB/Specs/*.lean` holds across all states. If a proposed feature change breaks an existing theorem, Lean points directly to the violated feature contract.
