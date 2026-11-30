import HSB.Lemmas.RestDebtLemmas

/-!
# Feature Spec 5: Realistic Linear Rest, Night Sleep, Dawn Penalty & Combined Speed Scaling

Top-level human-readable guarantees for the Rest, Nutrition Dawn, and Speed systems:
- Sleep at any time at night (`12,000 <= tod < 24,000`) on Ground or Bed, waking at Dawn.
- Linear real-life Rest delta relative to an 8-hour (`8,000`-tick) baseline (`1.0` Rest per hour).
- Staying awake through Dawn updates Rest identically to sleeping `0` hours (`-8.0` Rest).
- Reaching `0` Rest at Dawn (after `< 8h` sleep or no sleep) costs `2` HP (1 Heart) and records `sleepDeprivation` if fatal.
- Walking/swimming (`49%..100%`) and mining (`42%..100%`) speeds scale monotonically with BOTH Rest and Nutrition.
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

/-- Reaching 0 Rest at Dawn (with non-zero Nutrition) inflicts `2` HP (1 Heart) of damage, and records `sleepDeprivation` death cause if fatal. -/
theorem zero_rest_at_dawn_causes_health_loss_and_sleep_death_cause (s : GameState) (ticks : Nat)
    (hAlive : s.status = .alive) (hFed : s.nutrition > 0) (hShort : ticks < fullNightTicks)
    (hZero : applyRestAtDawn s.rest ticks = 0) :
    (applyDawnRest s ticks).health = s.health - dawnZeroRestDamage ∧
    (s.health ≤ dawnZeroRestDamage → (applyDawnRest s ticks).deathCause = .sleepDeprivation) := by
  have hNutNe : s.nutrition ≠ 0 := by omega
  by_cases hZeroHp : s.health - dawnZeroRestDamage = 0
  · refine ⟨?_, ?_⟩
    · unfold applyDawnRest takeDamageWithCause applyDawnNutrition
      simp [hZero, hShort, hAlive, hZeroHp]
    · intro _
      unfold applyDawnRest takeDamageWithCause applyDawnNutrition
      simp [hZero, hShort, hAlive, hZeroHp]
  · refine ⟨?_, ?_⟩
    · unfold applyDawnRest takeDamageWithCause applyDawnNutrition
      simp [hZero, hShort, hAlive, hZeroHp, hNutNe]
    · intro hFatal
      omega

/-- Sleeping outdoors when the sleep window overlaps night causes fatal permadeath (no nightmare mob). -/
theorem outdoor_night_sleep_is_fatal (s : GameState) (kind : SleepKind)
    (hAlive : s.status = .alive) (hNotNether : s.world.isNether = false)
    (hNight : isNightTime s.world.timeOfDay = true) (hOutdoors : s.world.outdoors = true)
    (hOverlaps : sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay) = true) :
    (attemptSleep s kind).status = .permadead ∧ (attemptSleep s kind).health = 0 := by
  unfold attemptSleep
  simp [hAlive, hNotNether, hNight, hOutdoors, hOverlaps]

/-- Walking and mining speeds scale monotonically across ALL FIVE survival bars
    (Health, Rest, Nutrition, Hydration, and two-tailed Temperature centered at `10.0`),
    with identical per-bar impact (`85%` walk / `80%` mining per bar) and symmetric cold/hot tails. -/
theorem walk_and_mining_speeds_scale_with_all_five_survival_bars
    (hp1 hp2 r1 r2 n1 n2 h1 h2 t1 t2 : Nat)
    (hhp : hp1 ≤ hp2) (hr : r1 ≤ r2) (hn : n1 ≤ n2) (hh : h1 ≤ h2)
    (ht : tempDistFromNeutral t2 ≤ tempDistFromNeutral t1) :
    (walkSpeedPct hp1 r1 n1 h1 t1 ≤ walkSpeedPct hp2 r2 n2 h2 t2 ∧
     miningSpeedPct hp1 r1 n1 h1 t1 ≤ miningSpeedPct hp2 r2 n2 h2 t2) ∧
    (walkSpeedPct 0 0 0 0 0 = 44 ∧ walkSpeedPct 0 0 0 0 maxBar = 44 ∧
     walkSpeedPct maxHealth maxBar maxBar maxBar neutralTemp = 100) ∧
    (miningSpeedPct 0 0 0 0 0 = 32 ∧ miningSpeedPct 0 0 0 0 maxBar = 32 ∧
     miningSpeedPct maxHealth maxBar maxBar maxBar neutralTemp = 100) := by
  refine ⟨⟨HSB.Lemmas.walkSpeedPct_mono hp1 hp2 r1 r2 n1 n2 h1 h2 t1 t2 hhp hr hn hh ht,
           HSB.Lemmas.miningSpeedPct_mono hp1 hp2 r1 r2 n1 n2 h1 h2 t1 t2 hhp hr hn hh ht⟩, ?_, ?_⟩
  · decide
  · decide

/-- Every single bar (Health, Rest, Nutrition, Hydration, or either tail of Temperature) imposes the exact same speed penalty
    at equal relative depletion (`10/20` on one-tailed bars = `5/20` or `15/20` on two-tailed Temperature). -/
theorem five_bars_have_symmetric_speed_parity :
    walkSpeedPct 0 maxBar maxBar maxBar neutralTemp = 85 ∧
    walkSpeedPct maxHealth 0 maxBar maxBar neutralTemp = 85 ∧
    walkSpeedPct maxHealth maxBar 0 maxBar neutralTemp = 85 ∧
    walkSpeedPct maxHealth maxBar maxBar 0 neutralTemp = 85 ∧
    walkSpeedPct maxHealth maxBar maxBar maxBar 0 = 85 ∧
    walkSpeedPct maxHealth maxBar maxBar maxBar maxBar = 85 ∧
    walkSpeedPct 10 maxBar maxBar maxBar neutralTemp = walkSpeedPct maxHealth 100 maxBar maxBar neutralTemp ∧
    walkSpeedPct maxHealth 100 maxBar maxBar neutralTemp = walkSpeedPct maxHealth maxBar maxBar maxBar 50 ∧
    walkSpeedPct maxHealth maxBar maxBar maxBar 50 = walkSpeedPct maxHealth maxBar maxBar maxBar 150 := by
  decide

end HSB.Specs.RestAndSleep
