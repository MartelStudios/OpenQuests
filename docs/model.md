# OpenQuests model

Class diagrams of the quest model, split by module. Fields are the persisted ones; services,
systems, renderers and features are left out. Notes in red point at the inconsistencies listed at
the end.

## Core

A quest says where it came from in three fields that coexist: `origin` (the assignment and occasion
that opened its line), `grantedBy` (the quest whose completion handed it over) and `giver` (who
handed it out in the world). `QuestGiver` is polymorphic: mods register their kinds on
`QuestGiver.CODEC`, and a kind no installed mod registers loads as no giver. A `Line: Continue` assignment carries
`origin` and `giver` down a chain, and the giver's name fills the `{giver}` text parameter.

```mermaid
classDiagram
    direction LR

    namespace core_models {
        class OpenQuestAsset {
            <<abstract, asset>>
            String id
            String titleKey
            String descriptionKey
            boolean stopOnComplete
            boolean persistProgression
            boolean persistHistory
            boolean canBeAbandoned
            boolean autoTrack
            QuestVisibility visibility
            boolean announceOutcome
            QuestReward[] successfulRewards
            QuestReward[] failedRewards
            QuestReward[] abandonedRewards
            String successfulSound
            String failedSound
            String abandonedSound
            QuestConstraint[] constraints
            String[] categories
            +create() AbstractQuestProgression
        }
        class OpenQuestCategory {
            <<asset>>
            String id
            String nameKey
            Color backgroundColor
            Color textColor
        }
        class AbstractQuestProgression~Q~ {
            <<abstract>>
            UUID id
            String assetId
            UUID parentId
            QuestStateVersion stateVersion
            Set~UUID~ players
            Set~UUID~ abandonedPlayers
            QuestScope scope
            QuestOrigin origin
            UUID grantedBy
            QuestGiver giver
            Map~String,String[]~ tags
            Boolean persistHistory
            QuestVisibility visibility
            Boolean announceOutcome
            Instant startedAt
            Instant completedAt
            transient QuestReplica replica
            +update(QuestVisitor)
            +apply(QuestOperation) boolean
            +getAsset() OpenQuestAsset
        }
        class AbstractCompositeQuestProgression~Q~ {
            <<abstract>>
            UUID[] childIds
        }
        class QuestOperation~Q~ {
            <<interface>>
            +applyTo(Q) boolean
            +followedBy(QuestOperation) QuestOperation
        }
        class QuestReplica~Q~ {
            Stored stored
            List~QuestOperation~ pending
        }
        class QuestStateVersion {
            <<record>>
            QuestState state
            int version
        }
        class QuestState {
            <<enum>>
            IN_PROGRESS
            SUCCESSFUL
            FAILED
            ABANDONED
        }
        class QuestVisibility {
            <<abstract>>
            isReachedBy(run)
            forAsset(asset)
        }
        class BuiltInVisibility {
            Moment moment
        }
        class QuestGiver {
            <<abstract>>
            UUID npc
            String nameKey
            Instant since
        }
        class QuestOrigin {
            String assignmentId
            String questAssetId
            String occasion
        }
        class QuestScope {
            <<abstract>>
            +isReachable() boolean
            +getQuestIds() Collection
            +share(quest)
            +release(quest)
            +retire(quest)
            +outlives(worldId) boolean
        }
        class QuestCompletions {
            int successful
            int failed
            int abandoned
            Instant lastStartedAt
            Instant lastCompletedAt
        }
        class AssignmentRecords
        class AssignmentRecord {
            int count
            long lastAt
            String occasion
        }
        class HudSettings {
            Boolean visible
            Side side
            Integer offset
            Integer top
        }
    }

    namespace core_rules {
        class QuestConstraint {
            <<abstract>>
            String descriptionKey
        }
        class QuestReward {
            <<abstract>>
            boolean autoClaim
            +grant(sourceQuestId, player) boolean
        }
        class QuestVisitor~Q~ {
            <<interface>>
            +getQuestType() Class
            +progress(Q)
        }
        class SetStateVisitor
        class PlayerSetStateVisitor
    }

    namespace core_scopes {
        class UniverseQuestScope
        class WorldQuestScope
        class WorldsQuestScope {
            String group
        }
    }

    namespace core_assignments {
        class OpenQuestAssignment {
            <<asset>>
            String id
            AssignmentSource source
            AssignmentScope scope
            OpenQuestsAssignmentPolicy policy
            AssignmentPick pick
            double chance
            Line line
            String[] questAssetIds
        }
        class AssignmentSource {
            <<abstract>>
        }
        class OpenQuestsConnectSource
        class OpenQuestsEnterWorldSource
        class OpenQuestsScheduleSource
        class OpenQuestsOnDemandSource
        class AssignmentScope {
            <<abstract>>
            +reach(assignment, occasion, targets)
        }
        class OpenQuestsPlayerAssignmentScope
        class OpenQuestsUniverseAssignmentScope
        class AbstractWorldAssignmentScope {
            <<abstract>>
        }
        class OpenQuestsWorldAssignmentScope
        class OpenQuestsWorldsAssignmentScope
        class OpenQuestsTeamAssignmentScope
        class OpenQuestsChainAssignmentScope
        class OpenQuestsAssignmentPolicy {
            PerOccasion perOccasion
            WhileRunning whileRunning
            int max
        }
        class PerOccasion {
            <<enumeration>>
            ONCE
            EACH_TIME
        }
        class WhileRunning {
            <<enumeration>>
            STACK
            WAIT
            REPLACE
        }
        class AssignmentPick {
            <<abstract>>
        }
        class OpenQuestsAllPick
        class OpenQuestsOnePick
        class Line {
            <<enumeration>>
            NEW
            CONTINUE
        }
    }

    AbstractQuestProgression <|-- AbstractCompositeQuestProgression
    AbstractQuestProgression *-- QuestStateVersion
    AbstractQuestProgression *-- QuestReplica
    AbstractQuestProgression o-- QuestScope
    AbstractQuestProgression *-- QuestOrigin
    AbstractQuestProgression *-- QuestGiver
    AbstractQuestProgression ..> OpenQuestAsset : assetId
    AbstractQuestProgression ..> QuestOperation : apply
    AbstractQuestProgression ..> QuestVisitor : update
    QuestStateVersion --> QuestState
    OpenQuestAsset ..> AbstractQuestProgression : create
    OpenQuestAsset *-- QuestConstraint
    OpenQuestAsset *-- QuestReward
    OpenQuestAsset --> QuestVisibility
    QuestVisibility <|-- BuiltInVisibility
    OpenQuestAsset ..> OpenQuestCategory : categories
    QuestVisitor <|.. SetStateVisitor
    QuestVisitor <|.. PlayerSetStateVisitor
    QuestScope <|-- UniverseQuestScope
    QuestScope <|-- WorldQuestScope
    WorldQuestScope <|-- WorldsQuestScope
    AssignmentRecords *-- AssignmentRecord
    AssignmentRecord --> QuestCompletions
    OpenQuestAssignment *-- AssignmentSource
    OpenQuestAssignment *-- AssignmentScope
    OpenQuestAssignment *-- OpenQuestsAssignmentPolicy
    OpenQuestAssignment *-- AssignmentPick
    OpenQuestAssignment --> Line
    OpenQuestAssignment ..> OpenQuestAsset : questAssetIds
    AssignmentSource <|-- OpenQuestsConnectSource
    AssignmentSource <|-- OpenQuestsEnterWorldSource
    AssignmentSource <|-- OpenQuestsScheduleSource
    AssignmentSource <|-- OpenQuestsOnDemandSource
    AssignmentScope <|-- OpenQuestsPlayerAssignmentScope
    AssignmentScope <|-- OpenQuestsUniverseAssignmentScope
    AssignmentScope <|-- AbstractWorldAssignmentScope
    AbstractWorldAssignmentScope <|-- OpenQuestsWorldAssignmentScope
    AbstractWorldAssignmentScope <|-- OpenQuestsWorldsAssignmentScope
    AssignmentScope <|-- OpenQuestsChainAssignmentScope
    AssignmentScope <|-- OpenQuestsTeamAssignmentScope
    AssignmentScope ..> QuestScope : writes
    OpenQuestsAssignmentPolicy --> PerOccasion
    OpenQuestsAssignmentPolicy --> WhileRunning
    AssignmentPick <|-- OpenQuestsAllPick
    AssignmentPick <|-- OpenQuestsOnePick

    note for WorldsQuestScope "3. Worlds extends World here, siblings under AbstractWorld on the assignment side"
    note for QuestScope "3. Javadoc on the quest field says data only, yet it shares, releases and retires"
    note for HudSettings "4. UI setting in core models, next to QuestHudSettings in extension"
    note for AssignmentRecord "4. assignment bookkeeping in models, used only by assignments and persistence"
```

