import HSB.Transitions

/-!
# Feature Spec 3: Nutrition, Dawn Starvation, Raw Food Poisoning & Water Safety

Top-level human-readable guarantees for Food, Dawn Starvation, Hydration, and accidental-drink protection.
-/

namespace HSB.Specs.HydrationFood

/-- Food cannot be wasted when Nutrition is already full (20.0). -/
theorem food_blocked_when_nutrition_is_full (s : GameState) (isRaw : Bool)
    (hFull : s.nutrition ≥ maxBar) :
    eatFood s isRaw = s := by
  unfold eatFood
  simp [hFull]

/-- Every food item restores exactly 1.0 Nutrition point (`10` tenths), capped at `20.0`. -/
theorem every_food_item_restores_exactly_one_nutrition_point (s : GameState) (isRaw : Bool)
    (hAlive : s.status = .alive) (hHungry : s.nutrition < maxBar) :
    (eatFood s isRaw).nutrition = min maxBar (s.nutrition + foodNutritionGain) := by
  unfold eatFood
  have hNotFull : ¬ (s.nutrition ≥ maxBar) := by omega
  simp [hAlive, hNotFull]
  cases isRaw
  · rfl
  · unfold takeDamage takeDamageWithCause
    simp [hAlive]
    split <;> rfl

/-- Eating safe cooked food never reduces Health. -/
theorem safe_food_never_hurts_player (s : GameState) :
    (eatFood s false).health = s.health := by
  unfold eatFood
  split <;> rfl

/-- Eating Raw Meat or Raw Fish while hungry deals exactly 1 HP of poison damage. -/
theorem raw_food_deals_one_poison_damage (s : GameState)
    (hAlive : s.status = .alive) (hHungry : s.nutrition < maxBar) :
    (eatFood s true).health = s.health - 1 := by
  unfold eatFood takeDamage takeDamageWithCause
  have hNotFull : ¬ (s.nutrition ≥ maxBar) := by omega
  simp [hAlive, hNotFull]
  split <;> omega

/-- Pigs, Sheep, Cows, Chickens, and Squid all drop at least 1 Raw Meat on death. -/
theorem all_passive_mobs_drop_raw_meat (m : PassiveMeatMob) :
    rawMeatDropMin m ≥ 1 := by
  cases m <;> decide

/-- Nutrition at 0 at Dawn inflicts `1` HP damage, and records `starvation` death cause if fatal. -/
theorem zero_nutrition_at_dawn_causes_one_hp_loss_and_starvation_cause (s : GameState)
    (hAlive : s.status = .alive) (hStarving : s.nutrition = 0) :
    (applyDawnNutrition s).health = s.health - dawnZeroNutritionDamage ∧
    (s.health ≤ dawnZeroNutritionDamage → (applyDawnNutrition s).deathCause = .starvation) := by
  by_cases hZeroHp : s.health - dawnZeroNutritionDamage = 0
  · refine ⟨?_, ?_⟩
    · unfold applyDawnNutrition takeDamageWithCause
      simp [hAlive, hStarving, hZeroHp]
    · intro _
      unfold applyDawnNutrition takeDamageWithCause
      simp [hAlive, hStarving, hZeroHp]
  · refine ⟨?_, ?_⟩
    · unfold applyDawnNutrition takeDamageWithCause
      simp [hAlive, hStarving, hZeroHp]
    · intro hFatal
      omega

/-- Hydration reaching 0 STILL kills the player immediately (with `dehydration` death cause). -/
theorem zero_hydration_immediately_kills_player (s : GameState)
    (hAlive : s.status = .alive) (hDry : s.hydration = 0) :
    (checkHydrationZero s).status = .permadead ∧
    (checkHydrationZero s).health = 0 ∧
    (checkHydrationZero s).deathCause = .dehydration := by
  unfold checkHydrationZero
  simp [hAlive, hDry]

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
  unfold drinkDirtyWater takeDamage takeDamageWithCause
  simp [hSneak, hCan, hAlive]
  split <;> exact ⟨rfl, by omega⟩

end HSB.Specs.HydrationFood
