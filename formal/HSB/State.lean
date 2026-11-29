/-!
# Layer 1: HSB Core State, Constants, and Read-Only Queries

All survival bars use fixed-point tenths (`0..200` represents `0.0..20.0`),
and ambient temperature uses thousandths (`0..1000` represents `0.000..1.000`).
This keeps all proofs in pure core Lean 4 (`Nat`/`Int`/`omega`) with zero Mathlib overhead.
-/

namespace HSB

-- Fixed-point constants mirroring HardcoreSurvivalMod.java
def maxHealth : Nat := 20
def maxBar : Nat := 200              -- 20.0 in tenths (Nutrition, Hydration, Temperature, Rest)
def foodNutritionGain : Nat := 10    --  1.0 in tenths (every food item restores exactly 1 Nutrition point)
def neutralTemp : Nat := 100         -- 10.0 in tenths
def drinkCooling : Nat := 40         --  4.0 in tenths
def tempComfortMin : Nat := 350      -- 0.350 ambient
def tempComfortMax : Nat := 700      -- 0.700 ambient
def fullNightTicks : Nat := 8000     -- 8 Minecraft hours (linear sleep baseline)
def restThresholdTenths : Nat := 80  -- 8.0 hours in tenths (1.0 Rest per hour relative to 8h)
def dawnZeroRestDamage : Nat := 2    -- 1 full Heart lost at Dawn if Rest hits 0 after < 8h sleep
def dayTicks : Nat := 24000
def duskStart : Nat := 12000         -- 6:00 PM (sleep window starts; 12h max sleep to Dawn)
def nightStart : Nat := 13000        -- Outdoor night danger starts
def nightEnd : Nat := 23000          -- Outdoor night danger ends
def lockedDifficultyHard : Nat := 3
def lockedRenderTiny : Nat := 3

inductive LifeStatus where
  | alive
  | permadead
  | ghost
  deriving DecidableEq, Repr

inductive HeldItem where
  | emptyHand
  | waterBucket
  | dirtyWaterBowl
  | cleanWater
  | thermometer
  | rawFood
  | safeFood
  | other
  deriving DecidableEq, Repr

inductive MenuScreen where
  | gameplay
  | pauseMenu
  | deathScreen
  | optionsScreen
  deriving DecidableEq, Repr

inductive TempIndicator where
  | greyCircle
  | fire
  | snowflake
  deriving DecidableEq, Repr

inductive SleepKind where
  | bed
  | ground
  deriving DecidableEq, Repr

inductive CheckpointSource where
  | initialSpawn
  | bedSleep
  deriving DecidableEq, Repr

structure Checkpoint where
  source : CheckpointSource
  health : Nat
  nutrition : Nat
  hydration : Nat
  temperature : Nat
  rest : Nat
  deriving DecidableEq, Repr

structure WorldEnv where
  timeOfDay : Nat       -- 0 .. 23999
  ambient : Nat         -- 0 .. 1000
  outdoors : Bool
  isNether : Bool
  isMultiplayer : Bool
  deriving DecidableEq, Repr

structure GameState where
  status : LifeStatus
  health : Nat
  lowestHealth : Nat
  nutrition : Nat
  hydration : Nat
  temperature : Nat
  rest : Nat
  heldItem : HeldItem
  sneaking : Bool
  difficulty : Nat
  renderDistance : Nat
  checkpoint : Option Checkpoint
  tempFieldDebug : Bool
  world : WorldEnv
  deriving DecidableEq, Repr

/-- True when `tod` is within the night sleep window [12,000 .. 24,000) (Dusk through Dawn). -/
def isNightTime (tod : Nat) : Bool :=
  decide (tod ≥ duskStart ∧ tod < dayTicks)

/-- Ticks slept when going to sleep at `tod` and waking at Dawn (`24,000`). -/
def nightSleepTicks (tod : Nat) : Nat :=
  if tod ≥ duskStart ∧ tod < dayTicks then dayTicks - tod else 0

/-- True when a sleep starting at `tod` for `planned` ticks intersects outdoor night danger [13000..23000). -/
def sleepOverlapsNight (tod planned : Nat) : Bool :=
  decide ((tod ≥ nightStart ∧ tod < nightEnd) ∨ (tod < nightStart ∧ tod + planned ≥ nightStart))

