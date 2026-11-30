import HSB.Transitions

/-!
# Feature Spec 4: Thermometer Exclusivity & Disabled Debug Overlays

Top-level human-readable guarantees for the Thermometer item and permanently disabled F3 / 3D Temperature debug screens.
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

/-- The 3D Temperature Field debug screen is permanently disabled. -/
theorem temp_field_debug_is_permanently_disabled (s : GameState) :
    (toggleTempFieldDebug s).tempFieldDebug = false :=
  rfl

/-- The vanilla F3 debug screen is permanently disabled. -/
theorem f3_debug_screen_is_permanently_disabled (s : GameState) :
    (toggleF3Debug s).f3DebugEnabled = false :=
  rfl

end HSB.Specs.Thermometer
