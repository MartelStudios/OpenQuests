# OpenQuests reference

The full technical reference of OpenQuests, for contributors and for the author skill, which ships a copy.
To learn OpenQuests, read the [documentation](https://docs.martelstudios.net) instead.

Quests are split in two: an **asset** describes a quest (its title, its parameters, its rewards) and
is authored as JSON and editable in the AssetEditor, while a **quest progression** carries players
progression and is persisted on its own. The two are linked by the asset id, so editing a quest
definition never touches saved progression.

<img src="images/quest-tracker.png" alt="The quest tracker showing a composite quest: Introduction, holding Master the basics with its four gathering and crafting steps, an OR rule, and Skip Intro" width="420">

One quest, as the tracker draws it. *Introduction* combines its two children with `OR`, so either
branch ends it, hence the rule between them. *Master the basics* combines its own four with `AND`,
and nests one level further. *Gather fibre* is done: complete icon, greyed, counter dropped. The two
grey lines are short descriptions, shown whenever a quest has one.

## Modules

| Module | Plugin | Role |
| --- | --- | --- |
| `quests` | `OpenQuests` | The system (assets, progression, scopes, history, rewards) in `...openquests.core`, and the quest types, rewards, tracker HUD and journal shipped on top in `...openquests.extension`, one package per feature. |
| `navigation` | `OpenNavigation` | Required by OpenQuests, OpenMenu and OpenSettings. Keeps the history behind the back button of an interface. |
| `notifications` | `OpenNotifications` | Required by OpenQuests. Plays event titles and banners one after the other, whichever mod sends them. See [OpenNotifications](opennotifications.md). |

Built-in quest types only run for assets that use them, so a mod can build its own types on
`OpenQuests` and ignore the rest; the `extension` packages are the reference for how to add one.
Up to v5 the system shipped apart as `OpenQuestsCore`; OpenQuests 6 replaces both.

## Concepts

| Piece | Role |
| --- | --- |
| `OpenQuestAsset` | Immutable definition loaded from `OpenQuests/Quests/*.json`. Polymorphic on `"Type"`. |
| `AbstractQuestProgression` | Runtime instance holding state, assignees and progression. Polymorphic on `"Type"`. |
| `AbstractCompositeQuestProgression` | A quest made of other quests, and the only kind with children. |
| `QuestVisitor` | Carries the context of an event to the quests it can progress. |
| `QuestReward` | What a terminal state grants. Polymorphic on `"Type"`. |
| `QuestProgressionService` | Entry point: register, progress, complete, unregister. |
| `QuestStorage` | Where all of it is kept. Pluggable: JSON files or a JDBC database. |

### Handing quests out

A quest asset says what is asked, never who plays it or when it starts: that is written beside it.
A quest is handed out in one of three ways, and the prerequisites of a quest are other quests.

- **By an assignment**: an `OpenQuestAssignment` asset names quests, the moment they are handed
  out and who to ([assignments](#assignments)).
- **On demand**: a dialogue answer (`AssignQuest`), a quest reward (`GrantQuest`), or an item
  interaction (`OpenQuestsAssign`) asks an assignment to hand quests out. A `GrantQuest`
  follow-up keeps the chain's giver, so its texts and targets can still name the same NPC.
- **Explicitly**: `QuestProgressionService.assignQuest(asset, playerId)`, from a command or from
  your own plugin.

Each of these asks the [constraints](#constraints) of the asset first, and so do the scopes as
they add a player to a quest they share: `assignQuest` and `joinQuest` return nothing for a player
refused, and register nothing either. A quest refused on connection is offered again on the next
one. A scope never hands back a quest that is over or that the player gave up: `joinQuest` leaves
both out, so coming back into a world, or reconnecting, is not taking them up again. The steps of
a chain are handed out by the chain, so only the chain is asked.
`registerQuest(asset).addPlayer(playerId)` still hands a quest out asking nobody, for a game mode
that decides on its own.

#### Assignments

An `OpenQuestAssignment` under `OpenQuests/Assignments/` names the quests to hand out in
`QuestAssetIds`. Its required `Source` says when an occasion comes, its `Scope` says who it is
for, and its `Policy` says how often. `Pick` and `Chance` control the draw, and `Line` says
whether the quest starts a line or continues one. Several assignments can name the same quest.

For v5 packs, see [Moving a pack to OpenQuests 6](https://github.com/MartelStudios/OpenSeries/blob/main/docs/migration-v6.md) before starting v6.

```json
{
  "Source": { "Type": "EnterWorld", "WorldNamePattern": "instance-Dungeons-Dungeon_Goblin-.*" },
  "Scope": { "Type": "World" },
  "QuestAssetIds": ["GoblinLairRats"]
}
```

| Part | Value | Meaning |
| --- | --- | --- |
| `Source` | `Connect` | as a player connects |
| | `EnterWorld` | as a player enters a world whose whole name matches its `WorldNamePattern`, any world without one; connecting into a world counts |
| | `Schedule` | on the date and time `At` (ISO, with its offset) and, given `Every` (an ISO duration), on every period from it |
| | `OnDemand` | when a dialogue action, reward or item interaction asks; an item or an answer happens in the world the player stands in, any world for `Worlds` |
| | `LivingWorldQuestsRunStarted`, `LivingWorldQuestsForecastChanged` | occasions added by the Living World Quests integration |
| `Scope` | `Player` (default) | a quest of their own for the player the occasion concerns, theirs to keep |
| | `World` | one quest per world, shared by everyone inside: the world entered or used in, or each open world its own `WorldNamePattern` names |
| | `Worlds` | one quest shared by a whole group of worlds: those its own `WorldNamePattern` names, or those its source happens in |
| | `Universe` | one quest for the whole server |
| | `Team` | one quest per team of its `TeamType`, shared by every member online or not: the occasion's player's team, or on a schedule each team with a member online, once |
| | `Chain` | one follow-up shared the way the parent chain is, with `Line: Continue` |
| `Policy.PerOccasion` | `Once` (default), `EachTime` | once per occasion or at every happening. A lasting occasion is offered at most once per holder either way |
| `Policy.WhileRunning` | `Stack` (default), `Wait`, `Replace` | hand out while an earlier line runs, skip while it runs, or fail it and hand out again |
| `Policy.Max` | integer, `0` by default | maximum hand-outs per holder and quest from this assignment. Zero means no limit |
| `Pick` | `All` (default), `One` | offer every eligible quest, or draw one by `Weights` keyed by quest id. An omitted weight is 1 |
| `Chance` | 0 to 1, default 1 | probability of handing anything out, rolled once per holder per occasion |
| `Line` | `New` (default), `Continue` | open a new line or inherit the parent quest's chain origin and giver |

What counts as the same occasion depends on the scope. For a player the world they entered is
part of it, since they move, while for a world or the server it is not. `Once` hands a quest out
for good on connection, and once per player and world entered, or once per world.

Under a `Schedule` the period is part of the occasion too, so `Once` hands each period out once. A
period is handed to the holders reached while it lasts: those online as it begins, a player as they
connect, a world as it is found open. Nobody is handed a period they were away for, and a player
back after weeks finds the current one only. The schedule is looked at every thirty seconds, and a
period that began while the server was down is handed out as it comes back.

```json
{
  "Source": { "Type": "Schedule", "At": "2026-10-10T18:00:00Z", "Every": "P7D" },
  "Scope": { "Type": "Universe" },
  "Policy": { "PerOccasion": "EachTime", "WhileRunning": "Replace" },
  "QuestAssetIds": ["WeeklyHunt"]
}
```

The quest's own constraints still decide whether a player takes it, and one refused is offered again
next time: `Max` counts what this assignment handed out, `MaxQuests` how many quests from the
asset the player has had, wherever they came from.

What was handed out is written down per holder, by assignment and then by quest, as `Count`,
`LastAt` and `Occasion`. A player's records travel in their own; a world's and the server's live in
a store of their own, keyed like their index and written conditionally, so servers sharing a
database never hand the same occasion out twice. Those records are read once and kept in memory: a
copy another server made stale only loses its claim, which reads them again and decides once more.
The record is written before the quest is created, so a server stopping in between loses that
occasion rather than handing it out twice. A quest's `Origin` records the assignment, quest and
occasion that opened its line. `Wait` waits for that line to end and `Replace` fails it.
`Line: Continue` inherits the parent chain's origin and giver. It needs `Player` or `Chain`
scope and leaves `WhileRunning` unset because the assignment that opened the line controls it.

A `Worlds` group is named after its assignment and kept as an index of its own, `worlds:<id>`, next
to the worlds'. Each world of the group takes its running quests up as someone enters it, whatever
the source, so entering a second arena joins the quest the first one started, and a schedule
reaches arenas opened mid-period. A group never closes: its quests outlive every one of its worlds
closing, wait in its index for the next one entered, and end on their own terms (completed, a
`TimeLimit` or a `Deadline`) or as the assignment replaces them.

An assignment that cannot mean anything is refused as it loads: a malformed pattern, a malformed
date, or a `World` or `Worlds` scope naming no worlds under a source that happens in none.
Load checks also reject a negative `Max`, a `Chance` outside 0 to 1, any nonpositive weight or
weight for an unlisted quest, and incompatible `Line` and `Scope` settings.

`OnDemand` assignments are named by `Assignment` on `AssignQuest`, `GrantQuest` or
`OpenQuestsAssign`. That field takes an assignment id or an assignment written inline, whose
`Source` may be left out: it is then `OnDemand`. An assignment file always names its `Source`. Over the
occasion "use", `PerOccasion: Once` hands out once for good per holder (once per parent quest for
a continuation), and `EachTime` offers at every use. A caller naming another source is refused
when used. The server logs it and hands nothing out.

`OpenQuestsAssign` is an item interaction. It does not take the item itself: put a
`ModifyInventory` in its `Next`, which runs only when the use succeeds.

```json
{
  "Type": "OpenQuestsAssign",
  "Assignment": "MyPack_QuestScrollOffer",
  "Next": { "Type": "ModifyInventory", "AdjustHeldItemQuantity": -1 }
}
```

A use that hands out a quest or misses its `Chance` succeeds, so `Next` consumes the item. If
nothing is eligible, the interaction fails: `Next` does not run, the player keeps the item and
receives a message. A `ModifyInventory` placed after it in the same list runs either way. For `Line: Continue` the interaction reads the
parent quest's UUID from the item metadata key `OpenQuestsParentQuest`.

An inline assignment gets the id of its position in the containing asset, such as
`*Quest_SuccessfulRewards_1_Assignment`. Moving it in a list or inserting a reward before it
restarts its records. Give an assignment its own file if its records matter or it is reused.

Plugins register source, scope and pick types on `AssignmentSource.CODEC`,
`AssignmentScope.CODEC` and `AssignmentPick.CODEC`. `OpenQuestsAssignmentPolicy` is a plain object. Register
arrival handlers with `QuestAssignmentService.onArrival(type, handler)` and push occasions with
`occur(type, occasionOf)`. For on-demand calls use `assignOnDemand(assignment, occasion)` or
`previewOnDemand(assignment, occasion)` to see what the next hand-out would do. A scope reaches
holders through its `AssignmentTargets`, and the policy decides from the `AssignmentHistory`.

A quest gating on another one is a `QuestState` quest, usually as the child of a composite. Since a
quest holds a state rather than a boolean, "not yet" and "failed" stay distinct, which is what
lets a composite fail rather than hang.

### Quests made of quests

The core keeps one tree. Every progression may name a parent, `getParentId()`, and only a
composite may have children: `AbstractCompositeQuestProgression` lists its steps, hands its players
down to them, and is the one place a step's parent is written, through `adopt(child)` before the
step is registered. A step is an ordinary quest all the same, with its own record, its own asset
and its own progression.

What a group makes of how its steps end is left to the type built on it: `Composite`, in
`OpenQuests`, is the one combining them with `AND` or `OR`.

A quest a reward hands over is not a step of the one that paid for it: that is a lineage, written
as `getGrantedBy()` on the quest handed over, not a part of a whole. Tags are left to the assets:
nothing the core or a built-in reward keeps track of is written as one.

### Scopes

A quest knows its players: `AbstractQuestProgression` is the single source of truth, and
`QuestStoreComponent` is the reverse index a session reads it back through. Scope is applied from
the outside, from `core/scopes/`, and each scope package is self-contained: the rest of the core
never depends on it, only the reverse.

A scope sharing a quest writes itself on it as `getScope()`, data the quest never acts on: a
`QuestScope` registered under a `"Type"` (`World` with its worlds, `Worlds` with its group as well,
`Universe`, `Team` with its team id), `null` for a quest
its players hold on their own. Each kind says how a quest it holds is shared, let go of, and
whether it outlives a world closing. A `GrantQuest` with `Chain` scope keeps a chain in its
scope, a quest leaving for good leaves its indexes, and a closing world settles its quests. A plugin adds its own by registering it on `QuestScope.CODEC`.

#### Player scope
Quests assigned to named players, the default path.

#### Universe scope
Quests assigned to every player on the server. Useful for community goals:
- Reach 100 unique players
- Kill 1 000 000 skeletons

#### World scope
Quests assigned to every player entering a world, and removed when they leave. Useful for
instanced events:
- Slay the Devil Boss
- Reach the 10th zombie wave

A world quest is created with `/oquest create world`, or by an [assignment](#assignments) with the
`World` scope, which is how every copy of an instance opens with its own. A `GrantQuest` with
`Chain` scope paid by a world quest hands its follow-ups to the same world, once as the quest ends, which keeps a
dungeon line shared from its first quest to its last. A step of a `Composite` hands its follow-ups
on the way its outermost quest is shared. A chain whose world has closed in the meantime hands each
of its players their own.

Only what is still running is removed: a quest that ended while the player was there stays in
their journal, and one they left before its end does not.

A world that closes for good, an instance done with or a world removed, fails the quests it still
runs: they could not be finished before the end of their world, however they were created. Its
index and its assignment records go with it, and a quest no journal holds is deleted. A crash keeps everything, the world
being reloaded, and so does a server stop, which removes no world. A quest another open world
still shares goes on there.

#### Team scope
One quest per team, shared by every member: a party of friends playing one adventure together,
or a faction progressing together on an MMO server. A team is of a team type, an asset under
`Server/OpenQuests/TeamTypes/`:

```json
{ "NameKey": "openquests.team_type.party", "PersonalTeam": true }
```

With `PersonalTeam`, every player always has a team of that type, one of their own until they join
another, created as they connect: a party. Without it, a player has one only once an admin puts
them in one: a faction. The `party` type ships in the extension jar, so every pack reaches the same
parties by naming it. A pack redeclaring `party` replaces it, harmless only if the two match; a
type of a pack's own carries its prefix (`<Mod>_<Name>`).

A team is a stored document (a generated id, a name, an owner, its members in order, pending
invitations), written over the version it was read at, so servers sharing one storage never lose a
change. A quest shared with a team is bound to every member, online or not, so the absent are paid
like the others. Joining a team joins its running quests whatever their constraints say, and pays
nothing of the past. Leaving takes the player off them; the owner leaving passes ownership to the
first member left. Leaving a `PersonalTeam` type gives the player a new team of their own holding
a copy of the running quests, so they go on alone from where they were; one already alone in it
stays where they are. A team left empty is
disbanded, its running quests and records with it, which is why joining another team from one the
player is alone in asks for `--confirm`. A `GrantQuest` with `Chain` scope hands a team chain's
follow-ups to the same team, once.

Teams are sized for parties and small factions, up to about 50 members. Every shared quest binds
each member, a member joining binds every running quest, and an ending leaves a message for each
absent member, so the cost of a quest grows with the team. Servers sharing one storage must run the
same OpenQuests version: an older one drops the teams from the records it writes and deletes team
messages unread.

Membership moves, personal quest copies, inherited assignment history and their notification commit
together in SQL. The disk backend journals the same move and finishes an interrupted write before
the next team operation or at startup. A player's team cache is rebuilt from authoritative
membership, not trusted to recover a move after a crash. JDBC keeps a player-to-team index for this
lookup; the added `team_guard` and `team_member` tables are created alongside existing saves.
Team commands perform storage work off the world thread and report failures rather than announcing
a move that never committed. Notifications are retried and ordered so an old one cannot replace a
newer membership in the player's session.

A connection assignment scoped to `Team` is remembered by that team. Leaving a personal team
copies this assignment history, so going on alone does not restart its introduction. A new team
created without inherited history can receive it, and joining another team follows that team's
running story rather than the joining player's past completions.

### Storage

Where a quest is kept is decided by one interface, `QuestStorage`, and named in `config.json`.
Everything above it (services, scopes, the journal) is written against it and never learns which
backend answered.

| Backend | `"Type"` | For |
| --- | --- | --- |
| Disk | `Disk` | JSON files under the universe directory. The default, and what a single server wants. |
| JDBC | `Jdbc` | A relational database: tens of thousands of quests, and several servers sharing them. |

#### Which one

Disk is for a solo world or a server among friends. Memory is not what decides: a progression
costs about 700 bytes in memory, so ten thousand of them fit in 7 MiB. What gives first is the
file system: one file per quest, one read per quest a connecting player holds, and three file
operations per quest a save pass writes.

Move to JDBC past a few dozen regular players or a few thousand stored quests, and straight away
if two servers share the same players: files cannot do that at all.

A backend answers for four kinds of record, each through a port of its own, so a caller depends on
the one it uses:

- **progressions** (`ProgressionStore`): one document per quest, with a version that grows with
  every write. A quest several servers write is written one change at a time over its latest
  version;
- **indexes** (`IndexStore`), a named set of running quest ids, which is how a scope remembers
  what it shares: `universe`, `world:<uuid>` per world, `worlds:<group>` per group of worlds. Written
  member by member, never replaced whole;
- **players** (`PlayerStore`), what a player carries besides their quests: the catalogue they have
  already been offered, what they are still owed, how each asset ended for them so far, and the
  messages other servers left them;
- **assignment records** (`AssignmentStore`), what each assignment handed a world, a group or the
  server, written conditionally.

Who holds a quest is read off the quest itself: `AbstractQuestProgression.getPlayers()` is the
source of truth, and a backend keeps whatever reverse index it needs to answer "the quests of this
player" in one lookup.

#### Configuration

`config.json`, in the plugin's data directory, written with its defaults on first boot:

```json
{
  "Storage": { "Type": "Disk", "Path": "quests" },
  "SaveIntervalMinutes": 5
}
```

For JDBC:

```json
{
  "Storage": {
    "Type": "Jdbc",
    "Url": "jdbc:postgresql://localhost:5432/openquests",
    "User": "openquests",
    "Password": "…",
    "DriverPath": "libs/postgresql-42.7.4.jar"
  },
  "SaveIntervalMinutes": 5,
  "SyncSeconds": 5
}
```

| Key | Default | |
| --- | --- | --- |
| `Url` | none | Required. The dialect is read off it. |
| `User`, `Password` | none | Left out for a URL carrying its own credentials. |
| `DriverPath` | none | The driver jar, relative to the server directory. No driver is shipped, so one database is not chosen for you and a driver is updated without waiting for a release. Left out for a driver already on the classpath. |
| `DriverClass` | none | Left out for a driver jar that declares itself, which every current one does. |
| `TablePrefix` | `openquests_` | Letters, digits and underscores. |
| `PoolSize` | `8` | Connections held open. |
| `ConnectionTimeoutSeconds` | `10` | How long a caller waits for one. |
| `CreateSchema` | `true` | Turn off where the schema is managed elsewhere. |
| `Dialect` | from the URL | `Postgresql`, `Mysql`, `Mariadb`, `Sqlite`, `H2`, `Generic`. Only for a database reached through a proxy borrowing another vendor's URL scheme. |

`SyncSeconds`, at the top level, is how often servers sharing the database look for each other's
writes (5 by default), which bounds how late one sees another's progress. A server needs no name:
it tells itself apart on its own each time it starts.

PostgreSQL, MySQL, MariaDB and SQLite are spoken natively; anything else falls back to plain
SQL-92 and works.

#### Schema

```
openquests_schema_version (version)
openquests_quest          (id, asset_id, state, completed_at, data, version, updated_at, created_at)
openquests_quest_player   (quest_id, player_id, abandoned)
openquests_quest_index    (index_key, quest_id)
openquests_player         (player_id, data, updated_at, host, host_until)
openquests_player_message (id, player_id, data, created_at)
openquests_quest_assignment (holder_key, assignment_id, quest_asset_id, handed_count, last_at, occasion)
```

A quest's `data` is the same JSON the disk backend writes, so a quest written by one backend is
readable by the other. `version` grows with every write of the quest. `state` and `completed_at`
repeat what the document says, so counting what is running is a query rather than a scan. Tables
an older version wrote, or of another layout, stop the server with a message rather than being
misread: drop them, or name another `TablePrefix`.

#### Several servers on one database

The database is the one source of truth, and every record in it has a single writer at a time.

**A player** is hosted by one server. Connecting takes the player for this server, after the server
they come from has written them out and let go: their quests, catalogue and debts are read as that
server left them, never before. The hold is renewed every few seconds, so a server that stops
answering gives its players up within a minute, and a write from a server that lost a player is
refused rather than undoing the newer one. What another server owes a player, a reward or an ending
to count, is left as a message the host takes in, now or at their next connection, and lets go of
in the same write as the record that took it in.

**A quest several servers hold at once**, a universe quest or one a group of worlds shares, is
written one change at a time, whatever the change: progress, a player joining or giving up, a tag,
an end.

- **A change is made here at once**, so the players see it straight away, and kept.
- **Writing the quest makes the kept changes again on its latest version**, then writes it over
  that version only. A server that wrote in between costs one more read: nothing it wrote is
  undone, and two servers counting at once both count. Who holds the quest is written in the same
  transaction, from the same document.
- **A change of state is heard once it is written**, by the write that made it: that server pays
  what an end pays, a player another server hosts finding the reward in a message. A write that
  finds the change made already pays nothing, and the server learns of it like any other news.
- **Every few seconds** (`SyncSeconds`) each server writes what it kept and reads back the shared
  quests whose version moved: the players see the progress made elsewhere. An ended quest nobody
  holds stays readable for a day, so a server that has not heard yet learns of the end rather than
  ending the quest a second time.
- **Indexes are written member by member** and followed the same way, so a universe quest one
  server starts reaches the players of every other. A quest is written before any index lists it,
  so a server following the index always finds the quest.

A world lives on one server, so a world quest is that server's alone; so is a player's own quest
while they are on it.

A quest type takes nothing special to be shared, but two rules. It changes the quest only through
operations: a visitor reads whatever it needs, once, and says what happened with
`quest.apply(operation)`, an operation being a small record that reads nothing but the quest it is
made on, so that another copy makes it again the same way. A type declares the operations it
understands next to its fields, `QuantityQuestProgression.Add` for every counted type, and its
subtypes inherit them. And no field it is written as is `final`. A type with a `final` field is
refused as it registers, and a change made past `apply()` is reported, then only ever written as a
copy of the whole quest.

#### Where the config file lives

`config.json` sits in the plugin data directory, which is `mods/MartelStudios_OpenQuests/` on an
installed server. Up to v5 it lived in `mods/MartelStudios_OpenQuestsCore/`: OpenQuests 6 copies it
from there on its first start when the new one is missing, and leaves the old file alone. Two cases
where the data directory is the wrong place, and both are answered by naming another file:

- the Gradle workspace deletes and re-links that directory on every `runAllMods`, so nothing written
  there survives to the next launch;
- a database password is the last thing to leave sitting in the mods directory.

Set `OPENQUESTS_CONFIG`, or the system property `openquests.config`, to a path. It replaces
`config.json` whole, and a path that cannot be read stops the server rather than quietly falling
back to files.

The dev run reads the same path from the `openquests.config` Gradle property, which
`gradle.properties` already carries commented out. Uncomment it and every launch picks it up,
whatever shell or IDE started it:

```properties
openquests.config = run/openquests-jdbc.json
```

`-Popenquests.config=…` on the command line works from bash and from `cmd`, but **not** from
PowerShell: it splits an argument holding a dot before `gradlew.bat` ever sees it, and Gradle is
handed `-Popenquests` and `.config=…` as two arguments. Neither quoting nor `--%` avoids it.

#### Coming from an earlier version

Quests used to travel two ways: one held by a single player went inside that player's entity file,
one shared by several got a file of its own. The first is what left the system with nothing to put
behind an interface, since nothing above could be told where a quest was without also being told
how many players it had. Every quest now gets a record of its own.

Shared quests carry over untouched: same directory, same format. What a player's entity file held
(their solo quests, the catalogue they had been offered, what they were owed) is not read any more,
and those players start over. None of it is destroyed: the server keeps the data of a component it
does not recognise, so it is still sitting in the entity files under `Unknown` for a migration to
read.

#### Writing a backend

Register a provider and name it in the config:

```java
QuestStorageProvider.CODEC.register("Redis", RedisStorageProvider.class, RedisStorageProvider.CODEC);
```

The provider builds a `QuestStorage`, which is every port at once. Keep the guarantees the ports
state, since several servers rely on them: a quest is written only over the version it was read
at, with who holds it in the same write, and a write overtaken says so; an index only member by
member; a player record only while the server hosts the player, the next server waiting a while
for the last one to let go before taking over; an assignment hand-out only if nothing else wrote
first; an ended quest done away with stays readable a while longer; a message is let go of in the
same write as the record that took it in. `isShared()` says whether other servers may write the
backend at once.

### Lifecycle

A quest is created from its asset, progresses through visitors, and on reaching a terminal state
(`SUCCESSFUL`, `FAILED`, `ABANDONED`) is archived into each assignee's history and unregistered.
Rewards are granted immediately when `AutoClaim` is set; one that could not be granted (a full
inventory, an offline player) stays pending on the history record and is retried on the next
world entry.

Three asset flags change what a quest does when it completes:

| Flag | Default | Effect when `false` |
| --- | --- | --- |
| `StopOnComplete` | `true` | The quest keeps running once complete, staying re-evaluable, so its state can still change. Nothing is recorded and no reward is granted until it stops. |
| `PersistProgression` | `true` | Progression is never written down; a restart forgets it. |
| `PersistHistory` | `true` | Nothing is recorded on completion. Rewards not granted on the spot are lost, since nothing is left to retry them from. |

`PersistHistory` can also be set on a running quest, which is how a composite applies its
`PersistChildrenHistory` flag, off by default, so the steps of a chain do not pile up in the
log next to the chain itself. Turn it on for children carrying rewards of their own: a reward
that could not be granted on the spot has nowhere to wait.

Every outcome is also counted in the record of each player holding the quest, per asset: how many
of its quests ended successful, failed or abandoned for them, when the last one started and when
it ended. The count lives in the player record rather than in the history, so an asset setting
`PersistHistory: false` is counted all the same. A player who gave a shared quest up is counted as
abandoning it when the quest ends rather than when they leave, so one who comes back and sees it
through counts once. `QuestPlayerStateService.getCompletions(playerId, assetId)` reads it back.

A quest read back whose asset is gone, or is now of another type than the one the quest was saved
as, is set aside rather than loaded: it stays as stored, out of the journal, the tracker and every
visitor, and the log says so once. The player, world and universe indexes keep naming it, so it
comes back as soon as its asset does.

## Built-in quest types

The types counting items or blocks name them the same way, with one of four keys: `ItemId` for a
single item, `BlockTag` for every item under a tag, `ResourceTypeId` for a family the game already
defines, such as `Flowers` or `Meats`, or `Category` for every item made by a recipe a bench lists
under that category, such as `GoblinLab_Runes` for any rune. The recipe can sit in the item or in a
separate recipe asset under `Server/Item/Recipes/`. A block is matched through the item it
comes from.

```json
"ItemToGather": { "ResourceTypeId": "Meats" }
```

| Type | Completes on |
| --- | --- |
| `Gather` | Holding a quantity of an item, recounted on every inventory change. |
| `InteractivelyPickup` | Picking up a quantity through the harvest interaction. |
| `Craft` | Crafting a quantity of an item, whatever the recipe. |
| `UseBlock` | Interacting with a block a number of times. |
| `BreakBlock` | Breaking a number of blocks, named by id or by block tag. With `"AntiAbuse": true`, a block any player placed does not count, even one placed before the quest: the world marks every placed block, one bit per block, saved with its chunk. |
| `PlaceBlock` | Placing a number of blocks, matched on the item they are placed from. With `"AntiAbuse": true`, placing again a block broken out of a player's placement does not count. |
| `Consume` | Eating or drinking a quantity of an item. |
| `CastSpell` | Casting spells, the runes slotted in the ability bench, a number of times. See below. |
| `DropItem` | Throwing a quantity of an item out of the inventory, counted as it leaves. What a full inventory spills does not count. With `"AntiAbuse": true`, what the player picked back up after throwing it does not count again, which the quest keeps track of in its own save. |
| `PickupItem` | Picking a quantity of an item up off the ground or by hand, counted as it arrives. With `"AntiAbuse": true`, what the player threw themselves while holding the quest does not count. |
| `UseEntity` | Interacting with NPCs of a group a number of times. |
| `KillNpc` | Killing NPCs of a group, either an existing one or one written inline. |
| `HitNpc` | Landing hits on NPCs, in melee or by projectile, the killing blow included. `NpcGroupId` limits it to a group, any NPC otherwise. `Weapon` names the item the attacker holds, the same way as the item quests: it is read when the hit lands, so an arrow counts the item held on impact, and `Category` scans every recipe on each hit. `Outcomes` lists the hits that count: `Landed` deals damage (the default), `Blocked` is one the NPC guards against, which only an NPC whose role guards can do. A cancelled hit, on an invulnerable NPC for instance, never counts. See below. |
| `KillPlayer` | Killing players, optionally a designated one. |
| `LootNpc` | Receiving a quantity of `ItemId` that NPCs drop. By default they drop it only for this step: each entry of `Drops` names a `NpcGroupId` and may set `Chance` (1 by default), `Min` and `Max` (1 by default) and `GuaranteedAfter`, the kill in a row without a drop that is forced to drop. The item flies from the corpse straight into the killer's inventory, so nobody else can take it, and the drops stop once the step has its quantity. Several running steps wanting the same item from the same victim share one roll, at the highest chance; each drop is announced in gold in the chat, and a drop lost to a full inventory is announced in red and counts as a miss. With `"Native": true`, an entry also counts the items its NPCs already drop by themselves, sent to the killer the same way; the step then adds drops of its own only if `Chance` (0 by default here) or `GuaranteedAfter` is set, and a native drop restarts the count of `GuaranteedAfter`. A native drop lost to a full inventory stays on the ground and does not count when picked up. Nothing else counts: combine it with a `PickupItem` under a `Composite` with `"Operator": "Or"` to accept other sources. See below. |
| `ReachLocation` | Entering a radius around a position. Shown on the map, and on the compass while tracked, unless `"ShowOnMap": false`. `Marker` names a particle system (`Drop_Uncommon` is the green glow of a dropped item) shown on the spot to its players while they run it; `Sound` plays to whoever reaches it, at `SoundPitch` (1 by default). |
| `ReachPath` | Reaching every spot of `Locations`, each written like a `ReachLocation` (`Position`, `Radius`, `Marker`, `Sound`), in the order listed unless `"Ordered": false`. Only the spots still awaited show their marker. `ResetOn` lists what sends the count back to zero: `Skip`, reaching a spot ahead of the next one, and `Landing`, standing on solid ground outside every spot. `ResetSound` plays then. |
| `EnterWorld` | Entering a world whose name matches a regular expression. |
| `OpenPage` | Landing on a place of an interface built on OpenNavigation. `RouterPattern` matches the interface, such as `openquests:journal` for the quest journal, and `RoutePattern` the place in it, such as `openquests:journal/chapters`: regular expressions on the whole `namespace:name`. At least one is required, both must match when both are written. `InputAction` names an input action, such as `OpenQuests_OpenJournal`, whose key the tracker shows as the player bound it. Native Hytale screens and dialogues do not count. |
| `ReachValue` | A value of the game that fires no event reaching `TargetQuantity` (1 by default), read every tick from `Source`. `{"Type": "GameFlag", "Flag": "goblin_lab_power"}` reads a server game flag level (`/gameflags list`). `{"Type": "Memories", "Measure": ...}` counts memories: `Unlocked` (1 once the player used the memories statue), `Carried` (caught, not restored yet), `Restored` (restored at the statue), `Found` (both) or `Level`. `{"Type": "BenchTier", "Bench": "Workbench"}` reads the tier a bench (the block's `Bench.Id`, vanilla or modded) reaches through an upgrade the player makes: a tier rising while their window stays open counts, since closing it cancels the upgrade. Opening a bench already at the target does not count. With `"Relative": true`, only what the value gains after the quest is given counts. Flags and restored memories belong to the whole server: one repair completes the quest for everyone holding it, and a quest given afterwards completes at once unless it is relative. Plugins add sources on `ValueSource.CODEC`. |
| `TriggerVolume` | A `TriggerEventType` on trigger volumes whose whole name matches `VolumeNamePattern`, a number of times. Volumes pasted with a prefab keep their name, sometimes with a suffix, so this finds a spot in a generated world: `"(trash_pile_trigger\|enkindled_trigger_\|void_tower_trigger).*"` is the top of any breach watchtower. |
| `Walk` | Covering a distance at the slow pace, the one the player holds a key for. |
| `Run` | Covering a distance at the default pace. |
| `Sprint` | Covering a distance at the fast pace. |
| `Jump` | Jumping a number of times. |
| `Row` | Covering a distance as the driver of a boat. |
| `Sail` | Covering a distance aboard a boat, as its driver or its passenger. |
| `Wait` | Spending `TargetQuantity` seconds in game, including while standing still. Constraints such as `InWorld` can limit where time counts. A shared quest counts overlapping time once. |
| `LoseStat` | Spending a number of points of the stat named by `Stat`: `Health`, `Stamina`, `Mana`, `Oxygen`, or one another mod adds. |
| `Composite` | Its children, combined with `AND` or `OR`. `OR` children are separated in the tracker by an `OR` rule. |
| `QuestState` | Between `Min` (1 by default) and `Max` (no limit by default) of the player's quests from `QuestAssetId` standing in the listed `States` (every state by default), running ones included: the same four fields as the `RequiresQuest` constraint. Can go back to `IN_PROGRESS`, so it also expresses a standing obligation (`"Min": 0, "Max": 0` for none). |
| `NoOp` | Nothing on its own: a command, a reward, a constraint or a plugin ends it. |

`TriggerVolume` counts for the player the event names, and only two event types ever reach it:

| `TriggerEventType` | Counts |
| --- | --- |
| `ENTER` (default) | Once the volume accepts the player: its own conditions must pass, and a delayed volume counts when its delay ends. |
| `EXIT` | When the player leaves, and also when the volume is disabled or its chunk unloads with them inside, whether or not their entry was accepted. |

The other types (`TICK`, `TAG_ADDED`, `TAG_REMOVED`, `BLOCK_PLACED`, `BLOCK_BROKEN`, `BLOCK_USED`,
`SIGNAL_RECEIVED`, `ENTITY_DIED`, `VOLUME_CREATE`) only drive the volume's own effects and never
leave the trigger volume plugin, so an asset naming one is refused at boot.

A spell counts once its cast goes through: one refused for want of mana, or still on cooldown, does not.
`SpellToCast` names the spells, with `SpellIds` for runes (any item whose `Ability` sits in the
`Core` slot, modded ones included) and `AbilityKeywords` for every spell carrying one of them, such as
`Fire`. Either key accepts a spell; leaving `SpellToCast` out counts every spell. A time limit is
the `TimeLimit` constraint, a combo ("5 spells within 10 seconds") the `Within` one, as for any other counted type.

```json
{ "Type": "CastSpell", "TargetQuantity": 5, "SpellToCast": { "AbilityKeywords": ["Fire"] } }
```

`Walk`, `Run`, `Sprint`, `Row` and `Sail` count metres. With `"Measure": "Seconds"` they count the
seconds spent moving that way instead, added up across every stretch: `TargetQuantity` is then a duration.
`Walk`, `Run` and `Sprint` count nothing aboard a boat.

`LoseStat` counts in the stat's own points, and each stat has its own scale: `Health` and `Mana` go
from 0 to 100, `Stamina` from 0 to 10. A sprint costs about 0.8 stamina a second and a staff spell at
least 25 mana. Only falls count, so what the stat regains never takes progress back, and neither a
respawn nor a lowered maximum counts as a loss.

The tracker only lists quests that asked for it. `AutoTrack` puts every quest made from the asset on
the panel. A tracked quest also puts its target on the compass; every running one shows it on the map.
A quest type points at a target by implementing `TargetedQuest`; a mod showing targets listens to
`PlayerQuestTargetsChangedEvent` to know when a player's may have changed. A quest with a short description shows it under its title, greyed and smaller:

```json
{ "Type": "Composite", "TitleKey": "…", "AutoTrack": true }
```

A quest running against a deadline, whichever constraint set it, gets a gold bar and a clock under
its title. The bar empties from the moment the quest was handed out, and the panel redraws itself
every second while the clock shows seconds, every minute once it counts in days.

What the player then does with it is theirs: it is written in their own record, not on the quest,
so each holder of a quest shared by a world or the whole server tracks it their own way. Through
`QuestTrackService`: `track`, `untrack`, `toggle`, and `reset` to hand the answer back to the asset,
each for one player. `getTracked(playerId)` reads the list back as quest ids, and `replaceTracked`
swaps it for another and returns what it took, which is how a game mode borrows the tracker for a
round and gives it back. The core keeps the player's answers and reads none of them: what being
tracked amounts to is the extension's business, the same way it owns what a `TitleKey` ends up
drawn on.

A running quest carries tags of its own, written by `PutTag` and `RemoveTag`, and is asked before its
asset: the same override as `PersistHistory`, so one quest can answer differently from everything
sharing its template. Its tags carry values just as an asset's do, and the instance answers alone
once it declares one, so a quest can be written over at runtime rather than only added to.

`Visibility` outranks the lot, and says when a quest is worth putting in front of the player at all:

| Value | Listed |
| --- | --- |
| `Always` | From the moment it is handed out, and before that as locked in its chapters. The default. |
| `WhenNext` | In chapters and links, once the player holds a quest that hands it out. Elsewhere the same as `WhenStarted`. |
| `WhenStarted` | From the moment it is handed out, and kept out of its chapters until then. |
| `WhenProgressed` | Once the player has got somewhere with it. |
| `WhenCompleted` | Only once it is over, however it ended: an achievement, earned before it is named. |
| `WhenSuccessful` | Only once it succeeded. |
| `Never` | Not at all, whatever becomes of it. |

`Visibility` can also be an object with a `Type`, for what a single moment cannot say:

| Type | Fields | Listed |
| --- | --- | --- |
| `All` | `Of` | Only when every visibility in `Of` would list it. Entries are names or objects. |
| `Period` | `Period` (optional) | Only inside the period, and only a run started in the current occurrence, so last year's event stays hidden when the next one opens. Without `Period`, it takes the dates of the quest's `Period` constraint; neither is refused at boot. |

A seasonal quest is written `{ "Type": "All", "Of": ["WhenStarted", { "Type": "Period" }] }`. Its
own `Period` lets the quest be seen before it can be played: a teaser from November 20 for an event
opening December 1. Mods add their own types to `QuestVisibility.TYPES`.

Written in camel case in the asset, as every enum is: `QuestVisibility.WHEN_COMPLETED` in Java is
`"WhenCompleted"` in JSON, the same way `Operator.OR` is `"Or"`. `EnumCodec` does the mapping, and
a spelling it does not know fails the asset at boot rather than being quietly ignored.

`WhenProgressed` reads `hasProgressed()` on the progression. A type that cannot be partway through
answers `isCompleted()`, which is what the base does; every counted type answers on its counter
instead, from `QuantityQuestProgression`. So your own type inherits a sensible answer and overrides
it only if it has something better to say.

A quest kept out of sight is kept out of links too: a reward handing it out says nothing of it, and
a quest waiting on it reads "???".

What the quest owes the player is untouched by any of this: a debt is listed in its own right, so
a quest nobody ever sees still pays out, and still announces how it ended.

`Secret` shows a listed quest as a question mark until a moment of its own:

```json
"Visibility": "Always",
"Secret": { "Until": "WhenCompleted", "Show": ["Rewards"], "HintKey": "quest.temple.hint" }
```

`Visibility` says when the quest appears, `Until` when it is revealed, with the same values:
`WhenStarted` by default, and `Always` is refused at boot. `Show` lists the parts left readable
meanwhile, none by default: `Icon`, `Title`, `Description`, `Objectives`, `Conditions`, `Rewards`.
`HintKey` is a line shown under the question marks.

| For | `Visibility` | `Until` |
| --- | --- | --- |
| An achievement nobody sees coming | `WhenCompleted` | no `Secret` |
| A tree of achievements to guess | `Always` | `WhenCompleted` |
| A story that keeps its next steps quiet | `Always` | `WhenStarted` |
| Fog that lifts one quest at a time | `WhenNext` | `WhenStarted` |

Until it is revealed, the quest stays out of the Quests tab, the tracker and the map even while it
runs, and one that ends still a secret announces nothing.

A quest drawn under another one (the steps of a chain) is drawn by its parent, and an inline step
inherits nothing from the chain it is written inside: its tags are its own. So a step is on the
panel on the same terms as anything else, and asking for one is how a player narrows a long chain
down to what they are doing now. Keeping the chain up beside it is theirs to decide too.

Every counted type extends `QuantityQuestAsset`, which carries `TargetQuantity`. The parameter and
the target can both be overridden on the progression itself, serialized only when set and falling
back to the asset otherwise, so a quest handed out from a shared template can still target
something of its own.

### Ending a quest

A quest that ends says so: its title takes over the middle of the screen, over a line naming the
outcome, and a sound plays. A quest a script abandons rather than the player passes in silence, as
does one setting `"AnnounceOutcome": false`.

Announcing and being listed are separate questions: a quest kept off the panel and out of the
journal still ends out loud unless it asked not to. `AnnounceOutcome` is overridable on the
progression, so a chain can silence the steps it hands out without touching their asset.

Through [OpenNotifications](opennotifications.md), an outcome waits for its turn instead of covering
another title, and the outcome of a composite stands for those of its steps: the ones not over yet are
withdrawn, and the steps ending with it are left out.

Each outcome names its own sound, a vanilla sound event or one your asset pack ships. The empty
string plays nothing. The default sounds play one at a time, so quests ending together are heard
once; a sound event of your own does the same with `"MaxInstance": 1` and
`"PreventSoundInterruption": true`.

```json
{ "SuccessfulSound": "SFX_Memories_Unlock_Local", "AbandonedSound": "" }
```

### Categories

A category is an asset of its own, under `Server/OpenQuests/Categories/`: a translated name and
the two colours it is drawn in. `BackgroundColor` and `TextColor` take `#RGB`, `#RRGGBB` or
`rgb(R, G, B)`, and fall back to the journal's own row colours.

```json
{ "NameKey": "quest.category.temple", "BackgroundColor": "#5b3f8c", "TextColor": "#f1eafb" }
```

A quest asset names its categories by id under `Categories`, and the journal draws them in that
order after its title, folded or not, wrapping under it when they do not fit on its line. An id no
category answers to fails the asset at load.

```json
{ "Type": "Composite", "Categories": ["Temple", "Timed"], "TitleKey": "…" }
```

### Chapters

Chapters are the journal's table of contents, and sit beside categories: a category labels a
quest, a chapter is a place to read it. A chapter group, under `Server/OpenQuests/ChapterGroups/`,
is a translated name, an `Order` and an optional `Icon`, the path of any picture under
`Common/Icons/` in any pack (the asset editor offers them as a file picker):

```json
{ "NameKey": "quest.chapter-group.adventure", "Order": 0, "Icon": "Icons/ItemCategories/Items-Weapons.png" }
```

A chapter, under `Server/OpenQuests/Chapters/`, names its group, its `Order` within it, an `Icon` and its
quests, drawn in the order listed. Groups and chapters sort by `Order`, then by id. A quest may sit
in several chapters, or in none. A quest the player was never given shows as locked, unless its
`Visibility` keeps it hidden until then.

A chapter has no visibility of its own: it shows while one of its quests does, and a group while
one of its chapters does. A secret quest counts as shown. A quest kept out of sight cannot be glimpsed through its chapter, and a
chapter of quests set to `WhenStarted` or later stays hidden until the player reaches one.

```json
{
  "NameKey": "quest.chapter.goblin-lair", "Group": "Adventure", "Order": 2,
  "Quests": [
    { "Quest": "GoblinLairRats", "Position": { "X": 0, "Y": 1 } },
    { "Quest": "GoblinLairSpiders", "Position": { "X": 1, "Y": 0 }, "Icon": "Icons/ModelsGenerated/Spider_Cave.png" }
  ]
}
```

Each entry of `Quests` names a quest and may give it a `Position` in the chapter's graph, `X` the
column and `Y` the row of an invisible grid counted from the top left. A quest given none is put
one column right of the quest handing it out, in the first free row, where a hidden quest keeps its
cell. Its `Icon` overrides the quest's own `Icon` in this chapter; a quest with neither is drawn as
a book. Links between quests come from the assignment's `QuestAssetIds` in each `GrantQuest`
reward.

A player holding `martelstudios.openquests.journal.edit`, granted to `hytale:WorldEditor`, gets an
Edit button over the graph. Edit mode draws the grid with each cell's coordinates and every quest of
the chapter, hidden ones included: click a quest, then a cell, to move it there, swapping with any
quest already in it. The chapter's file is rewritten at once, every quest pinned where it was seen;
a chapter that cannot be written, inside an archive, keeps the change until the server restarts.

### Quest tracker

Whether the tracker shows and where it sits is what the player chose with `/ohud`, kept in their
record, over the server's defaults, each key falling through. The defaults live in `hud.json`, in
the OpenQuests plugin's data directory, written with the built-in values on first boot:

```json
{ "Visible": true, "Side": "Right", "Offset": 24, "Top": 120 }
```

`Side` is the edge the tracker hangs from (`Left` or `Right`), `Offset` how far from it and `Top`
how far from the top of the screen, in UI pixels. `/ohud default …` and
`QuestHudSettings.overrideDefaults` rewrite the file and apply at once. It is a file of its own so
that it stays writable when `config.json` is read from elsewhere.

### Commands

`/oquest create player|world|universe <assetId> …` hands a quest out. `/oquest complete`,
`/oquest fail` and `/oquest abandon` write that state onto the sender's quests, taking either one quest
id or an asset id: the second reaches every quest they hold from it. They go through the ordinary
progression path, so `StopOnComplete` still decides whether the quest stops there.

Permissions are generated from the plugin and the command path, so `/oquest complete` answers to
`martelstudios.openquests.command.oquest.complete`. The whole tree is granted to
`hytale:WorldEditor` except `/oquest abandon` granted to `hytale:Adventurer`. A player can give up a quest of their own. Each command only ever
reaches the sender's quests, so the wider group grants nothing over anybody else.

`/oquest team` manages teams. A player, under `hytale:Adventurer`, acts on their own team of a type:
`invite <type> <player>` and `rename <type> <name>` for its owner, `accept <type> [inviter]
[--confirm]` for an invitation (listed when several wait), `leave <type>` and `members <type>`.
`/oquest team admin`, under `hytale:WorldEditor`, acts on anyone's: `create <type> <player> [name]
[--confirm]`, `join <player> <type> <team> [--confirm]`, `leave <player> <type>` and `members <type>
<team>`. A `<team>` is a team id, for scripts, or the name of one of its members; a `<player>` is
any known player, a change for one not online here waiting for their next connection. Invitations
last `TeamInvitationHours` (24 by default, in `config.json`).

`/ohud show|hide|reset` and `/ohud move [--side=Left|Right] [--offset=N] [--top=N]` change the
sender's own [tracker](#quest-tracker), granted to `hytale:Adventurer`. `/ohud default` takes the
same words for everyone's defaults, granted to `hytale:WorldEditor`.

## Built-in rewards

- `Item`: gives items, hotbar first, all or nothing.
- `GrantQuest`: hands further quests over through its `Assignment`, an id or an inline assignment
  with `Source: OnDemand` and `Line: Continue`. The default `Player` scope gives each player paid
  their own. `Chain` scope hands the follow-up out once as the quest ends, shared by the same
  world, group, universe or team. `AutoClaim` applies to individual rewards. Collective rewards
  are granted directly when the quest ends.
- `Command`: runs a server or player command. `{player}` is replaced by the username, so
  `"Command": "give {player} Ingredient_Stick --quantity=5"` works; the optional arguments of a
  server command are named, never positional. A leading slash is optional. Runs as the console
  unless `"AsPlayer": true`, which runs it with the permissions of the player instead.
- `Random`: grants one of its `Rewards`, each a `Reward` and a `Weight` (1 by default) drawn
  against the others: weights 6, 3 and 1 are 60, 30 and 10 percent. A draw that cannot be granted
  (a full inventory) grants nothing and is drawn again on the next attempt.

```json
{
  "Type": "Random",
  "Rewards": [
    { "Weight": 3, "Reward": { "Type": "Item", "ItemId": "Ingredient_Bar_Gold", "Quantity": 2 } },
    { "Weight": 1, "Reward": { "Type": "Item", "ItemId": "Potion_Health_Greater" } }
  ]
}
```

- `Choice`: opens a popup where the player picks `Choices` (1 by default) of its `Rewards`, each a
  `Reward` that can be picked up to `Count` times (1 by default). The popup closes once the picks
  are spent or nothing is left to pick. Each pick is kept as it is made, so a popup closed early
  reopens with what is left on the next claim. With `AutoClaim` it opens as the quest ends; a
  player who is not in a world then claims it from the journal.

```json
{
  "Type": "Choice",
  "Choices": 2,
  "Rewards": [
    { "Reward": { "Type": "Item", "ItemId": "Ingredient_Bar_Gold", "Quantity": 5 } },
    { "Count": 2, "Reward": { "Type": "Item", "ItemId": "Potion_Health_Greater", "Quantity": 2 } }
  ]
}
```

- `Effect`: puts one of the game's entity effects on the player (`"Effect":
  "Food_Stamina_Boost_Medium"`), for the effect's own duration unless `DurationSeconds` replaces
  it. `OverlapBehavior` (`Extend`, `Overwrite` or `Ignore`) overrides what the effect does when the
  player already has it. A player who is not in a world, or whom the effect refuses, is still owed
  it and gets it on the next attempt.
- `Droplist`: rolls one of the game's drop lists (`"Droplist": "Portals_Goblin_Chest_Tier1"`)
  `Rolls` times (1 by default), each roll drawn on its own, and gives what comes out, hotbar
  first, all or nothing. A full inventory leaves it owed, and the next attempt rolls again. With
  `"DropOnGround": true` the loot lands on the ground instead, at the player's feet as it is
  granted, or at `Position` (`{ "X": 0, "Y": 64, "Z": 0 }`) in the world the player is in.

## Constraints

An asset can lay rules on the quests made from it, on top of what its type asks for, under
`Constraints`. They compose rather than inherit, so any type of quest can be timed, bound to a
world, or both, without a type of its own for each combination.

A constraint speaks to the moments of a quest it is about, and has no objection at the others:

| Moment | Hook | Effect |
| --- | --- | --- |
| Handing out | `allowsAssignment(request)` | A player is handed a quest from the asset, a new one or a shared one to join, only if every constraint agrees. The `AssignmentRequest` names the asset, the player, the moment and the quest joined, and tallies where the player stands with any asset: `tally()` for this one, `tally(assetId)` for another, running quests included. |
| Progress | `allowsProgress(quest, actorId)` | A player's action counts only if every constraint agrees. Refused, it leaves no trace. |
| Running out | `getDeadline(quest)`, `getExpiredState()` | A quest still running ends on the earliest deadline its constraints set, on the outcome of the constraint that set it. |

Deadlines cost nothing while they wait: `QuestDeadlineService` keeps them in order and arms one
timer on the earliest, rather than asking every quest on every tick. Only quests in memory are
watched, so one whose holders are all offline ends when it is read back, a few seconds after its
player arrives, on their world thread like any other change.

Only a player's action is put to the constraints. A visitor says whose action it carries through
`getActorId()`; one the system makes on its own (a quest being settled, failed or abandoned)
says nothing, and is never held back.

A step is played inside its chain, so the constraints of every group above it hold its progress
back too: an `InWorld` written once on a chain holds for each of its steps. The other moments
already reach a chain on their own: it is what gets handed out, it is what runs out of time, and
ending it calls its steps off.

Every constraint is checked once at boot through `validate(asset)`, inline assets included, so a
malformed one stops the server with the asset named rather than failing the day a player meets it.

### Built-in constraints

```json
{
  "Type": "Jump",
  "TargetQuantity": 20,
  "Constraints": [
    { "Type": "TimeLimit", "Seconds": 30 }
  ]
}
```

| Type | Fields | Effect |
| --- | --- | --- |
| `TimeLimit` | `Seconds`, `OnExpire` | Ends the quest that long after it started. A shared quest is timed from its own start. |
| `Deadline` | `At`, `OnExpire` | Ends every quest from the asset at one moment, an ISO-8601 instant such as `"2026-12-31T23:00:00Z"`. Nothing is handed out past it. |
| `Period` | `Period`, `OnExpire` | Hands the quest out and counts progress only inside a period of whole days in the server time zone: `{ "Repeat": "Yearly", "From": "12-01", "To": "01-05" }`. `Repeat` is `None` (dates such as `2026-12-19`), `Weekly` (`Friday`), `Monthly` (`1` to `31`, clamped to the month) or `Yearly` (`12-01`); a `To` before `From` runs into the next week, month or year. A running quest ends with the occurrence it started in. |
| `Within` | `Seconds` | Makes a counted quest a combo: the target is to be reached that long after the first action counted, or the count drops to zero and the next action starts again. The quest never fails for it. Only a quest counting actions takes it; one counting what the player holds (`Gather`, `ReachValue`, `Dialogue`, `MMOSkillTreeReachLevel`) is refused at boot. |
| `InWorld` | `WorldNamePattern`, `OnLeave` | Counts progress only in a world whose whole name matches, the way `EnterWorld` reads its own. `"OnLeave": "Fail"` fails the quest when its player goes from a matching world to one that is not; logging out is not leaving. |
| `NearPosition` | `Position`, `Radius`, `WorldNamePattern` | Counts progress only within the radius, its edge included. The pattern, optional, says which world the position is in. |
| `NearCharacter` | `Character`, `Target`, `Radius` | With the OpenQuestsDialogues bridge: counts progress only within the radius of an NPC carrying that OpenDialogues character, any of them in the player's world, its edge included, or of the quest's giver with `Target` `GiverCharacter` or `GiverNpc`. The NPC is followed where it stands now. |
| `EntityCondition` | `Conditions` | Counts progress only while the player's entity meets every condition: the game's own, `Sprinting`, `OutOfCombat`, `HasEffect`…, so one another mod registers works too. |
| `RequiresQuest` | `QuestAssetId` or `QuestAssetIds`, `States`, `Min`, `Max` | Counts progress only while the acting player has between `Min` (1 by default) and `Max` (no limit by default) quests from `QuestAssetId` standing in the listed `States` (every state by default), running ones included: `["InProgress"]` while an escort runs, `["Successful"]` once a chapter is done, `"States": ["Failed"], "Min": 0, "Max": 0` as long as a trial was never failed. `QuestAssetIds` lists several quests whose counts add up: two of a pool done. |
| `MinPlayersOnline` | `Count` | Counts progress only while that many players are on the server, the acting one included. |
| `FailOnDeath` | none | Fails the quest the moment one of its players dies. A shared quest fails for everyone holding it. |
| `Cooldown` | `Seconds`, `From` | Hands a quest from the asset out at most once per period: from the end of the last one, whichever way it ended, or from its start with `"From": "Start"`. |
| `MaxQuests` | `Count`, `States` | Stops handing quests from the asset out once that many of the player's stand in the listed `States`, running ones included. Every state counts unless `States` lists some: `["InProgress"]` for one at a time, `["Successful"]` for a number of wins, `["Failed", "Abandoned"]` for a number of misses. |

The journal lists them under **Conditions** on the quest's page, one line each: the time left, the
world, the players needed against those online, how often the quest can be taken and how much of
it the player has used. The time left, a closing date and the wait before a quest can be taken
again keep counting down while the page is open. A rule with nothing left to say (the time left on
a quest that is over) draws nothing. `DescriptionKey`, on any constraint, puts the asset's own words on its line instead,
which is what a world pattern or a list of conditions wants; an empty one keeps the rule off the
page:

```json
{ "Type": "InWorld", "WorldNamePattern": "Arena_.*", "DescriptionKey": "quest.arena.only-inside" }
```

`Cooldown` and `MaxQuests` read the counts every player record keeps per asset, so they hold
for an asset that keeps no history, and across restarts. A daily quest is a quest a player can
take at most once a day, handed out by whatever hands it out (on connection, as a reward, by a
command):

```json
{
  "Type": "Gather",
  "ItemToGather": { "ItemId": "Ingredient_Stick" },
  "TargetQuantity": 20,
  "Constraints": [
    { "Type": "Cooldown", "Seconds": 86400 },
    { "Type": "MaxQuests", "Count": 30, "States": ["Successful"] }
  ]
}
```

A world, an area or a condition holds the quest back rather than ending it: whatever the player
does outside is lost, and the quest waits for them to come back. Ending one when something
happens to its player (a death, leaving the world) is the system's doing rather than theirs, so
no constraint holds that back.

```json
{ "Type": "EntityCondition", "Conditions": [ { "Id": "Sprinting" }, { "Id": "OutOfCombat", "Inverse": true } ] }
```

`OnExpire` is the outcome a quest running out ends on: `Failed` by default, `Successful` for a quest
that is about holding out (survive for five minutes), or `Abandoned`.

## Extending

The services come from OpenQuests, which sets up before any plugin depending on it. Read them
once in your plugin's `setup()` and hand each feature what it needs; nothing looks a service up
afterwards:

```java
@Override
protected void setup() {
    super.setup();

    OpenQuestsServices services = OpenQuestsServices.installed();
    MyFeature.register(this, services);
}
```

Group everything a type needs in one package (asset, progression, visitor, systems) and give it a
single entry point, the way each package of `OpenQuests` does. Systems and listeners receive the
services they use through their constructors:

```java
public final class MyFeature {
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(
            "MyType",
            MyQuestAsset.class, MyQuestAsset.CODEC,
            MyQuestProgression.class, MyQuestProgression.CODEC
        );

        plugin.getEntityStoreRegistry().registerSystem(new MyEventSystem(services.getQuestProgressionService()));
    }
}
```

Your plugin's `setup()` then only lists its features, and never grows past that.

What a codec builds (a quest, a reward, a constraint, a scope) cannot take services through a
constructor, so it is handed them where it acts:

- A quest reaches them through `environment().services()` once a store holds it, along with the
  event bus and the clock. One no store holds yet announces nothing.
- A reward's `grant(services, sourceQuestId, playerComponents)` receives them; `grantOnce(quest)`
  reaches them through the quest.
- A constraint reads them from the quest it is asked about.
- A scope's methods receive the `ScopeServices` it shares and indexes quests through.

In a test, `new OpenQuestsServices(storage, syncSeconds, teamInvitation, platform)` builds the same services over a
`Platform` of your own: an event bus, a clock, a scheduler, the players and their component types.

The quest types built on another mod live under `mods/`, one plugin per mod (`mods/mmoskilltree`
for MMO Skill Tree), each published as a CurseForge project of its own. They use only the public
API of the core and the extension, the way a plugin outside this repository would.

### Living World Events types

`mods/livingworldevents` (Living World Quests) listens to the Living World Events 1.10 API. Event
ids and results are strings from Living World Events' own catalog: the asset editor lists them and
the boot log names every file using one it does not know. Endings, steps and actions are closed
lists. `ALL`, or a field left out, accepts any value.

| Type | Fields | Credited to |
| --- | --- | --- |
| `LivingWorldQuestsRunEnded` | `Event`, `Endings` (`Success`, `Failed`, `Ignored`, `Dawn`, `Stopped`, `Broken`), `Results`, `MinStage` | every participant |
| `LivingWorldQuestsRunStep` | `Event`, `Step`, `Boss` (with `BossMade` and `BossDead`), `MinValue` or `Value` | every participant |
| `LivingWorldQuestsPlayerAction` | `Event`, `Action` (`SupplyTaken`, `PointSealed`, `ObjectivePartFitted`, `ObjectiveRepaired`, `FollowerFound`, `FollowerHome`) | the player who did it |
| `LivingWorldQuestsRunJoined` | `Event` | the player joining |
| `LivingWorldQuestsRewardsPaid` | `Event`, `Source`, `Item` | the player paid |

A quest for a single run is handed out by an assignment with the `LivingWorldQuestsRunStarted`
source (`Event`, optional `Step`, `Boss` and `MinValue`), which reaches each participant once per run,
late arrivals on connect (a `BossMade` step holds only while that boss lives). The `LivingWorldQuestsDuringRun` constraint then counts that run alone,
for the quest and every step of it, and fails the quest when the run ends unfinished. A participant
offline at the end gets its final credit from the recorded result on return, before that check:

```json
{
  "Type": "Composite",
  "Constraints": [{ "Type": "LivingWorldQuestsDuringRun" }],
  "QuestAssetIds": [
    { "Type": "LivingWorldQuestsPlayerAction", "Action": "PointSealed", "TargetQuantity": 3 },
    { "Type": "LivingWorldQuestsRunEnded", "Event": "drill_defense", "Results": ["won"] }
  ]
}
```

A reward share names no run, so `LivingWorldQuestsRewardsPaid` never counts under
`LivingWorldQuestsDuringRun`; the boot log names any quest written that way.

The `LivingWorldQuestsForecastChanged` source (`Event`, `Kinds`, `MinChance` from 0 to 1) reaches
the players of a world when an event's forecast starts to match, once per stretch of matching
forecast, players arriving during it included. Kinds are `Chance`, `Called`, `Overdue`, `Running`,
`Roll`, `Calm`, `OwnGap`, `WorldRests`, `Crowded`, `NotByItself` and `Off`; an empty list accepts any.

Three dialogue conditions judge the player's world, and are false while Living World Events is not
ready:

| Condition | Fields | Holds when |
| --- | --- | --- |
| `LivingWorldQuestsRunActive` | `Event`, `Step`, `Boss` (with `BossMade` and `BossDead`), `MinValue` | a matching run is going on |
| `LivingWorldQuestsForecast` | `Event`, `Kinds`, `MinChance` | the event's forecast matches |
| `LivingWorldQuestsEventEnabled` | `Event` | the event exists and is switched on |

A router route a character takes on the eve of a summoned Blood Moon:

```json
{
  "When": { "Type": "LivingWorldQuestsForecast", "Event": "blood_moon", "Kinds": ["Called", "Overdue"] },
  "Then": { "Dialogue": "MyPack_WatchmanBloodMoonTonight" }
}
```

An asset makes its quests through `builder()`. A type with nothing to override returns
`AbstractQuestProgression.Builder.of(new MyQuestProgression(), getId())`; one with parameters of its
own nests a `Builder` setting them. What a builder sets is the quest's configuration, fixed once it
is built: everything after that changes through the operations made with `apply()`. That is how a
plugin makes a quest of its own at runtime, a bounty board picking its target:

```java
KillPlayerQuestProgression bounty = bountyAsset.builder().playerToKill(target.getUsername()).targetQuantity(1).build();
services.getQuestProgressionService().registerQuest(bounty);
```

A reward type is registered the same way:

```java
QuestReward.CODEC.register("MyReward", MyQuestReward.class, MyQuestReward.CODEC);
```

And so is a constraint, overriding only the hooks it has something to say about:

```java
QuestConstraint.CODEC.register("MyConstraint", MyConstraint.class, MyConstraint.CODEC);
```

A visitor carrying a player's action returns that player from `getActorId()`, which is what puts
it to the constraints of each quest it reaches. A constraint describes itself in the journal the
way a reward previews itself, one line or none:

```java
QuestPageService.register(new MyConstraintRenderer());
```

A quest type also says how it shows itself in the tracker, by registering a `QuestHudRenderer`:

```java
QuestHudService.register(new MyQuestHudRenderer());
```

The panel picks which five quests get in and stops there; everything past that is the renderer's:
lines, colours, progress. A renderer never knows where its lines land: a quest listing others opens
a container and draws them into it, so the same renderer serves a quest at the top of the panel and
one listed under another. `QuestHudRows` holds the plain look and the fallback for a type that
registered nothing. Registering on a base type covers every type built on it, which is how one
renderer draws the counter of every counted quest.

A type progressed from a ticking system rather than from an event declares a listener component, so
the tick only reaches the players it concerns:

```java
var listenerType = plugin.getEntityStoreRegistry().registerComponent(MyQuestListener.class, MyQuestListener::new);
QuestListenerService.register(MyQuestProgression.class, listenerType);
```

`MyQuestListener` extends `QuestListenerComponent` and adds nothing: one class per kind is what
buys the filtering, since a query asks whether a component is there and never what is inside it.
The component names the player's quests of that kind, goes on as they take one and off with the
last, and is never written down. Your system then queries for it and walks `getQuestIds()`
instead of the player's whole store. Registering on a base type covers every type built on it, the
same way a renderer does.

Anything a type needs beyond the core contract stays in its own package: `Composite` validates its
asset graph at boot from `CompositeFeature`, the tracker HUD renders counted quests from its own
package. The core never learns about them.

A type made of other quests extends `AbstractCompositeQuestProgression` rather than the plain base,
and adopts each step before registering it:

```java
AbstractQuestProgression<?> step = stepAsset.create();
adopt(step);
environment().services().getQuestProgressionService().registerQuest(step);
```

## Example assets

A quest, in `OpenQuests/Quests/CollectStick.json`:

```json
{
  "Type": "Gather",
  "TitleKey": "quest.collect-stick.title",
  "DescriptionKey": "quest.collect-stick.description",
  "ShortDescriptionKey": "quest.collect-stick.short",
  "ItemToGather": { "ItemId": "Ingredient_Stick" },
  "TargetQuantity": 20,
  "SuccessfulRewards": [
    { "Type": "Item", "ItemId": "Plant_Fruit_Berries_Red", "Quantity": 5, "AutoClaim": true }
  ]
}
```

A quest chain, in `OpenQuests/Quests/StartHatchet.json`. It hands the next one over when it
completes:

```json
{
  "Type": "Composite",
  "TitleKey": "quest.start-hatchet.title",
  "DescriptionKey": "quest.start-hatchet.description",
  "QuestAssetIds": [
    "CollectStick",
    { "Type": "Gather", "TitleKey": "…", "DescriptionKey": "…", "ItemToGather": { "ItemId": "Ingredient_Fibre" }, "TargetQuantity": 5 }
  ],
  "SuccessfulRewards": [
    {
      "Type": "GrantQuest",
      "AutoClaim": true,
      "Assignment": {
        "Source": { "Type": "OnDemand" },
        "Line": "Continue",
        "QuestAssetIds": ["PickBerries"]
      }
    }
  ]
}
```

And what hands it to every player on connection, in `OpenQuests/Assignments/Welcome.json`:

```json
{ "Source": { "Type": "Connect" }, "QuestAssetIds": ["StartHatchet"] }
```

A quest targeting NPCs takes an `NPCGroup` the same way, so a single role does not need a group
asset of its own:

```json
{ "Type": "KillNpc", "NpcGroupId": { "IncludeRoles": ["Golem_Crystal_*"] }, "TargetQuantity": 3 }
```

A hit quest can leave the group out and name a weapon instead, for a first sword hit on anything,
or count the hits a golem blocks:

```json
{ "Type": "HitNpc", "Weapon": { "BlockTag": "Sword" }, "TargetQuantity": 1 }
```

```json
{ "Type": "HitNpc", "NpcGroupId": { "IncludeRoles": ["Golem_Crystal_*"] }, "Outcomes": ["Blocked"], "TargetQuantity": 10 }
```

A loot quest names its sources the same way. Here Trorks drop the spears half the time, and the
fourth kill in a row without one always does:

```json
{
  "Type": "LootNpc",
  "ItemId": "Weapon_Spear_Crude",
  "TargetQuantity": 3,
  "Drops": [{ "NpcGroupId": "Trork", "Chance": 0.5, "GuaranteedAfter": 4 }]
}
```

`Native` counts what the monsters already drop, here the ice essence frost skeletons carry, and adds nothing to it:

```json
{
  "Type": "LootNpc",
  "ItemId": "Ingredient_Ice_Essence",
  "TargetQuantity": 10,
  "Drops": [{ "NpcGroupId": { "IncludeRoles": ["Skeleton_Frost_*"] }, "Native": true }]
}
```

Each entry of a composite quest's `QuestAssetIds` is either the id of an existing asset or an inline definition, which
is registered as an asset of its own under a generated id. An assignment lists quest ids only.

Enum values are written in CamelCase: `Successful`, `InProgress`, `And`, `Or`.

Text lives in `Server/Languages/<locale>/*.lang`, whose file name is the first segment of every key
it holds: `hud.or` in `openquests.lang` answers to `openquests.hud.or`. The server loads them and
pushes them to clients, so they resolve from markup as `%openquests.hud.or` and from code as
`Message.translation(...)` alike. OpenQuests, OpenDialogues, OpenQuests Dialogues, and AdventureQuests ship English, French, and Italian (`it-IT`). Italian translation by **Peppe73**. AdventureQuests also ships Simplified Chinese (`zh-CN`), Brazilian Portuguese (`pt-BR`), Spanish (`es-ES`) and German (`de-DE`). Cozy Fishing Quests and Living World Quests also ship English, French, and Italian.

A quest says what it is in three texts. `ShortDescriptionKey` states the concrete action (what the
HUD shows and the journal puts under the title), and `DescriptionKey` tells the story, drawn in
italics once the row is unfolded. A description can span paragraphs and use the markup vanilla item
descriptions use: `\n` for a line break, `<i>`, `<b>` and `<color is="#e0b25a">`.

All three are optional. Without a title a quest falls back to
`getDefaultTitle()`, which a type overrides to describe itself from its own parameters: a `Gather`
quest reads "Gather 2 Sticks" on its own, the item naming itself through Hytale's own
`Item.getTranslationMessage()`. The templates live in the same files and use ICU, so a locale
pluralises where it needs to.

A tag named `Text.<param>` fills `{<param>}` in the three texts with the translation of its first
value. The asset declares a fallback in its `Tags` (`"Text.crop": ["crops.onion"]`) and a tag
written on the quest itself wins over it; steps of a composite read the tags of their head.
`{giver}` is reserved: the core fills it with the name of the quest's typed giver, or "someone".

Quest asset graphs are validated at boot: an unknown reference or a cycle between composite quests
stops the server with an explicit reason rather than failing later at runtime.

## Pack layout

The Adventure Quests pack (`mods/adventurequests/src/main/resources`) follows one rule, so a new quest line slots in without a decision:

- Every asset is named `AdventureQuests_<Name>`, and its id is that file name whatever folder holds it.
- Files sit under `<Store>/AdventureQuests/<Line>/[<Arc>/]`, for example `OpenQuests/Quests/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_LabBoiler.json`. Categories, chapter groups and chapters sit directly in `<Store>/AdventureQuests/`.
- Texts go in `Languages/<lang>/adventurequests/<line>.lang`, shared ones in `common.lang`. The folder and file name prefix every key, so `quest.lab-boiler.title` in `forgottentemple.lang` is `adventurequests.forgottentemple.quest.lab-boiler.title`: `<type>.<kebab-name>.<field>`, the arc never in the key.

## Building

The Gradle modules are `navigation`, `settings`, `notifications`, `quests`, `dialogues` and `mods:<mod>` for the content pack,
integration packs, bridges and themes.

```bash
./gradlew build
```

Run it before opening a pull request. If `verifyReleaseArtifacts` fails on jars left by an earlier
version, run `./gradlew clean build`.

The persistence backends have tests of their own, run against H2 and SQLite, which need nothing
started:

```bash
./gradlew :quests:test
```

Against PostgreSQL, with the compose file this repository ships:

```bash
docker compose -f docker/postgres.yml up -d
./gradlew :quests:test -Popenquests.jdbc.url=jdbc:postgresql://localhost:5433/openquests -Popenquests.jdbc.user=openquests -Popenquests.jdbc.password=openquests
```

The same compose file brings up Adminer to read and edit what the server wrote, on
<http://localhost:8081/?pgsql=postgres&username=openquests&db=openquests>, password `openquests`.
Both it and the database listen on the loopback only.

### Running a development server

```bash
./gradlew runAllMods
```

Each run rebuilds `run/mods/`, so files a mod writes there, such as `config.json`, are reset. Only the
OpenSettings choices are kept.

Integrations with other mods join the run on request, alone or together:

| Property | Adds |
| --- | --- |
| `-PwithMmoSkillTree` | The MMO Skill Tree pack. |
| `-PwithLivingWorldQuests` | The Living World Events bridge, with the pinned Living World Events jar on the server classpath. |
| `-PwithCozyFishingQuests` | The Cozy Tales: Fishing bridge, with the pinned Cozy Tales: Fishing jar on the server classpath. |

## Support

Tips are welcome on [Ko-fi](https://ko-fi.com/martelstudios). The mods stay free either way.

## License

MIT, see [LICENSE](../LICENSE).
