import HSB.State

/-!
# Layer 2: HSB Pure State Transitions

Every mechanic in the mod is modeled as a pure state transition `GameState → GameState`,
unified under `stepLiving : GameState → LivingAction → GameState`.
-/

namespace HSB

/-- Initial state upon first spawning into a world (auto-creates initial checkpoint in both SP and MP). -/
def initWorld (w : WorldEnv) : GameState :=
  let base : GameState :=
    { status := .alive
      health := maxHealth
      lowestHealth := maxHealth
      nutrition := maxBar
      hydration := maxBar
      temperature := neutralTemp
      rest := maxBar
      heldItem := .emptyHand
      sneaking := false
      difficulty := lockedDifficultyHard
      renderDistance := lockedRenderTiny
      checkpoint := none
      tempFieldDebug := false
      world := w }
  { base with checkpoint := some (snapshotState base .initialSpawn) }

/-- All healing is permanently blocked in HSB (`LivingEntityMixin` + lowest-health clamp). -/
def attemptHeal (s : GameState) (_amount : Nat) : GameState :=
  s

/-- Direct damage (reduces Health & lowestHealth; triggers permadeath at 0; ignored if dead/ghost). -/
def takeDamage (s : GameState) (amount : Nat) : GameState :=
  if s.status ≠ .alive then s
  else
    let newHp := s.health - amount
    let newLow := min s.lowestHealth newHp
    if newHp = 0 then
      { s with health := 0, lowestHealth := 0, status := .permadead }
    else
      { s with health := newHp, lowestHealth := newLow }

/-- Eating food restores Nutrition (blocked when full); raw pork/fish deal 1 HP poison damage. -/
def eatFood (s : GameState) (nutritionGain : Nat) (isRaw : Bool) : GameState :=
  if s.status ≠ .alive ∨ s.nutrition ≥ maxBar then s
  else
    let fed := { s with nutrition := min maxBar (s.nutrition + nutritionGain) }
    if isRaw then takeDamage fed 1 else fed

/-- Drinking Clean Water: full hydration + cools overheating toward neutral 10.0, zero damage. -/
def drinkCleanWater (s : GameState) : GameState :=
  if canDrinkWater s = false then s
  else
    { s with
      hydration := maxBar
      temperature := coolFromDrinking s.temperature }

/-- Drinking Dirty Water: requires sneaking, restores hydration + cools overheating, deals 1 HP poison. -/
def drinkDirtyWater (s : GameState) : GameState :=
  if s.sneaking = false ∨ canDrinkWater s = false then s
  else
    let hydrated :=
      { s with
        hydration := maxBar
        temperature := coolFromDrinking s.temperature }
    takeDamage hydrated 1

/-- Apply linear Dawn Rest update for `ticksSlept` (0 if awake all night, up to 12,000 if slept at dusk).
    If Rest reaches 0 after sleeping below the 8h threshold (or staying awake), deals `dawnZeroRestDamage` (2 HP). -/
def applyDawnRest (s : GameState) (ticksSlept : Nat) : GameState :=
  let newRest := applyRestAtDawn s.rest ticksSlept
  let rested := { s with rest := newRest }
  if newRest = 0 ∧ ticksSlept < fullNightTicks then
    takeDamage rested dawnZeroRestDamage
  else
    rested

/-- Sleeping at any time during night (`tod >= 12,000`) on Ground or Bed, waking at Dawn (`24,000`). -/
def attemptSleep (s : GameState) (kind : SleepKind) : GameState :=
  if s.status ≠ .alive then s
  else if s.world.isNether = true ∨ isNightTime s.world.timeOfDay = false then s
  else
    let planned := nightSleepTicks s.world.timeOfDay
    let fatalOutdoorAttack := s.world.outdoors && sleepOverlapsNight s.world.timeOfDay planned
    if fatalOutdoorAttack = true then
      -- Attacked and killed in sleep outdoors; previous checkpoint is preserved untouched!
      { s with health := 0, lowestHealth := 0, status := .permadead }
    else
      let woken := applyDawnRest s planned
      if woken.status ≠ .alive then woken
      else if kind = .bed then
        -- Only a surviving Bed sleep overwrites the single checkpoint slot
        { woken with checkpoint := some (snapshotState woken .bedSleep) }
      else
        woken

/-- Dawn arrives while the player stayed awake: updates Rest exactly as if 0 hours were slept. -/
def dawnWithoutSleep (s : GameState) : GameState :=
  if s.status ≠ .alive then s
  else applyDawnRest s 0

/-- Transition from Death Screen into Spectator Ghost View (preserves checkpoint). -/
def enterGhostMode (s : GameState) : GameState :=
  if s.status = .permadead then { s with status := .ghost } else s

/-- Reload checkpoint save (ONLY allowed on Death Screen or Spectator Ghost Pause Menu in singleplayer). -/
def reloadCheckpoint (s : GameState) (screen : MenuScreen) : GameState :=
  if canReloadCheckpoint s screen = false then s
  else
    match s.checkpoint with
    | none => s
    | some cp =>
        { s with
          status := .alive
          health := cp.health
          lowestHealth := cp.health
          nutrition := cp.nutrition
          hydration := cp.hydration
          temperature := cp.temperature
          rest := cp.rest }

/-- Hardcore settings lock: Difficulty stays Hard (3) and Render Distance stays Tiny (3). -/
def attemptChangeSettings (s : GameState) (_newDiff _newRender : Nat) : GameState :=
  { s with difficulty := lockedDifficultyHard, renderDistance := lockedRenderTiny }

/-- Toggle the 3D Temperature Field debug visualisation in the Pause Menu. -/
def toggleTempFieldDebug (s : GameState) : GameState :=
  { s with tempFieldDebug := !s.tempFieldDebug }

/-- Co-op shared night sleep: updates the single world checkpoint ONLY when everyone slept in a Bed and survived. -/
def coopNightSleep (cw : CoopWorldState) (playerSleepKinds : List SleepKind) (allSurvived : Bool) : CoopWorldState :=
  if allSurvived && allSleptInBeds playerSleepKinds then
    { cw with savedRevision := cw.worldRevision }
  else
    cw

/-- Co-op single-player death: ANY one player dying rolls the entire world back to the single saved checkpoint. -/
def coopAnyPlayerDied (cw : CoopWorldState) : CoopWorldState :=
  { cw with worldRevision := cw.savedRevision, allPlayersAlive := true }

/-- Unified action type for quantifying invariants across all living gameplay actions. -/
inductive LivingAction where
  | heal (amount : Nat)
  | damage (amount : Nat)
  | eat (nutritionGain : Nat) (isRaw : Bool)
  | drinkClean
  | drinkDirty
  | sleep (kind : SleepKind)
  | dawnAwake
  | changeSettings (newDiff newRender : Nat)
  | toggleTempDebug
  deriving DecidableEq, Repr

/-- Execute any living gameplay action. -/
def stepLiving (s : GameState) (a : LivingAction) : GameState :=
  match a with
  | .heal amt => attemptHeal s amt
  | .damage amt => takeDamage s amt
  | .eat gain isRaw => eatFood s gain isRaw
  | .drinkClean => drinkCleanWater s
  | .drinkDirty => drinkDirtyWater s
  | .sleep kind => attemptSleep s kind
  | .dawnAwake => dawnWithoutSleep s
  | .changeSettings d r => attemptChangeSettings s d r
  | .toggleTempDebug => toggleTempFieldDebug s

end HSB
