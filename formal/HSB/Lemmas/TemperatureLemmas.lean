import HSB.Transitions

/-!
# Layer 3: Temperature & Water Cooling Helper Lemmas
-/

namespace HSB.Lemmas

theorem coolFromDrinking_never_below_neutral (t : Nat) (h : t ≥ neutralTemp) :
    coolFromDrinking t ≥ neutralTemp := by
  unfold coolFromDrinking neutralTemp drinkCooling at *
  split <;> omega

theorem coolFromDrinking_strictly_cools_when_overheating (t : Nat) (h : t > neutralTemp) :
    coolFromDrinking t < t ∧ coolFromDrinking t ≥ neutralTemp := by
  unfold coolFromDrinking neutralTemp drinkCooling at *
  split <;> omega

theorem coolFromDrinking_unchanged_when_not_overheating (t : Nat) (h : t ≤ neutralTemp) :
    coolFromDrinking t = t := by
  unfold coolFromDrinking neutralTemp at *
  split <;> omega

theorem takeDamage_preserves_temperature (s : GameState) (amt : Nat) :
    (takeDamage s amt).temperature = s.temperature := by
  unfold takeDamage
  split
  · rfl
  · dsimp only
    split <;> rfl

end HSB.Lemmas
