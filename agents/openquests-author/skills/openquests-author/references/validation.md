# Validation

Install the pinned schema checker with Node and npm from the skill directory.

    npm ci --prefix scripts --ignore-scripts

## Preflight without Hytale

    bash scripts/validate-pack.sh --preflight <pack-dir>

Preflight validates the bundled quest, dialogue and NPC group schemas, checks same-prefix asset
references and checks duplicate, missing and unused local lang keys, filename prefixes and locale
parity. Use one logical key list and translate its values into each locale. The checker uses pack
IDs and known .lang prefixes to identify local references. Verify external references against
the dependency assets or a server. Preflight covers the JSON schema, while game validators can
apply additional rules and cross-store checks. A quest `Type` that another mod registers is not in
the bundled schemas: preflight warns and skips it, and only the server boot checks that asset.

These schemas were regenerated with Hytale 0.7.7, OpenQuests 5.7.0, OpenDialogues 3.0.1 and
OpenQuestsDialogues 2.0.0. Match your target plugin versions to the fields you use.

## Boot and confirm loading

    bash scripts/validate-pack.sh --keep-log <pack-dir> <mods-dir> [game-dir]

`<mods-dir>` is the `mods/` folder of the user's server: the script copies its plugin JARs,
asset-only ZIPs and unpacked asset-only packs, never the target pack itself, into a temporary
server. It needs every mod the pack depends on and their own dependencies (OpenQuests needs
OpenNavigation). `MISSING DEPENDENCY` names a JAR to add.

The game directory contains Assets.zip and Server/HytaleServer.jar and defaults to the launcher's
release install. The boot requires a compatible JDK (25 for Hytale 0.7.7), Git Bash on Windows,
and GNU timeout. It uses a temporary server directory and an offline loopback listener.

VALID means preflight passed, the server booted and shut down, and a BootEvent probe found each
expected asset in its store with the target pack as owner. For standalone NPC groups, it also
checks each literal IncludeRoles entry against the final native membership table. Patterns,
inline groups and membership inherited from another group need separate gameplay checks.

The script prints pack diagnostics with their original timestamps and logger names, including
warnings that mention an asset ID without its file path. LOADED WITH WARNINGS exits nonzero
for review. An early NPC group warning may be transient when role builders load in stages.
Read the final probe result before diagnosing a missing member.

Logs are retained on failure and on successful runs with --keep-log. Read the first asset
error before fixing later messages. An assignment error about an unknown quest can follow a
quest decode failure.

## Game ids

Locally, the game's assets are in `Assets.zip`, by default
`%APPDATA%/Hytale/install/release/package/game/latest/Assets.zip` on Windows (on Linux and macOS,
look under the Hytale launcher's install folder). Absent: ask the user for its path. List it once
and search the listing:

```bash
unzip -l "$ZIP" | awk '{print $4}' > /tmp/assets.txt
grep -i 'Server/Item/Items/.*gold' /tmp/assets.txt                         # item id = file name
unzip -p "$ZIP" Server/Languages/en-US/server.lang | grep -i '\.name = .*flower'   # by in-game name
```

| Id of | Where in Assets.zip |
| --- | --- |
| item or block (`ItemId`) | `Server/Item/Items/**/<Id>.json` |
| item family (`ResourceTypeId`) | `Server/Item/ResourceTypes/<Id>.json` |
| NPC role (`IncludeRoles`) | `Server/NPC/Roles/**/<Id>.json` |
| NPC group (`NpcGroupId`) | `Server/NPC/Groups/**/<Id>.json` |
| entity effect (`Effect`) | `Server/Entity/Effects/**/<Id>.json` |
| drop list (`Droplist`) | `Server/Drops/**/<Id>.json` |
| sound event | `Server/Audio/SoundEvents/**/<Id>.json` |
| in-game names | `Server/Languages/en-US/server.lang`, `items.<Id>.name = …` |

A file name proves the id exists, not that the item has a recipe: read the item JSON before a
`Craft` quest. Ids from other mods sit in their own jars or packs, same layout. Without file access (claude.ai),
ask the user for the ids, for example from the game's creative inventory or `/give`
autocompletion, and say that validation will catch a wrong one.