/-- Linear real-life Dawn Rest update (in tenths, 1.0 Rest point per hour relative to 8h baseline):
    - `ticksSlept = 0` (all-nighter at Dawn): `-8.0` Rest (`-80` tenths)
    - `ticksSlept < 8,000` (short night): `-(8 - hours)` Rest linearly
    - `ticksSlept = 8,000` (8h baseline): `0` change
    - `ticksSlept > 8,000` (up to 12h from Dusk): `+(hours - 8)` Rest recovery, capped at `20.0` -/
def applyRestAtDawn (rest ticksSlept : Nat) : Nat :=
  let sleptTenths := ticksSlept / 100
  if sleptTenths ≥ restThresholdTenths then
    min maxBar (rest + (sleptTenths - restThresholdTenths))
  else
    rest - (restThresholdTenths - sleptTenths)

/-- Walking & swimming speed percentage linearly tied to Rest (`50%` at `0/20` .. `100%` at `20/20`). -/
def walkSpeedPct (rest : Nat) : Nat :=
  50 + (min rest maxBar * 50) / maxBar

/-- Block mining speed percentage linearly tied to Rest (`40%` at `0/20` .. `100%` at `20/20`). -/
def miningSpeedPct (rest : Nat) : Nat :=
  40 + (min rest maxBar * 60) / maxBar

/-- Centered HUD thermal indicator between Hearts and Drumsticks. -/
def hudTempIndicator (ambient : Nat) : TempIndicator :=
  if ambient > tempComfortMax then .fire
  else if ambient < tempComfortMin then .snowflake
  else .greyCircle

/-- Precise Celsius HUD is visible exclusively while alive and holding the Thermometer item. -/
def canSeeCelsiusHud (s : GameState) : Bool :=
  s.status == .alive && s.heldItem == .thermometer

/-- Ambient [0..1000] mapped to Celsius in tenths (-20.0 C .. +50.0 C = -200 .. +500). -/
def ambientToCelsiusTenths (ambient : Nat) : Int :=
  -200 + (Int.ofNat (min ambient 1000) * 7) / 10

/-- Body temperature [0..200] mapped to Celsius in tenths (32.0 C .. 42.0 C = 320 .. 420). -/
def bodyToCelsiusTenths (bodyTemp : Nat) : Int :=
  320 + Int.ofNat (min bodyTemp maxBar) / 2

/-- True iff the player is allowed to reload their checkpoint save on the given screen.
    In Singleplayer, the Death Screen and Spectator Ghost menu reload the single world checkpoint.
    In Multiplayer, any player's death automatically rolls the entire shared world back to the single world checkpoint. -/
def canReloadCheckpoint (s : GameState) (screen : MenuScreen) : Bool :=
  s.checkpoint.isSome &&
  ((s.status == .permadead && screen == .deathScreen) ||
   (s.status == .ghost && screen == .pauseMenu))

/-- Shared co-op party state with a SINGLE world checkpoint for all players. -/
structure CoopWorldState where
  worldRevision : Nat
  savedRevision : Nat
  allPlayersAlive : Bool
  deriving DecidableEq, Repr

/-- True iff a non-empty list of players all slept in a Bed on the same night. -/
def allSleptInBeds (kinds : List SleepKind) : Bool :=
  !kinds.isEmpty && kinds.all (fun k => k == .bed)

/-- Snapshot helper capturing the player's current state into a checkpoint. -/
def snapshotState (s : GameState) (src : CheckpointSource) : Checkpoint :=
  { source := src
    health := s.health
    nutrition := s.nutrition
    hydration := s.hydration
    temperature := s.temperature
    rest := s.rest }

/-- Whether a player is allowed to drink water (thirsty OR overheating above neutral 10.0). -/
def canDrinkWater (s : GameState) : Bool :=
  decide (s.status = .alive ∧ (s.hydration < maxBar ∨ s.temperature > neutralTemp))

/-- Cool body temperature by 4.0 toward neutral 10.0 without ever dipping below 10.0. -/
def coolFromDrinking (temp : Nat) : Nat :=
  if temp > neutralTemp then max neutralTemp (temp - drinkCooling) else temp

/-- Well-formedness invariant maintained across gameplay states. -/
def validState (s : GameState) : Prop :=
  s.health ≤ maxHealth ∧
  s.lowestHealth ≤ maxHealth ∧
  s.health ≤ s.lowestHealth ∧
  s.nutrition ≤ maxBar ∧
  s.hydration ≤ maxBar ∧
  s.temperature ≤ maxBar ∧
  s.rest ≤ maxBar ∧
  s.difficulty = lockedDifficultyHard ∧
  s.renderDistance = lockedRenderTiny

end HSB
