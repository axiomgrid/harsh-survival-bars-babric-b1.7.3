import HSB.Transitions

/-!
# Layer 3: Linear Rest, Night Sleep & Speed Scaling Helper Lemmas
-/

namespace HSB.Lemmas

theorem applyDawnRest_rest (s : GameState) (ticks : Nat) :
    (applyDawnRest s ticks).rest = applyRestAtDawn s.rest ticks := by
  unfold applyDawnRest
  dsimp only
  split
  · unfold takeDamage
    dsimp only
    split
    · rfl
    · split <;> rfl
  · rfl

theorem applyRestAtDawn_le_max (rest ticks : Nat) (hLe : rest ≤ maxBar) :
    applyRestAtDawn rest ticks ≤ maxBar := by
  unfold applyRestAtDawn maxBar restThresholdTenths
  split <;> omega

theorem applyRestAtDawn_mono_ticks (rest t1 t2 : Nat) (hLe : t1 ≤ t2) :
    applyRestAtDawn rest t1 ≤ applyRestAtDawn rest t2 := by
  unfold applyRestAtDawn maxBar restThresholdTenths
  have hDiv : t1 / 100 ≤ t2 / 100 := Nat.div_le_div_right hLe
  split <;> split <;> omega

theorem walkSpeedPct_bounds (rest : Nat) :
    50 ≤ walkSpeedPct rest ∧ walkSpeedPct rest ≤ 100 := by
  unfold walkSpeedPct maxBar
  omega

theorem miningSpeedPct_bounds (rest : Nat) :
    40 ≤ miningSpeedPct rest ∧ miningSpeedPct rest ≤ 100 := by
  unfold miningSpeedPct maxBar
  omega

theorem walkSpeedPct_mono (r1 r2 : Nat) (hLe : r1 ≤ r2) :
    walkSpeedPct r1 ≤ walkSpeedPct r2 := by
  unfold walkSpeedPct maxBar
  have hMin : min r1 200 ≤ min r2 200 := by omega
  have hMul : min r1 200 * 50 ≤ min r2 200 * 50 := Nat.mul_le_mul_right 50 hMin
  have hDiv : min r1 200 * 50 / 200 ≤ min r2 200 * 50 / 200 := Nat.div_le_div_right hMul
  omega

theorem miningSpeedPct_mono (r1 r2 : Nat) (hLe : r1 ≤ r2) :
    miningSpeedPct r1 ≤ miningSpeedPct r2 := by
  unfold miningSpeedPct maxBar
  have hMin : min r1 200 ≤ min r2 200 := by omega
  have hMul : min r1 200 * 60 ≤ min r2 200 * 60 := Nat.mul_le_mul_right 60 hMin
  have hDiv : min r1 200 * 60 / 200 ≤ min r2 200 * 60 / 200 := Nat.div_le_div_right hMul
  omega

theorem ground_and_bed_same_rest_aux (s : GameState) :
    (attemptSleep s .ground).rest = (attemptSleep s .bed).rest := by
  unfold attemptSleep
  by_cases hAlive : s.status ≠ .alive
  · simp [hAlive]
  · by_cases hBlocked : s.world.isNether = true ∨ isNightTime s.world.timeOfDay = false
    · simp [hAlive, hBlocked]
    · by_cases hFatal : (s.world.outdoors && sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay)) = true
      · simp [hAlive, hBlocked, hFatal]
      · by_cases hW : (applyDawnRest s (nightSleepTicks s.world.timeOfDay)).status ≠ .alive <;>
          simp [hAlive, hBlocked, hFatal, hW]

theorem ground_and_bed_same_health_aux (s : GameState) :
    (attemptSleep s .ground).health = (attemptSleep s .bed).health := by
  unfold attemptSleep
  by_cases hAlive : s.status ≠ .alive
  · simp [hAlive]
  · by_cases hBlocked : s.world.isNether = true ∨ isNightTime s.world.timeOfDay = false
    · simp [hAlive, hBlocked]
    · by_cases hFatal : (s.world.outdoors && sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay)) = true
      · simp [hAlive, hBlocked, hFatal]
      · by_cases hW : (applyDawnRest s (nightSleepTicks s.world.timeOfDay)).status ≠ .alive <;>
          simp [hAlive, hBlocked, hFatal, hW]

end HSB.Lemmas
