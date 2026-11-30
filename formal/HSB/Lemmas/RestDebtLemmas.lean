import HSB.Transitions

/-!
# Layer 3: Linear Rest, Nutrition Dawn & Speed Scaling Helper Lemmas
-/

namespace HSB.Lemmas

theorem takeDamageWithCause_rest (s : GameState) (amt : Nat) (c : DeathCause) :
    (takeDamageWithCause s amt c).rest = s.rest := by
  unfold takeDamageWithCause
  split
  · rfl
  · dsimp only
    split <;> rfl

theorem applyDawnNutrition_rest (s : GameState) :
    (applyDawnNutrition s).rest = s.rest := by
  unfold applyDawnNutrition
  split
  · exact takeDamageWithCause_rest s dawnZeroNutritionDamage .starvation
  · rfl

theorem applyDawnRest_rest (s : GameState) (ticks : Nat) :
    (applyDawnRest s ticks).rest = applyRestAtDawn s.rest ticks := by
  unfold applyDawnRest
  dsimp only
  rw [applyDawnNutrition_rest]
  split
  · exact takeDamageWithCause_rest { s with rest := applyRestAtDawn s.rest ticks } dawnZeroRestDamage .sleepDeprivation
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

theorem tempWellbeing_anti_mono_dist (t1 t2 : Nat)
    (hDist : tempDistFromNeutral t2 ≤ tempDistFromNeutral t1) :
    tempWellbeing t1 ≤ tempWellbeing t2 := by
  unfold tempWellbeing maxBar
  omega

theorem walkBarFactorPct_mono (b1 b2 : Nat) (hLe : b1 ≤ b2) :
    walkBarFactorPct b1 ≤ walkBarFactorPct b2 := by
  unfold walkBarFactorPct maxBar
  have hMin : min b1 200 ≤ min b2 200 := by omega
  have hMul : min b1 200 * 15 ≤ min b2 200 * 15 := Nat.mul_le_mul_right 15 hMin
  have hDiv : min b1 200 * 15 / 200 ≤ min b2 200 * 15 / 200 := Nat.div_le_div_right hMul
  omega

theorem miningBarFactorPct_mono (b1 b2 : Nat) (hLe : b1 ≤ b2) :
    miningBarFactorPct b1 ≤ miningBarFactorPct b2 := by
  unfold miningBarFactorPct maxBar
  have hMin : min b1 200 ≤ min b2 200 := by omega
  have hMul : min b1 200 * 20 ≤ min b2 200 * 20 := Nat.mul_le_mul_right 20 hMin
  have hDiv : min b1 200 * 20 / 200 ≤ min b2 200 * 20 / 200 := Nat.div_le_div_right hMul
  omega

theorem walkSpeedPct_mono (hp1 hp2 r1 r2 n1 n2 h1 h2 t1 t2 : Nat)
    (hhp : hp1 ≤ hp2) (hr : r1 ≤ r2) (hn : n1 ≤ n2) (hh : h1 ≤ h2)
    (ht : tempDistFromNeutral t2 ≤ tempDistFromNeutral t1) :
    walkSpeedPct hp1 r1 n1 h1 t1 ≤ walkSpeedPct hp2 r2 n2 h2 t2 := by
  unfold walkSpeedPct
  have f0 := walkBarFactorPct_mono (hp1 * 10) (hp2 * 10) (Nat.mul_le_mul_right 10 hhp)
  have f1 := walkBarFactorPct_mono r1 r2 hr
  have f2 := walkBarFactorPct_mono n1 n2 hn
  have f3 := walkBarFactorPct_mono h1 h2 hh
  have f4 := walkBarFactorPct_mono (tempWellbeing t1) (tempWellbeing t2) (tempWellbeing_anti_mono_dist t1 t2 ht)
  have m01 := Nat.mul_le_mul f0 f1
  have m012 := Nat.mul_le_mul m01 f2
  have m0123 := Nat.mul_le_mul m012 f3
  have m01234 := Nat.mul_le_mul m0123 f4
  exact Nat.div_le_div_right m01234

theorem miningSpeedPct_mono (hp1 hp2 r1 r2 n1 n2 h1 h2 t1 t2 : Nat)
    (hhp : hp1 ≤ hp2) (hr : r1 ≤ r2) (hn : n1 ≤ n2) (hh : h1 ≤ h2)
    (ht : tempDistFromNeutral t2 ≤ tempDistFromNeutral t1) :
    miningSpeedPct hp1 r1 n1 h1 t1 ≤ miningSpeedPct hp2 r2 n2 h2 t2 := by
  unfold miningSpeedPct
  have f0 := miningBarFactorPct_mono (hp1 * 10) (hp2 * 10) (Nat.mul_le_mul_right 10 hhp)
  have f1 := miningBarFactorPct_mono r1 r2 hr
  have f2 := miningBarFactorPct_mono n1 n2 hn
  have f3 := miningBarFactorPct_mono h1 h2 hh
  have f4 := miningBarFactorPct_mono (tempWellbeing t1) (tempWellbeing t2) (tempWellbeing_anti_mono_dist t1 t2 ht)
  have m01 := Nat.mul_le_mul f0 f1
  have m012 := Nat.mul_le_mul m01 f2
  have m0123 := Nat.mul_le_mul m012 f3
  have m01234 := Nat.mul_le_mul m0123 f4
  exact Nat.div_le_div_right m01234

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