`QuestAssignmentService` handles arrivals through `onArrival(type, handler)` and pushed
occasions through `occur(type, occasionOf)`. `assignOnDemand` and `previewOnDemand` serve direct
calls. Sources describe where and how long occasions apply. A policy decides from the holder's
assignment history, and a pick selects among eligible quests. `OpenQuestsChainAssignmentScope` follows
the parent chain's sharing when the assignment uses `Line: Continue`.

## Extension

Core base classes appear as stubs. Each quest type is an asset and a progression; the visitor
that moves it is shown where it is shared.

```mermaid
classDiagram
    direction LR

    namespace core {
        class OpenQuestAsset {
            <<abstract, asset>>
        }
        class AbstractQuestProgression~Q~ {
            <<abstract>>
        }
        class AbstractCompositeQuestProgression~Q~ {
            <<abstract>>
        }
    }

    namespace extension_quantity {
        class QuantityQuestAsset {
            <<abstract>>
            int targetQuantity
        }
        class QuantityQuestProgression~Q~ {
            <<abstract>>
            int quantity
            Integer targetQuantity
        }
        class OpenQuestsItemFilter {
            String itemId
            String blockTag
            String resourceTypeId
        }
    }

    namespace extension_items {
        class ItemExchangeQuestAsset {
            <<abstract>>
            boolean antiAbuse
        }
        class ItemExchangeQuestProgression~Q~ {
            <<abstract>>
        }
        class OpenQuestsDropItemAsset {
            OpenQuestsItemFilter itemToDrop
        }
        class DropItemQuestProgression {
            OpenQuestsItemFilter itemToDrop
        }
        class OpenQuestsPickupItemAsset {
            OpenQuestsItemFilter itemToPickup
        }
        class PickupItemQuestProgression {
            OpenQuestsItemFilter itemToPickup
        }
        class OpenQuestsGatherAsset {
            OpenQuestsItemFilter itemToGather
        }
        class GatherQuestProgression {
            OpenQuestsItemFilter itemToGather
        }
        class OpenQuestsCastSpellAsset {
            OpenQuestsSpellFilter spellToCast
        }
        class CastSpellQuestProgression {
            OpenQuestsSpellFilter spellToCast
        }
        class OpenQuestsConsumeItemAsset {
            OpenQuestsItemFilter itemToConsume
        }
        class ConsumeItemQuestProgression {
            OpenQuestsItemFilter itemToConsume
        }
        class OpenQuestsCraftAsset {
            OpenQuestsItemFilter itemToCraft
        }
        class CraftQuestProgression {
            OpenQuestsItemFilter itemToCraft
        }
        class OpenQuestsInteractivelyPickupAsset {
            OpenQuestsItemFilter itemToPickup
        }
        class InteractivelyPickupQuestProgression {
            OpenQuestsItemFilter itemToPickup
        }
    }

    namespace extension_blocks {
        class BlockActionQuestAsset {
            <<abstract>>
            boolean antiAbuse
        }
        class BlockActionQuestProgression~Q~ {
            <<abstract>>
        }
        class OpenQuestsBreakBlockAsset {
            OpenQuestsItemFilter blockToBreak
        }
        class BreakBlockQuestProgression {
            OpenQuestsItemFilter blockToBreak
        }
        class OpenQuestsPlaceBlockAsset {
            OpenQuestsItemFilter blockToPlace
        }
        class PlaceBlockQuestProgression {
            OpenQuestsItemFilter blockToPlace
        }
        class OpenQuestsUseBlockAsset {
            OpenQuestsItemFilter blockToUse
        }
        class UseBlockQuestProgression {
            OpenQuestsItemFilter blockToUse
        }
    }

    namespace extension_playertick {
        class PlayerTickQuestProgression~Q~ {
            <<abstract>>
            double pending
        }
    }
    namespace extension_movement {
        class TravelQuestAsset {
            <<abstract>>
            Measure measure
        }
        class TravelQuestProgression~Q~ {
            <<abstract>>
        }
        class OpenQuestsWalkAsset
        class WalkQuestProgression
        class OpenQuestsRunAsset
        class RunQuestProgression
        class OpenQuestsSprintAsset
        class SprintQuestProgression
        class BoatQuestProgression~Q~ {
            <<abstract>>
        }
        class OpenQuestsRowAsset
        class RowQuestProgression
        class OpenQuestsSailAsset
        class SailQuestProgression
        class OpenQuestsJumpAsset
        class JumpQuestProgression {
            boolean wasJumping
        }
    }
    namespace extension_wait {
        class OpenQuestsWaitAsset
        class WaitQuestProgression
    }

    namespace extension_stat {
        class OpenQuestsLoseStatAsset {
            String stat
        }
        class LoseStatQuestProgression {
            double pending
        }
    }

    namespace extension_kill {
        class OpenQuestsKillNpcAsset {
            String npcGroupId
        }
        class KillNpcQuestProgression {
            String npcGroupId
        }
        class OpenQuestsKillPlayerAsset {
            String playerToKill
        }
        class KillPlayerQuestProgression {
            String playerToKill
        }
        class OpenQuestsLootNpcAsset {
            String itemId
            OpenQuestsLootNpcDrop[] drops
        }
        class LootNpcQuestProgression {
            int[] misses
        }
    }

    namespace extension_hit {
        class OpenQuestsHitNpcAsset {
            String npcGroupId
            OpenQuestsItemFilter weapon
            HitOutcome[] outcomes
        }
        class HitNpcQuestProgression {
            String npcGroupId
        }
    }

    namespace extension_other {
        class OpenQuestsCompositeAsset {
            String[] assetIds
            Operator operator
            boolean persistChildrenHistory
        }
        class CompositeQuestProgression {
            Map childOutcomes
            Map childVersions
        }
        class OpenQuestsEnterWorldAsset {
            WorldNamePattern worldNamePattern
        }
        class EnterWorldQuestProgression {
            WorldNamePattern worldNamePattern
        }
        class OpenQuestsOpenPageAsset {
            WorldNamePattern routerPattern
            WorldNamePattern routePattern
        }
        class OpenPageQuestProgression
        class OpenQuestsReachLocationAsset {
            Vector3d position
            double radius
            boolean showOnMap
        }
        class ReachLocationQuestProgression
        class OpenQuestsQuestStateAsset {
            String questAssetId
            QuestStateRequirement questStateRequirement
            boolean not
        }
        class QuestStateQuestProgression {
            String questAssetId
            QuestStateRequirement questStateRequirement
        }
        class OpenQuestsNoOpAsset
        class NoOpQuestProgression
    }

    OpenQuestAsset <|-- QuantityQuestAsset
    AbstractQuestProgression <|-- QuantityQuestProgression
    AbstractQuestProgression <|-- AbstractCompositeQuestProgression

    QuantityQuestAsset <|-- ItemExchangeQuestAsset
    QuantityQuestProgression <|-- ItemExchangeQuestProgression
    ItemExchangeQuestAsset <|-- OpenQuestsDropItemAsset
    ItemExchangeQuestProgression <|-- DropItemQuestProgression
    ItemExchangeQuestAsset <|-- OpenQuestsPickupItemAsset
    ItemExchangeQuestProgression <|-- PickupItemQuestProgression
    QuantityQuestAsset <|-- OpenQuestsGatherAsset
    QuantityQuestProgression <|-- GatherQuestProgression
    QuantityQuestAsset <|-- OpenQuestsConsumeItemAsset
    QuantityQuestProgression <|-- ConsumeItemQuestProgression
    QuantityQuestAsset <|-- OpenQuestsCastSpellAsset
    QuantityQuestProgression <|-- CastSpellQuestProgression
    QuantityQuestAsset <|-- OpenQuestsCraftAsset
    QuantityQuestProgression <|-- CraftQuestProgression
    QuantityQuestAsset <|-- OpenQuestsInteractivelyPickupAsset
    QuantityQuestProgression <|-- InteractivelyPickupQuestProgression

    QuantityQuestAsset <|-- BlockActionQuestAsset
    QuantityQuestProgression <|-- BlockActionQuestProgression
    BlockActionQuestAsset <|-- OpenQuestsBreakBlockAsset
    BlockActionQuestProgression <|-- BreakBlockQuestProgression
    BlockActionQuestAsset <|-- OpenQuestsPlaceBlockAsset
    BlockActionQuestProgression <|-- PlaceBlockQuestProgression
    QuantityQuestAsset <|-- OpenQuestsUseBlockAsset
    QuantityQuestProgression <|-- UseBlockQuestProgression

    QuantityQuestProgression <|-- PlayerTickQuestProgression
    QuantityQuestAsset <|-- TravelQuestAsset
    PlayerTickQuestProgression <|-- TravelQuestProgression
    TravelQuestAsset <|-- OpenQuestsWalkAsset
    TravelQuestProgression <|-- WalkQuestProgression
    TravelQuestAsset <|-- OpenQuestsRunAsset
    TravelQuestProgression <|-- RunQuestProgression
    TravelQuestAsset <|-- OpenQuestsSprintAsset
    TravelQuestProgression <|-- SprintQuestProgression
    TravelQuestProgression <|-- BoatQuestProgression
    TravelQuestAsset <|-- OpenQuestsRowAsset
    BoatQuestProgression <|-- RowQuestProgression
    TravelQuestAsset <|-- OpenQuestsSailAsset
    BoatQuestProgression <|-- SailQuestProgression
    QuantityQuestAsset <|-- OpenQuestsJumpAsset
    PlayerTickQuestProgression <|-- JumpQuestProgression
    QuantityQuestAsset <|-- OpenQuestsWaitAsset
    PlayerTickQuestProgression <|-- WaitQuestProgression
    QuantityQuestAsset <|-- OpenQuestsLoseStatAsset
    QuantityQuestProgression <|-- LoseStatQuestProgression

    QuantityQuestAsset <|-- OpenQuestsKillNpcAsset
    QuantityQuestProgression <|-- KillNpcQuestProgression
    QuantityQuestAsset <|-- OpenQuestsKillPlayerAsset
    QuantityQuestProgression <|-- KillPlayerQuestProgression
    QuantityQuestAsset <|-- OpenQuestsLootNpcAsset
    QuantityQuestProgression <|-- LootNpcQuestProgression
    QuantityQuestAsset <|-- OpenQuestsHitNpcAsset
    QuantityQuestProgression <|-- HitNpcQuestProgression

    OpenQuestAsset <|-- OpenQuestsCompositeAsset
    AbstractCompositeQuestProgression <|-- CompositeQuestProgression
    OpenQuestAsset <|-- OpenQuestsEnterWorldAsset
    AbstractQuestProgression <|-- EnterWorldQuestProgression
    OpenQuestAsset <|-- OpenQuestsOpenPageAsset
    AbstractQuestProgression <|-- OpenPageQuestProgression
    OpenQuestAsset <|-- OpenQuestsReachLocationAsset
    AbstractQuestProgression <|-- ReachLocationQuestProgression
    OpenQuestAsset <|-- OpenQuestsQuestStateAsset
    AbstractQuestProgression <|-- QuestStateQuestProgression
    OpenQuestAsset <|-- OpenQuestsNoOpAsset
    AbstractQuestProgression <|-- NoOpQuestProgression

    note for GatherQuestProgression "1. instance override of the asset parameter, ignored by the default title"
    note for ReachLocationQuestProgression "1. no instance override"
    note for OpenQuestsJumpAsset "2. no MovementQuestAsset: asset and progression trees diverge"
    note for OpenQuestsUseBlockAsset "2. a block action outside BlockAction"
    note for OpenQuestsGatherAsset "2. item quests split between ItemExchange and Quantity"
    note for OpenQuestsKillNpcAsset "2. NPC and player kills share a death system, not a base"
```

