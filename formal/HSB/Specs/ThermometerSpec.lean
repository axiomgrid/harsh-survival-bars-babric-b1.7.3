import HSB.Transitions

/-!
# Feature Spec 4: Thermometer Exclusivity & 3D Temperature Field Debug Toggle

Top-level human-readable guarantees for the Thermometer item and 3D debug overlay.
-/

namespace HSB.Specs.Thermometer

/-- The precise Celsius HUD is NEVER visible when not holding the Thermometer item. -/
theorem celsius_hud_hidden_without_thermometer (s : GameState)
    (hNotHolding : s.heldItem ≠ .thermometer) :
    canSeeCelsiusHud s = false := by
  unfold canSeeCelsiusHud
  cases hItem : s.heldItem <;> simp_all

/-- The precise Celsius HUD is visible when alive and holding the Thermometer item. -/
theorem celsius_hud_visible_when_alive_and_holding_thermometer (s : GameState)
    (hAlive : s.status = .alive) (hHolding : s.heldItem = .thermometer) :
    canSeeCelsiusHud s = true := by
  unfold canSeeCelsiusHud
  simp [hAlive, hHolding]

/-- Toggling the 3D Temperature Field debug mode twice returns to the original state. -/
theorem temp_field_debug_toggle_is_involutive (s : GameState) :
    toggleTempFieldDebug (toggleTempFieldDebug s) = s := by
  unfold toggleTempFieldDebug
  cases s with
  | mk status deathCause health lowestHealth nutrition hydration temperature rest
       heldItem sneaking difficulty renderDistance checkpoint tempFieldDebug world =>
    cases tempFieldDebug <;> rfl

end HSB.Specs.Thermometer
