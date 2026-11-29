import HSB.Lemmas.RestDebtLemmas

/-!
# Feature Spec 5: Realistic Linear Rest, Night Sleep, Dawn Penalty & Speed Scaling

Top-level human-readable guarantees for the overhauled Rest and Sleep system:
- Sleep at any time at night (`12,000 <= tod < 24,000`) on Ground or Bed, waking at Dawn.
- Linear real-life Rest delta relative to an 8-hour (`8,000`-tick) baseline (`1.0` Rest per hour).
- Staying awake through Dawn updates Rest identically to sleeping `0` hours (`-8.0` Rest).
- Reaching `0` Rest at Dawn (after `< 8h` sleep or no sleep) costs permanent Health (`-2` HP / 1 Heart).
- Walking/swimming (`50%..100%`) and mining (`40%..100%`) speeds scale linearly with Rest.
- Outdoors at night remains fatal (preserving prior outdoor sleep attack guarantee).
-/

namespace HSB.Specs.RestAndSleep

/-- Sleeping is blocked during daytime (`tod < 12,000`). -/
theorem cannot_sleep_during_daytime (s : GameState) (kind : SleepKind)
    (hDay : isNightTime s.world.timeOfDay = false) :
    attemptSleep s kind = s := by
  unfold attemptSleep
  by_cases hAlive : s.status ≠ .alive
  · simp [hAlive]
  · simp [hAlive, hDay]

/-- Sleeping is always blocked in the Nether. -/
theorem cannot_sleep_in_nether (s : GameState) (kind : SleepKind)
    (hNether : s.world.isNether = true) :
    attemptSleep s kind = s := by
  unfold attemptSleep
  by_cases hAlive : s.status ≠ .alive
  · simp [hAlive]
  · simp [hAlive, hNether]

/-- You can sleep at ANY time at night indoors (regardless of current Rest), waking at Dawn with linear Rest update. -/
theorem can_sleep_any_time_at_night_regardless_of_rest (s : GameState) (kind : SleepKind)
    (hAlive : s.status = .alive) (hNotNether : s.world.isNether = false)
    (hNight : isNightTime s.world.timeOfDay = true) (hIndoors : s.world.outdoors = false) :
    (attemptSleep s kind).rest = applyRestAtDawn s.rest (nightSleepTicks s.world.timeOfDay) := by
  unfold attemptSleep
  simp [hAlive, hNotNether, hNight, hIndoors]
  split
  · exact HSB.Lemmas.applyDawnRest_rest s (nightSleepTicks s.world.timeOfDay)
  · split <;> exact HSB.Lemmas.applyDawnRest_rest s (nightSleepTicks s.world.timeOfDay)

/-- Ground Sleep and Bed Sleep always produce the exact same Rest and Health outcome. -/
theorem ground_and_bed_sleep_produce_identical_rest_and_health (s : GameState) :
    (attemptSleep s .ground).rest = (attemptSleep s .bed).rest ∧
    (attemptSleep s .ground).health = (attemptSleep s .bed).health :=
  ⟨HSB.Lemmas.ground_and_bed_same_rest_aux s, HSB.Lemmas.ground_and_bed_same_health_aux s⟩

/-- The fewer hours slept below the 8-hour threshold, the lower Rest ends up at Dawn (linear monotonicity). -/
theorem sleeping_less_produces_lower_rest_at_dawn (rest t1 t2 : Nat) (hLe : t1 ≤ t2) :
    applyRestAtDawn rest t1 ≤ applyRestAtDawn rest t2 :=
  HSB.Lemmas.applyRestAtDawn_mono_ticks rest t1 t2 hLe

/-- Sleeping exactly the 8-hour baseline (`8,000` ticks) causes zero Rest loss. -/
theorem eight_hour_night_maintains_rest (rest : Nat) (hLe : rest ≤ maxBar) :
    applyRestAtDawn rest fullNightTicks = rest := by
  unfold applyRestAtDawn fullNightTicks restThresholdTenths maxBar
  omega

/-- Sleeping from Dusk to Dawn (`12,000` ticks = 12h) recovers `+4.0` Rest (`+40` tenths), capped at `20.0`. -/
theorem twelve_hour_night_recovers_four_rest (rest : Nat) :
    applyRestAtDawn rest 12000 = min maxBar (rest + 40) := by
  unfold applyRestAtDawn restThresholdTenths maxBar
  omega

/-- Staying awake until Dawn updates Rest and Health identically to sleeping 0 hours (`-8.0` Rest). -/
theorem dawn_without_sleep_equals_zero_hours_slept (s : GameState) (hAlive : s.status = .alive) :
    dawnWithoutSleep s = applyDawnRest s 0 ∧
    (dawnWithoutSleep s).rest = s.rest - 80 := by
  have hEq : dawnWithoutSleep s = applyDawnRest s 0 := by
    unfold dawnWithoutSleep
    simp [hAlive]
  refine ⟨hEq, ?_⟩
  rw [hEq, HSB.Lemmas.applyDawnRest_rest]
  unfold applyRestAtDawn restThresholdTenths
  simp

/-- Reaching 0 Rest at Dawn (from sleeping < 8h or pulling an all-nighter) inflicts `2` HP (1 Heart) of damage. -/
theorem zero_rest_at_dawn_causes_health_loss (s : GameState) (ticks : Nat)
    (hAlive : s.status = .alive) (hShort : ticks < fullNightTicks)
    (hZero : applyRestAtDawn s.rest ticks = 0) :
    (applyDawnRest s ticks).health = s.health - dawnZeroRestDamage := by
  unfold applyDawnRest
  dsimp only
  simp [hZero, hShort]
  unfold takeDamage
  simp [hAlive]
  split
  · omega
  · rfl

/-- Sleeping outdoors when the sleep window overlaps night causes fatal permadeath (no nightmare mob). -/
theorem outdoor_night_sleep_is_fatal (s : GameState) (kind : SleepKind)
    (hAlive : s.status = .alive) (hNotNether : s.world.isNether = false)
    (hNight : isNightTime s.world.timeOfDay = true) (hOutdoors : s.world.outdoors = true)
    (hOverlaps : sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay) = true) :
    (attemptSleep s kind).status = .permadead ∧ (attemptSleep s kind).health = 0 := by
  unfold attemptSleep
  simp [hAlive, hNotNether, hNight, hOutdoors, hOverlaps]

/-- Walking and mining speeds scale monotonically with Rest from `50% / 40%` at `0` Rest to `100% / 100%` at `20` Rest. -/
theorem walk_and_mining_speeds_scale_linearly_with_rest (r1 r2 : Nat) (hLe : r1 ≤ r2) :
    (walkSpeedPct r1 ≤ walkSpeedPct r2 ∧ miningSpeedPct r1 ≤ miningSpeedPct r2) ∧
    (walkSpeedPct 0 = 50 ∧ walkSpeedPct maxBar = 100) ∧
    (miningSpeedPct 0 = 40 ∧ miningSpeedPct maxBar = 100) := by
  refine ⟨⟨HSB.Lemmas.walkSpeedPct_mono r1 r2 hLe, HSB.Lemmas.miningSpeedPct_mono r1 r2 hLe⟩, ?_, ?_⟩
  · decide
  · decide

end HSB.Specs.RestAndSleep
