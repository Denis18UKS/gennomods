# Player Utilities 1.0.1 — TEST BUILD

NeoForge **1.21.1** / Java **21**. Standalone server-side mod; unrelated to Masterki and Create.

## Commands

- `/tpa <player>` — request teleport to player; no OP needed
- `/tpaccept` — accept request, teleports requester to the accepting player
- `/tpdeny` — decline request
- `/death list [page]` — all permanent records (7 per page)
- `/death last` — latest death
- `/death tp <number>` — teleport to your own saved death marker without OP, including across available dimensions
- `/death remove <number>` — remove one death record manually
- `/death clear confirm` — remove the player's records, with two-step confirmation

Teleport requests expire after 60 seconds; a 5-second sender cooldown and one pending request per recipient prevent spam. Accept/deny chat options are clickable.

Death history has **no TTL, no limit, and no automatic cleanup**, and records server-local date, time to the second, dimension, xyz coordinates and cause. Entries are stored in world SavedData `playerutilities_deaths`. Coordinates can be clicked to copy. Click `[Телепорт]` in `/death list` to teleport to the chosen death. The server checks the marker against your own death history.

## Building / status

`gradle -p playerutilities-v1 build` with JDK 21 and Gradle 9.2.1. GitHub Actions also starts a disposable NeoForge dedicated server to check mod loading.

**Caution:** full in-game multiplayer teleport and death-record save/reload scenarios have not been manually verified. Use on a backed-up world first.

## 1.0.2 — Navigator
Client and server installation required. H opens the visual navigator. /home, /homes, /warp and /warps open tabs; /home NAME and /warp NAME teleport. /sethome NAME, /delhome NAME, /setwarp NAME and /delwarp NAME work in chat (warp editing OP level 2). GUI creation captures a 320x180 JPEG from the rendered scene, with HUD temporarily hidden; command creation has no photo until refreshed in GUI. Server validates and stores photos in overworld SavedData playerutilities_navigator. Personal points only visible to owner; public warp photos are shared. 128 homes per player, 256 public warps, 28 KB per photo. The original source and supplied 1.0.1 had no homes/warps; there is no migration from third-party mods. TPA and death history preserved. Do not install alongside mods registering conflicting commands without checking. No in-game GUI or photo verification by compilation alone.

## 1.0.3 — Rendering hotfix
Both custom screens override vanilla background rendering to avoid blurring foreground GUI. Card height responds to available viewport; no extra scroll gap after final row; preview crop preserves image aspect ratio. Existing saved points and network protocol unchanged.