## Inconsistencies

1. **Instance overrides of asset parameters, unevenly honoured.** Fourteen types let an instance
   override its asset's parameter (`itemToGather`, `npcGroupId`, `playerToKill`...), and every
   counted quest its `targetQuantity`, so that a script can hand out a quest generated from a
   template asset (a daily bounty board, say). Nothing writes them yet, and they fall short of that
   use:
   - `getDefaultTitle` reads the asset's value, not the instance's, and kill player has no default
     title at all, so a generated quest reads the same as its template.
   - `ReachLocation`, `Travel` and `Composite` take no override; rewards, title and description
     cannot be overridden at all (`QuestRewardService` reads the asset's rewards).
   - The setters write the field directly: set after registration, the change is never marked
     dirty, and on a quest other servers write too it is never written at all. They hold only
     before registration, like `setPersistHistory`, but nothing says or checks so.
2. **Asset and progression trees do not mirror each other.** `JumpQuestProgression` sits under
   `PlayerTickQuestProgression`, `OpenQuestsJumpAsset` straight under `QuantityQuestAsset`. Block quests:
   break and place share `BlockAction`, use does not. Item quests: drop and pickup share
   `ItemExchange` (anti-abuse), gather, consume, craft and interactive pickup do not, although all
   six filter on a `OpenQuestsItemFilter`. Kill NPC and kill player share a death system and no base.
3. **Two parallel scope hierarchies of different shapes.** `QuestScope` (in `models`, subclasses in
   `scopes`) and `AssignmentScope` (in `assignments.scope`) both model universe, world and group of
   worlds, but `WorldsQuestScope extends WorldQuestScope` while the assignment side has two
   siblings under `AbstractWorldAssignmentScope`, and only the assignment side has a player scope.
   The quest's `scope` field is documented as data only, yet `QuestScope` shares, releases and
   retires quests.
4. **`models` mixes the quest model with player bookkeeping.** `QuestCompletions`,
   `AssignmentRecord(s)` and `HudSettings` are per-player records stored in `QuestStoreComponent`.
   `AssignmentRecord(s)` is only used by `assignments` and `persistence`; `HudSettings` is a UI
   setting in core while `QuestHudSettings` lives in the extension.
5. **Two ways to move a quest.** A `QuestVisitor` per type, often a thin wrapper around `apply`,
   and `QuestOperation`. The visitor is not a GoF visitor (no double dispatch) but a command typed
   by quest class. Families share one (`BlockActionVisitor`, `ItemExchangeVisitor`,
   `PlayerTickQuestVisitor`), every other type has its own, gather and consume included although
   they would fit the item family.
6. **Naming.** `GatherEvents` next to `CompositeQuestEvents` and `EnterWorldQuestEvents`;
   `*EventSystem`, `*Systems`, `*DeathSystem` for the same role; validators only for composite and
   enter world.
