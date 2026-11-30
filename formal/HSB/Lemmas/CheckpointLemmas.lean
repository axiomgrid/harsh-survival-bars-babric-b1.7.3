import HSB.Transitions

/-!
# Layer 3: Checkpoint Save & Reload Helper Lemmas
-/

namespace HSB.Lemmas

theorem takeDamageWithCause_preserves_checkpoint (s : GameState) (amt : Nat) (c : DeathCause) :
    (takeDamageWithCause s amt c).checkpoint = s.checkpoint := by
  unfold takeDamageWithCause
  split
  · rfl
  · dsimp only
    split <;> rfl

theorem takeDamage_preserves_checkpoint (s : GameState) (amt : Nat) :
    (takeDamage s amt).checkpoint = s.checkpoint :=
  takeDamageWithCause_preserves_checkpoint s amt .general

theorem applyDawnNutrition_preserves_checkpoint (s : GameState) :
    (applyDawnNutrition s).checkpoint = s.checkpoint := by
  unfold applyDawnNutrition
  split
  · exact takeDamageWithCause_preserves_checkpoint s dawnZeroNutritionDamage .starvation
  · rfl

theorem applyDawnRest_preserves_checkpoint (s : GameState) (ticks : Nat) :
    (applyDawnRest s ticks).checkpoint = s.checkpoint := by
  unfold applyDawnRest
  dsimp only
  rw [applyDawnNutrition_preserves_checkpoint]
  split
  · exact takeDamageWithCause_preserves_checkpoint { s with rest := applyRestAtDawn s.rest ticks } dawnZeroRestDamage .sleepDeprivation
  · rfl

theorem ground_sleep_preserves_checkpoint_aux (s : GameState) :
    (attemptSleep s .ground).checkpoint = s.checkpoint := by
  unfold attemptSleep
  by_cases hAlive : s.status ≠ .alive
  · simp [hAlive]
  · by_cases hBlocked : s.world.isNether = true ∨ isNightTime s.world.timeOfDay = false
    · simp [hAlive, hBlocked]
    · by_cases hFatal : (s.world.outdoors && sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay)) = true
      · simp [hAlive, hBlocked, hFatal]
      · simp [hAlive, hBlocked, hFatal]
        exact applyDawnRest_preserves_checkpoint s (nightSleepTicks s.world.timeOfDay)

theorem dawnWithoutSleep_preserves_checkpoint_aux (s : GameState) :
    (dawnWithoutSleep s).checkpoint = s.checkpoint := by
  unfold dawnWithoutSleep
  split
  · rfl
  · exact applyDawnRest_preserves_checkpoint s 0

end HSB.Lemmas
