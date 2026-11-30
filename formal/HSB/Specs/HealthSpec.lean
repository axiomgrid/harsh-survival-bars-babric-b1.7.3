import HSB.Lemmas.HealthLemmas

/-!
# Feature Spec 1: Health, Permadeath, Ghost Immunity & Locked Settings

Top-level human-readable guarantees for Hardcore Health & locked difficulty/render settings.
-/

namespace HSB.Specs.Health

/-- Healing never increases health under any circumstance. -/
theorem health_never_heals (s : GameState) (amount : Nat) :
    (attemptHeal s amount).health = s.health :=
  rfl

/-- No living gameplay action can ever increase the player's health. -/
theorem health_never_increases_on_any_living_action (s : GameState) (a : LivingAction) :
    (stepLiving s a).health ≤ s.health :=
  HSB.Lemmas.stepLiving_health_le s a

/-- Taking lethal damage while alive triggers permanent death at 0 health. -/
theorem lethal_damage_causes_permadeath (s : GameState) (amount : Nat)
    (hAlive : s.status = .alive) (hLethal : amount ≥ s.health) :
    (takeDamage s amount).status = .permadead ∧ (takeDamage s amount).health = 0 := by
  unfold takeDamage takeDamageWithCause
  have hSub : s.health - amount = 0 := by omega
  simp [hAlive, hSub]

/-- Spectator Ghost View is completely immune to damage. -/
theorem ghost_mode_is_immune_to_damage (s : GameState) (amount : Nat)
    (hGhost : s.status = .ghost) :
    takeDamage s amount = s := by
  unfold takeDamage takeDamageWithCause
  simp [hGhost]

/-- Difficulty (Hard = 3) and Render Distance (Tiny = 3) stay locked across every living action. -/
theorem locked_settings_preserved_by_every_action (s : GameState) (a : LivingAction)
    (hd : s.difficulty = lockedDifficultyHard) (hr : s.renderDistance = lockedRenderTiny) :
    (stepLiving s a).difficulty = lockedDifficultyHard ∧
    (stepLiving s a).renderDistance = lockedRenderTiny :=
  HSB.Lemmas.stepLiving_preserves_settings s a hd hr

end HSB.Specs.Health
