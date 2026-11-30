import HSB.Lemmas.TemperatureLemmas

/-!
# Feature Spec 2: Temperature, Celsius Scale, HUD Indicator & Water Cooling

Top-level human-readable guarantees for the Temperature bar and drinking-water cooling.
-/

namespace HSB.Specs.Temperature

/-- Neutral body temperature (10.0) maps to exact human core temperature 37.0 C. -/
theorem neutral_temperature_is_37C :
    bodyToCelsiusTenths neutralTemp = 370 := by
  decide

/-- Hypothermia death (0.0) maps to 32.0 C and heatstroke death (20.0) maps to 42.0 C. -/
theorem lethal_body_temperatures_are_32C_and_42C :
    bodyToCelsiusTenths 0 = 320 ∧ bodyToCelsiusTenths maxBar = 420 := by
  decide

/-- Ambient endpoints [0.0, 1.0] map to -20.0 C and +50.0 C. -/
theorem ambient_endpoints_map_to_minus20C_and_50C :
    ambientToCelsiusTenths 0 = -200 ∧ ambientToCelsiusTenths 1000 = 500 := by
  decide

/-- Centered HUD indicator shows Fire above 0.70, Snowflake below 0.35, and Grey Circle in [0.35..0.70]. -/
theorem hud_indicator_matches_comfort_band (ambient : Nat) :
    (ambient > tempComfortMax → hudTempIndicator ambient = .fire) ∧
    (ambient < tempComfortMin → hudTempIndicator ambient = .snowflake) ∧
    (tempComfortMin ≤ ambient ∧ ambient ≤ tempComfortMax → hudTempIndicator ambient = .greyCircle) := by
  unfold hudTempIndicator tempComfortMin tempComfortMax
  refine ⟨?_, ?_, ?_⟩
  · intro h; simp [h]
  · intro h; have h1 : ¬ (ambient > 700) := by omega
    simp [h1, h]
  · intro ⟨hLo, hHi⟩
    have h1 : ¬ (ambient > 700) := by omega
    have h2 : ¬ (ambient < 350) := by omega
    simp [h1, h2]

/-- Drinking Clean Water cools overheating temperature toward neutral 10.0 without ever dipping below 10.0. -/
theorem drinking_clean_water_cools_but_never_below_neutral (s : GameState)
    (hAlive : s.status = .alive) (hHot : s.temperature > neutralTemp) :
    (drinkCleanWater s).temperature < s.temperature ∧
    (drinkCleanWater s).temperature ≥ neutralTemp := by
  have hCan : canDrinkWater s = true := by
    unfold canDrinkWater
    simp [hAlive, hHot]
  unfold drinkCleanWater
  simp [hCan]
  exact HSB.Lemmas.coolFromDrinking_strictly_cools_when_overheating s.temperature hHot

/-- Drinking Dirty Water while sneaking also cools overheating without dipping below neutral 10.0. -/
theorem drinking_dirty_water_cools_but_never_below_neutral (s : GameState)
    (hAlive : s.status = .alive) (hSneak : s.sneaking = true) (hHot : s.temperature > neutralTemp) :
    (drinkDirtyWater s).temperature < s.temperature ∧
    (drinkDirtyWater s).temperature ≥ neutralTemp := by
  have hCan : canDrinkWater s = true := by
    unfold canDrinkWater
    simp [hAlive, hHot]
  unfold drinkDirtyWater
  simp [hSneak, hCan]
  rw [HSB.Lemmas.takeDamage_preserves_temperature]
  exact HSB.Lemmas.coolFromDrinking_strictly_cools_when_overheating s.temperature hHot

/-- Players can drink water to cool down even when Hydration is already full (20.0). -/
theorem can_drink_water_with_full_hydration_when_overheating (s : GameState)
    (hAlive : s.status = .alive) (hFullHyd : s.hydration = maxBar) (hHot : s.temperature > neutralTemp) :
    canDrinkWater s = true := by
  unfold canDrinkWater
  simp [hAlive, hFullHyd, hHot]

/-- Two-tailed Temperature wellbeing is symmetric around neutral `10.0` (`100` tenths),
    and critical shake/warning triggers at `<= 2.0` or `>= 18.0` (exact half of the `<= 4.0` one-tailed threshold). -/
theorem two_tailed_temperature_symmetry_and_critical_threshold (d temp : Nat)
    (hd : d ≤ neutralTemp) (hLe : temp ≤ maxBar) :
    tempWellbeing (neutralTemp - d) = tempWellbeing (neutralTemp + d) ∧
    (isTempCritical temp = true ↔ temp ≤ 20 ∨ temp ≥ 180) := by
  refine ⟨?_, ?_⟩
  · unfold tempWellbeing tempDistFromNeutral neutralTemp maxBar
    split <;> split <;> omega
  · unfold isTempCritical tempWellbeing tempDistFromNeutral neutralTemp maxBar
    simp only [decide_eq_true_eq]
    split <;> omega

end HSB.Specs.Temperature
