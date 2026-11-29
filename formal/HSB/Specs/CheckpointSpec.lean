import HSB.Lemmas.CheckpointLemmas

/-!
# Feature Spec 6: Single Death-Only Checkpoint Save (Singleplayer & Co-op Multiplayer)

Top-level human-readable guarantees for HSB's single-slot Death/Ghost checkpoint system:
- Singleplayer: full world snapshot (`<world>/hsb_saves/sleep_save/`), reloadable on Death Screen / Ghost ESC menu
- Co-op Multiplayer: one shared world snapshot, updated only when everyone sleeps in a Bed on the same night;
  any single player dying triggers automatic full-world rollback to that checkpoint.
-/

namespace HSB.Specs.Checkpoint

/-- First spawn into any world (SP or MP) automatically creates an Initial Spawn checkpoint. -/
theorem initial_spawn_creates_checkpoint (w : WorldEnv) :
    ∃ cp, (initWorld w).checkpoint = some cp ∧ cp.source = .initialSpawn := by
  unfold initWorld
  simp [snapshotState]

/-- Surviving a Bed sleep indoors at night overwrites the single checkpoint with a Bed Sleep snapshot. -/
theorem bed_sleep_overwrites_checkpoint_when_surviving (s : GameState)
    (hAlive : s.status = .alive)
    (hNotNether : s.world.isNether = false) (hNight : isNightTime s.world.timeOfDay = true)
    (hIndoors : s.world.outdoors = false)
    (hSurvivesDawn : (applyDawnRest s (nightSleepTicks s.world.timeOfDay)).status = .alive) :
    ∃ cp, (attemptSleep s .bed).checkpoint = some cp ∧ cp.source = .bedSleep := by
  unfold attemptSleep
  simp [hAlive, hNotNether, hNight, hIndoors, hSurvivesDawn, snapshotState]

/-- Ground sleep NEVER overwrites the single checkpoint slot. -/
theorem ground_sleep_never_overwrites_checkpoint (s : GameState) :
    (attemptSleep s .ground).checkpoint = s.checkpoint :=
  HSB.Lemmas.ground_sleep_preserves_checkpoint_aux s

/-- Staying awake through Dawn NEVER overwrites the single checkpoint slot. -/
theorem dawn_without_sleep_never_overwrites_checkpoint (s : GameState) :
    (dawnWithoutSleep s).checkpoint = s.checkpoint :=
  HSB.Lemmas.dawnWithoutSleep_preserves_checkpoint_aux s

/-- Dying in an outdoor night sleep attack preserves the previous checkpoint untouched. -/
theorem fatal_outdoor_sleep_preserves_checkpoint (s : GameState) (kind : SleepKind)
    (hAlive : s.status = .alive) (hNotNether : s.world.isNether = false)
    (hNight : isNightTime s.world.timeOfDay = true) (hOutdoors : s.world.outdoors = true)
    (hOverlaps : sleepOverlapsNight s.world.timeOfDay (nightSleepTicks s.world.timeOfDay) = true) :
    (attemptSleep s kind).checkpoint = s.checkpoint := by
  unfold attemptSleep
  simp [hAlive, hNotNether, hNight, hOutdoors, hOverlaps]

/-- Checkpoints can NEVER be reloaded while alive (on any screen, in SP or MP). -/
theorem checkpoint_reload_forbidden_while_alive (s : GameState) (screen : MenuScreen)
    (hAlive : s.status = .alive) :
    canReloadCheckpoint s screen = false ∧ reloadCheckpoint s screen = s := by
  have hCan : canReloadCheckpoint s screen = false := by
    unfold canReloadCheckpoint
    simp [hAlive]
  refine ⟨hCan, ?_⟩
  unfold reloadCheckpoint
  simp [hCan]

/-- When permadead (Singleplayer) with a checkpoint, reloading on the Death Screen revives to the checkpoint. -/
theorem checkpoint_reload_allowed_on_death_screen (s : GameState) (cp : Checkpoint)
    (hDead : s.status = .permadead) (hCp : s.checkpoint = some cp) :
    (reloadCheckpoint s .deathScreen).status = .alive ∧
    (reloadCheckpoint s .deathScreen).health = cp.health := by
  have hCan : canReloadCheckpoint s .deathScreen = true := by
    unfold canReloadCheckpoint
    simp [hDead, hCp]
  unfold reloadCheckpoint
  simp [hCan, hCp]

/-- When in Spectator Ghost View (Singleplayer), reloading from the Ghost ESC Menu revives to the checkpoint. -/
theorem checkpoint_reload_allowed_from_spectator_ghost_menu (s : GameState) (cp : Checkpoint)
    (hGhost : s.status = .ghost) (hCp : s.checkpoint = some cp) :
    (reloadCheckpoint s .pauseMenu).status = .alive ∧
    (reloadCheckpoint s .pauseMenu).health = cp.health := by
  have hCan : canReloadCheckpoint s .pauseMenu = true := by
    unfold canReloadCheckpoint
    simp [hGhost, hCp]
  unfold reloadCheckpoint
  simp [hCan, hCp]

/-- Co-op MP: The single shared world checkpoint updates ONLY when every player sleeps in a Bed on the same night and survives. -/
theorem coop_shared_checkpoint_updates_when_all_sleep_in_beds (cw : CoopWorldState)
    (kinds : List SleepKind) (hAllBeds : allSleptInBeds kinds = true) :
    (coopNightSleep cw kinds true).savedRevision = cw.worldRevision := by
  unfold coopNightSleep
  simp [hAllBeds]

/-- Co-op MP: If any player sleeps on the ground (not everyone in a Bed), the shared world checkpoint is NOT overwritten. -/
theorem coop_shared_checkpoint_unchanged_if_not_all_in_beds (cw : CoopWorldState)
    (kinds : List SleepKind) (hNotAllBeds : allSleptInBeds kinds = false) (allSurvived : Bool) :
    (coopNightSleep cw kinds allSurvived).savedRevision = cw.savedRevision := by
  unfold coopNightSleep
  simp [hNotAllBeds]

/-- Co-op MP: Any single player dying rolls the entire shared world back to the single saved checkpoint. -/
theorem coop_single_player_death_triggers_world_rollback (cw : CoopWorldState) :
    (coopAnyPlayerDied cw).worldRevision = cw.savedRevision ∧
    (coopAnyPlayerDied cw).allPlayersAlive = true := by
  unfold coopAnyPlayerDied
  exact ⟨rfl, rfl⟩

end HSB.Specs.Checkpoint
