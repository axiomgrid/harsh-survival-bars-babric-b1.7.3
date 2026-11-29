import HSB.Transitions

/-!
# Layer 3: Health, Damage & Locked Settings Helper Lemmas
-/

namespace HSB.Lemmas

theorem takeDamage_health_le (s : GameState) (amt : Nat) :
    (takeDamage s amt).health ≤ s.health := by
  unfold takeDamage
  split
  · exact Nat.le_refl _
  · dsimp only
    split <;> omega

theorem eatFood_health_le (s : GameState) (gain : Nat) (isRaw : Bool) :
    (eatFood s gain isRaw).health ≤ s.health := by
  unfold eatFood
  split
  · exact Nat.le_refl _
  · dsimp only
    cases isRaw
    · exact Nat.le_refl _
    · exact takeDamage_health_le _ 1

theorem drinkCleanWater_health_eq (s : GameState) :
    (drinkCleanWater s).health = s.health := by
  unfold drinkCleanWater
  split <;> rfl

theorem drinkDirtyWater_health_le (s : GameState) :
    (drinkDirtyWater s).health ≤ s.health := by
  unfold drinkDirtyWater
  split
  · exact Nat.le_refl _
  · exact takeDamage_health_le _ 1

theorem applyDawnRest_health_le (s : GameState) (ticks : Nat) :
    (applyDawnRest s ticks).health ≤ s.health := by
  unfold applyDawnRest
  dsimp only
  split
  · exact takeDamage_health_le { s with rest := applyRestAtDawn s.rest ticks } dawnZeroRestDamage
  · exact Nat.le_refl _

theorem attemptSleep_health_le (s : GameState) (kind : SleepKind) :
    (attemptSleep s kind).health ≤ s.health := by
  unfold attemptSleep
  split
  · exact Nat.le_refl _
  · split
    · exact Nat.le_refl _
    · dsimp only
      split
      · exact Nat.zero_le _
      · dsimp only
        have hW : (applyDawnRest s (nightSleepTicks s.world.timeOfDay)).health ≤ s.health :=
          applyDawnRest_health_le s (nightSleepTicks s.world.timeOfDay)
        split
        · exact hW
        · split <;> exact hW

theorem dawnWithoutSleep_health_le (s : GameState) :
    (dawnWithoutSleep s).health ≤ s.health := by
  unfold dawnWithoutSleep
  split
  · exact Nat.le_refl _
  · exact applyDawnRest_health_le s 0

theorem stepLiving_health_le (s : GameState) (a : LivingAction) :
    (stepLiving s a).health ≤ s.health := by
  cases a with
  | heal _ => exact Nat.le_refl _
  | damage amt => exact takeDamage_health_le s amt
  | eat gain isRaw => exact eatFood_health_le s gain isRaw
  | drinkClean => exact Nat.le_of_eq (drinkCleanWater_health_eq s)
  | drinkDirty => exact drinkDirtyWater_health_le s
  | sleep kind => exact attemptSleep_health_le s kind
  | dawnAwake => exact dawnWithoutSleep_health_le s
  | changeSettings d r => exact Nat.le_refl _
  | toggleTempDebug => exact Nat.le_refl _

theorem takeDamage_preserves_settings (s : GameState) (amt : Nat)
    (hd : s.difficulty = lockedDifficultyHard) (hr : s.renderDistance = lockedRenderTiny) :
    (takeDamage s amt).difficulty = lockedDifficultyHard ∧
    (takeDamage s amt).renderDistance = lockedRenderTiny := by
  unfold takeDamage
  split
  · exact ⟨hd, hr⟩
  · dsimp only
    split <;> exact ⟨hd, hr⟩

theorem applyDawnRest_preserves_settings (s : GameState) (ticks : Nat)
    (hd : s.difficulty = lockedDifficultyHard) (hr : s.renderDistance = lockedRenderTiny) :
    (applyDawnRest s ticks).difficulty = lockedDifficultyHard ∧
    (applyDawnRest s ticks).renderDistance = lockedRenderTiny := by
  unfold applyDawnRest
  dsimp only
  split
  · exact takeDamage_preserves_settings { s with rest := applyRestAtDawn s.rest ticks } dawnZeroRestDamage hd hr
  · exact ⟨hd, hr⟩

theorem stepLiving_preserves_settings (s : GameState) (a : LivingAction)
    (hd : s.difficulty = lockedDifficultyHard) (hr : s.renderDistance = lockedRenderTiny) :
    (stepLiving s a).difficulty = lockedDifficultyHard ∧
    (stepLiving s a).renderDistance = lockedRenderTiny := by
  cases a with
  | heal _ => exact ⟨hd, hr⟩
  | damage amt => exact takeDamage_preserves_settings s amt hd hr
  | eat gain isRaw =>
      unfold stepLiving eatFood
      split
      · exact ⟨hd, hr⟩
      · dsimp only
        cases isRaw
        · exact ⟨hd, hr⟩
        · exact takeDamage_preserves_settings _ 1 hd hr
  | drinkClean =>
      unfold stepLiving drinkCleanWater
      split <;> exact ⟨hd, hr⟩
  | drinkDirty =>
      unfold stepLiving drinkDirtyWater
      split
      · exact ⟨hd, hr⟩
      · exact takeDamage_preserves_settings _ 1 hd hr
  | sleep kind =>
      unfold stepLiving attemptSleep
      split
      · exact ⟨hd, hr⟩
      · split
        · exact ⟨hd, hr⟩
        · dsimp only
          split
          · exact ⟨hd, hr⟩
          · dsimp only
            have hS := applyDawnRest_preserves_settings s (nightSleepTicks s.world.timeOfDay) hd hr
            split
            · exact hS
            · split <;> exact hS
  | dawnAwake =>
      unfold stepLiving dawnWithoutSleep
      split
      · exact ⟨hd, hr⟩
      · exact applyDawnRest_preserves_settings s 0 hd hr
  | changeSettings d r =>
      exact ⟨rfl, rfl⟩
  | toggleTempDebug =>
      exact ⟨hd, hr⟩

end HSB.Lemmas
