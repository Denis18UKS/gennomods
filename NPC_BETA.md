# NewDawn 1.5.0 beta.1
Requires Minecraft 1.21.1, NeoForge and GeckoLib 4.7.5+ (4.x).
- /newdawn intro @s 1|2|3 always displays ??? in lavender.
- /newdawn identity say @s <message> displays ??? until /newdawn identity reveal @s true.
- /newdawn dev on (Zunserz), /newdawn npc create <id> creates separate GeckoLib entity. Right-click it as storyteller to edit character and rules. Rules format: event attitude_delta trust_delta true/false. Use unique IDs for separate characters.
- /newdawn npc event <id> <player> <event> applies configured reactions.
- /newdawn npc dialogif <id> <player> <min> "<window>" opens a saved window if attitude >= min.
- /newdawn reputation add <faction> <player> <delta> and test <faction> <player> <min>.
- /newdawn flag set <id> <player> true/false and test <id> <player>.
- StoryEvents.emit, registerCondition, subscribe are server-thread extension hooks. Missing predicates return false.
- GUI route controls add player's current location, clear, start/stop.
- Beta: bundled humanoid geometry, breathing/walk, not a fully dynamic GeckoLib asset library. Resource synchronization, blink, full authoring timeline and all screen scaling remain incomplete.

## Asset and scene editor
Put lowercase .png, .geo.json, .animation.json files in newdawn/npc/{skins,models,animations}. Use NPC Resources tab, Refresh, select files and animation name, save. Both clients currently need the same files. No forced file sync yet.
NPC interactions optionally open windows named dialog.<id>.friendly / neutral / hostile / default.
Scenario lines: event | condition | relative ticks | command. Example: npc.interact | attitude>=70 AND flag:quest_done | 0 | newdawn dialog open welcome @s. Zero relative delay means simultaneous scheduled tick. Future integrations can register custom predicates and emit events. Unknown custom predicate fails closed even when negated.

## Multiplayer and sound
Server copies valid resources at login (lowercase paths, max 4 MiB/file, 32 MiB total, 512 files), client hashes and loads them as a resource pack; /newdawn assets sync <players> reloads after editing. /newdawn sound play <players> "sounds/replics/voice.ogg" 100 false; stop <players> <file>. First join waits for the resource reload and locally rendered 3x3 staging chunks; unfinished first-join command queue restarts after disconnect. External animation completion still requires a cooperating callback/command; no fabricated detection of unrelated animation mod.

The original idle, eyes and walk animations and human Steve rig come from UniHelmetModel dialogs branch commit da90d5185961e23df6277555e40ba5e6cd6867ee (read-only). Default model uses separate eyes controller. /newdawn npc animate <id> <player> <animation> <ticks> plays a named clip and emits animation.finished.<animation> when the configured tick interval ends. /newdawn sound library opens searchable preview UI for author. Route preview shows points as particles. Custom models must have matching texture layout and animation bones. Exact external cutscene finish callbacks, full old GUI scaling, complete per-waypoint timeline and all character management features still need in-game verification and further work.

/newdawn npc editor: searchable loaded NPC library, unique IDs, create/copy/edit. NPC resources tab offers 3D preview. Route tab shows history of an online player (last 64 recorded events). Not a global offline/unloaded NPC browser. 

## Beta 2
Three new DEV items: npc_tool, dialogue_tool, save_card. Use in creative tab after /newdawn dev on. NPC dialogue binder: choose NPC, create binding, set trigger npc.interact or proximity or custom event, pick existing story windows as lines, edit each line Before/During/After and transition (click/auto). First line is shown automatically once trigger and before queue finish. Right mouse button advances click lines; choices use left click. Example action row: 0 | animation | wave | 46. Other actions: 0 | look | | 0; 0 | approach | | 100; 0 | route | | 0; 0 | sound | sounds/replics/hello.ogg | 60; 0 | command | say hello | 0; 0 | event | quest.done | 0. Duration in ticks; positive delay waits after previous timed actions, zero starts together. Checkpoints restore selected world-global flags, relationships, first-join completion and existing loaded NPCs, with backup checkpoint. Does not restore player inventory, blocks or deleted/unloaded NPCs. Active director/portal/first-join queues cancelled globally during restore. Test on a copy of the world.

## Beta 3
Original 16x16 NPC manager / dialogue binder / save card textures. NPC character tab now has five sliders; reaction editor has individual rules and common templates. Route editor supports per-point coordinates, speed, wait and animation, one-shot or loop, order and deletion. Save changes before preview/record. Recording: select NPC in route editor, choose Record, then Shift+RMB a block with NPC manager held; added point is adjacent to clicked face. Older route NBT remains readable. Resource import via native file chooser, path or drag-and-drop from NPC assets / sound library. Author-only transfer to server with checksum, format and size validation, no overwrite of a different file; auto-sync to connected clients. Existing limits 4 MiB/file and 32 MiB total. Character presets map to event identifiers; they don't automatically detect lies or promises absent configured triggers. 

Visual dialogue action editor: select action kind, delays, parameters, move or remove rows, choose animation names from local/server library. Name must exist in the active NPC animation file. Route preview includes connecting particles; saved route points only.

## Beta 4 — Unified story chat
Ordinary public player chat uses vanilla networking and is converted client-side; commands and system messages are not turned into plaques. Vanilla transcript hidden, DEV author can see system/command output with chat open. HUD messages use FIFO within priority classes, pause while story windows are active, and fade in/out. Existing per-line automatic duration and click/choice logic unchanged. Beta 3 had no timed story-chat HUD; new default 100 ticks, fade 8. /newdawn chatconfig <durationTicks> <fadeTicks>. /newdawn storychat <targets> "<speaker>" <rgb> <text>; /newdawn storythought same arguments; /newdawn intro shows thoughts with target head; identity say uses target head. Source: target, auto, npc:ID, player:NAME/UUID, skin:file.png or portrait:file.png (NPC skin resources). Standalone story window metadata: /newdawn presentation "<window>" "<speaker>" <thought> <rgb>. Directed line editor has speaker and thought toggle in transition settings; blank source defaults to bound NPC. For nonstandard UV use portrait PNG imported as NPC skin. Queue capacity 256; excessive messages dropped. No in-game smoke test yet.
