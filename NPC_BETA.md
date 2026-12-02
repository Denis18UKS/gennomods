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
