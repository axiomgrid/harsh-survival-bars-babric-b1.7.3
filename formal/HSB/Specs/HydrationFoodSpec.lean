import HSB.Transitions

/-!
# Feature Spec 3: Nutrition, Raw Food Poisoning & Water Safety

Top-level human-readable guarantees for Food, Hydration, and accidental-drink protection.
-/

namespace HSB.Specs.HydrationFood

/-- Food cannot be wasted when Nutrition is already full (20.0). -/
theorem food_blocked_when_nutrition_is_full (s : GameState) (gain : Nat) (isRaw : Bool)
    (hFull : s.nutrition ≥ maxBar) :
    eatFood s gain isRaw = s := by
  unfold eatFood
  simp [hFull]

/-- Eating safe cooked food never reduces Health. -/
theorem safe_food_never_hurts_player (s : GameState) (gain : Nat) :
    (eatFood s gain false).health = s.health := by
  unfold eatFood
  split <;> rfl

/-- Eating raw porkchop/fish while hungry deals exactly 1 HP of poison damage. -/
theorem raw_food_deals_one_poison_damage (s : GameState) (gain : Nat)
    (hAlive : s.status = .alive) (hHungry : s.nutrition < maxBar) :
    (eatFood s gain true).health = s.health - 1 := by
  unfold eatFood takeDamage
  have hNotFull : ¬ (s.nutrition ≥ maxBar) := by omega
  simp [hAlive, hNotFull]
  split <;> omega

/-- Dirty water cannot be drunk accidentally without sneaking. -/
theorem dirty_water_blocked_without_sneaking (s : GameState) (hNotSneak : s.sneaking = false) :
    drinkDirtyWater s = s := by
  unfold drinkDirtyWater
  simp [hNotSneak]

/-- Drinking Clean Water restores full Hydration (20.0) with zero Health damage. -/
theorem clean_water_restores_full_hydration_safely (s : GameState)
    (hCan : canDrinkWater s = true) :
    (drinkCleanWater s).hydration = maxBar ∧ (drinkCleanWater s).health = s.health := by
  unfold drinkCleanWater
  simp [hCan]

/-- Drinking Dirty Water while sneaking restores full Hydration and deals 1 HP poison damage. -/
theorem dirty_water_with_sneak_restores_hydration_and_costs_one_hp (s : GameState)
    (hAlive : s.status = .alive) (hSneak : s.sneaking = true) (hCan : canDrinkWater s = true) :
    (drinkDirtyWater s).hydration = maxBar ∧ (drinkDirtyWater s).health = s.health - 1 := by
  unfold drinkDirtyWater takeDamage
  simp [hSneak, hCan, hAlive]
  split <;> exact ⟨rfl, by omega⟩

end HSB.Specs.HydrationFood
