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
      deathCause := .none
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
      f3DebugEnabled := false
      tempFieldDebug := false
      world := w }
  { base with checkpoint := some (snapshotState base .initialSpawn) }

/-- All healing is permanently blocked in HSB (`LivingEntityMixin` + lowest-health clamp). -/
def attemptHeal (s : GameState) (_amount : Nat) : GameState :=
  s

/-- Direct damage with explicit death cause (reduces Health & lowestHealth; triggers permadeath at 0). -/
def takeDamageWithCause (s : GameState) (amount : Nat) (cause : DeathCause) : GameState :=
  if s.status ≠ .alive then s
  else
    let newHp := s.health - amount
    let newLow := min s.lowestHealth newHp
    if newHp = 0 then
      { s with health := 0, lowestHealth := 0, status := .permadead, deathCause := cause }
    else
      { s with health := newHp, lowestHealth := newLow }

/-- General direct damage. -/
def takeDamage (s : GameState) (amount : Nat) : GameState :=
  takeDamageWithCause s amount .general

/-- Eating any food item restores exactly 1.0 Nutrition point (blocked when full); Raw Meat & Raw Fish deal 1 HP poison damage. -/
def eatFood (s : GameState) (isRaw : Bool) : GameState :=
  if s.status ≠ .alive ∨ s.nutrition ≥ maxBar then s
  else
    let fed := { s with nutrition := min maxBar (s.nutrition + foodNutritionGain) }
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

/-- Hydration hitting 0 immediately causes fatal dehydration death (unlike Nutrition/Rest). -/
def checkHydrationZero (s : GameState) : GameState :=
  if s.status = .alive ∧ s.hydration = 0 then
    { s with health := 0, lowestHealth := 0, status := .permadead, deathCause := .dehydration }
  else
    s

/-- Apply Dawn zero-Nutrition penalty: if Nutrition is 0 at Dawn, lose 1 HP (starvation death cause if fatal). -/
def applyDawnNutrition (s : GameState) : GameState :=
  if s.status = .alive ∧ s.nutrition = 0 then
    takeDamageWithCause s dawnZeroNutritionDamage .starvation
  else
    s

/-- Apply linear Dawn Rest update for `ticksSlept` (0 if awake all night, up to 12,000 if slept at dusk).
    - If Rest reaches 0 after sleeping < 8h (or staying awake), inflicts 2 HP (`sleepDeprivation`).
    - Then, if still alive and Nutrition is 0 at Dawn, inflicts 1 HP (`starvation`). -/
def applyDawnRest (s : GameState) (ticksSlept : Nat) : GameState :=
  let newRest := applyRestAtDawn s.rest ticksSlept
  let rested := { s with rest := newRest }
  let afterSleep :=
    if newRest = 0 ∧ ticksSlept < fullNightTicks then
      takeDamageWithCause rested dawnZeroRestDamage .sleepDeprivation
    else
      rested
  applyDawnNutrition afterSleep

/-- Sleeping at any time during night (`tod >= 12,000`) on Ground or Bed, waking at Dawn (`24,000`). -/
def attemptSleep (s : GameState) (kind : SleepKind) : GameState :=
  if s.status ≠ .alive then s
  else if s.world.isNether = true ∨ isNightTime s.world.timeOfDay = false then s
  else
    let planned := nightSleepTicks s.world.timeOfDay
    let fatalOutdoorAttack := s.world.outdoors && sleepOverlapsNight s.world.timeOfDay planned
    if fatalOutdoorAttack = true then
      -- Attacked and killed in sleep outdoors; previous checkpoint is preserved untouched!
      { s with health := 0, lowestHealth := 0, status := .permadead, deathCause := .outdoorSleep }
    else
      let woken := applyDawnRest s planned
      if woken.status ≠ .alive then woken
      else if kind = .bed then
        -- Only a surviving Bed sleep overwrites the single checkpoint slot
        { woken with checkpoint := some (snapshotState woken .bedSleep) }
      else
        woken

/-- Dawn arrives while the player stayed awake: updates Rest as if 0 hours were slept, then checks Dawn Nutrition. -/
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
          deathCause := .none
          health := cp.health
          lowestHealth := cp.health
          nutrition := cp.nutrition
          hydration := cp.hydration
          temperature := cp.temperature
          rest := cp.rest }

/-- Hardcore settings lock: Difficulty stays Hard (3), Render Distance stays Tiny (3), and debug overlays stay OFF. -/
def attemptChangeSettings (s : GameState) (_newDiff _newRender : Nat) : GameState :=
  { s with
    difficulty := lockedDifficultyHard
    renderDistance := lockedRenderTiny
    f3DebugEnabled := false
    tempFieldDebug := false }

/-- The 3D Temperature Field debug screen is permanently disabled. -/
def toggleTempFieldDebug (s : GameState) : GameState :=
  { s with tempFieldDebug := false }

/-- The vanilla F3 debug screen is permanently disabled. -/
def toggleF3Debug (s : GameState) : GameState :=
  { s with f3DebugEnabled := false }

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
  | eat (isRaw : Bool)
  | drinkClean
  | drinkDirty
  | hydrationTick
  | sleep (kind : SleepKind)
  | dawnAwake
  | changeSettings (newDiff newRender : Nat)
  | toggleTempDebug
  | toggleF3Debug
  deriving DecidableEq, Repr

/-- Execute any living gameplay action. -/
def stepLiving (s : GameState) (a : LivingAction) : GameState :=
  match a with
  | .heal amt => attemptHeal s amt
  | .damage amt => takeDamage s amt
  | .eat isRaw => eatFood s isRaw
  | .drinkClean => drinkCleanWater s
  | .drinkDirty => drinkDirtyWater s
  | .hydrationTick => checkHydrationZero s
  | .sleep kind => attemptSleep s kind
  | .dawnAwake => dawnWithoutSleep s
  | .changeSettings d r => attemptChangeSettings s d r
  | .toggleTempDebug => toggleTempFieldDebug s
  | .toggleF3Debug => toggleF3Debug s

end HSB
