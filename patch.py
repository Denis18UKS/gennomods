from pathlib import Path
p=Path("project")
j=p/"src/main/java/com/denis/newdawn"
def replace(path,a,b):
 s=path.read_text()
 assert a in s,(path,a)
 path.write_text(s.replace(a,b))
replace(j/"command/StoryChatCommands.java",'"Риша",0xB57EDC','"???",0xB57EDC')
replace(p/"gradle.properties","mod_version=1.4.18-preview","mod_version=1.5.0-beta.1")
replace(p/"src/main/resources/META-INF/neoforge.mods.toml",'version="1.4.18-preview"','version="1.5.0-beta.1"')
replace(j/"NewDawn.java","    public static final Supplier<EntityType<PortalEntity>> PORTAL",'''    public static final Supplier<EntityType<com.denis.newdawn.entity.StoryNpc>> NPC = ENTITY_TYPES.register("story_npc", () -> EntityType.Builder.<com.denis.newdawn.entity.StoryNpc>of(com.denis.newdawn.entity.StoryNpc::new, MobCategory.MISC).sized(0.6F,1.8F).clientTrackingRange(10).build("story_npc"));
    public static final Supplier<EntityType<PortalEntity>> PORTAL''')
replace(j/"client/NewDawnClient.java","        event.registerEntityRenderer(NewDawn.PORTAL.get(), PortalRenderer::new);","        event.registerEntityRenderer(NewDawn.PORTAL.get(), PortalRenderer::new);\n        event.registerEntityRenderer(NewDawn.NPC.get(), com.denis.newdawn.client.StoryNpcRenderer::new);")
replace(j/"npc/RelationshipSavedData.java","    public CharacterProfile profile(String npc) {","    public java.util.Set<String> profileIds(){return java.util.Set.copyOf(profiles.keySet());}\n    public CharacterProfile profile(String npc) {")
replace(j/"npc/RelationshipSavedData.java","RelationshipState.initial(50,50)","RelationshipState.initial(profile(npc).traits().getOrDefault(\"initial_attitude\",50),profile(npc).traits().getOrDefault(\"initial_trust\",50))")
replace(j/"npc/CharacterProfile.java","return r==null?state:state.apply(action,r.attitudeDelta,r.trustDelta,r.seriousBetrayal);",'''if(r==null)return state;
        return state.apply(action,adjust(r.attitudeDelta,traits.getOrDefault("kindness",50),traits.getOrDefault("resentment",50)),adjust(r.trustDelta,traits.getOrDefault("trustfulness",50),traits.getOrDefault("resentment",50)),r.seriousBetrayal);
    }
    private static int adjust(int delta,int positive,int negative){return (int)Math.round(delta*(0.5+(delta>=0?positive:negative)/100.0));''')
replace(j/"network/NewDawnNetwork.java",'PROTOCOL_VERSION = "9"','PROTOCOL_VERSION = "10"')
replace(j/"network/NewDawnNetwork.java","        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);","        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);\n        com.denis.newdawn.npc.NpcNetwork.register(registrar);")
replace(j/"command/RelationshipCommands.java","relation=Commands.literal(\"relationship\").requires(s->s.hasPermission(2))","relation=Commands.literal(\"relationship\").requires(RelationshipCommands::dev)")
# Existing scripted queues run as a player command source, so restore root permissions; GUI read/write separately checks author.
replace(j/"command/RelationshipCommands.java","relation=Commands.literal(\"relationship\").requires(RelationshipCommands::dev)","relation=Commands.literal(\"relationship\").requires(s->s.hasPermission(2))")
with (p/"build.gradle").open("a") as f: f.write("\nrepositories { maven { url = 'https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/' } }\ndependencies { implementation 'software.bernie.geckolib:geckolib-neoforge-1.21.1:4.7.5' }\n")
with (p/"src/main/resources/META-INF/neoforge.mods.toml").open("a") as f:f.write('\n[[dependencies.newdawn]]\nmodId="geckolib"\ntype="required"\nversionRange="[4.7.5,5)"\nordering="AFTER"\nside="BOTH"\n')

# Prevent invoking arbitrary saved choice command queues from a forged/replayed selection packet.
replace(j/"network/NewDawnNetwork.java","    private NewDawnNetwork() {}",'''    private static final java.util.Map<ServerPlayer,UUID> ACTIVE_CHOICES = new java.util.WeakHashMap<>();
    private NewDawnNetwork() {}''')
replace(j/"network/NewDawnNetwork.java","        StoryChoice choice = window.choices().get(payload.index());","        if (!payload.windowId().equals(ACTIVE_CHOICES.remove(player))) return;\n        StoryChoice choice = window.choices().get(payload.index());")
replace(j/"network/NewDawnNetwork.java","        if (player != null && window != null) PacketDistributor.sendToPlayer(player, new ShowStoryWindowPayload(window));",'''        if (player != null && window != null) {
            if (window.type() == StoryWindowType.CHOICE) ACTIVE_CHOICES.put(player,window.id()); else ACTIVE_CHOICES.remove(player);
            // Do not expose command bodies to the receiving player.
            var visible = new StoryWindow(window.id(),window.name(),window.type(),window.title(),window.body(),window.x(),window.y(),window.width(),window.height(),window.choiceX(),window.choiceY(),window.choices().stream().map(c -> new StoryChoice(c.label(), com.denis.newdawn.portal.PortalCommandQueue.EMPTY)).toList());
            PacketDistributor.sendToPlayer(player,new ShowStoryWindowPayload(visible));
        }''')

replace(j/"network/NewDawnNetwork.java","        com.denis.newdawn.npc.NpcNetwork.register(registrar);","        com.denis.newdawn.npc.NpcNetwork.register(registrar);\n        com.denis.newdawn.resource.StoryAssets.register(registrar);")
replace(j/"client/ClientFirstJoinReady.java","if(mc.player==null ||","if(ClientStoryAssets.busy() || mc.player==null ||")
replace(j/"client/ClientFirstJoinReady.java","if(!mc.level.hasChunkAt(mc.player.blockPosition().offset(x*16,0,z*16)))","if(!mc.level.hasChunkAt(mc.player.blockPosition().offset(x*16,0,z*16)) || !mc.levelRenderer.isSectionCompiled(mc.player.blockPosition().offset(x*16,0,z*16)))")
replace(j/"network/NewDawnNetwork.java","if (!payload.windowId().equals(ACTIVE_CHOICES.remove(player))) return;","if (!payload.windowId().equals(ACTIVE_CHOICES.get(player))) return;\n        ACTIVE_CHOICES.remove(player);")
replace(j/"network/NewDawnNetwork.java","if (context.player() instanceof ServerPlayer player) sendStoryWindowLibrary(player, payload.selectedId(), \"\");","if (context.player() instanceof ServerPlayer player && com.denis.newdawn.npc.NpcNetwork.isAuthor(player)) sendStoryWindowLibrary(player, payload.selectedId(), \"\");")

# Beta 2 tools and checkpoint support, preserve previous data format.
replace(p/"gradle.properties","mod_version=1.5.0-beta.1","mod_version=1.5.0-beta.2")
replace(p/"src/main/resources/META-INF/neoforge.mods.toml",'version="1.5.0-beta.1"','version="1.5.0-beta.2"')
replace(j/"NewDawn.java","    public static final Supplier<CreativeModeTab> NEW_DAWN_TAB",'''    public static final Supplier<com.denis.newdawn.item.DirectorTool> NPC_TOOL = ITEMS.register("npc_tool", () -> new com.denis.newdawn.item.DirectorTool(new Item.Properties().stacksTo(1),"npc"));
    public static final Supplier<com.denis.newdawn.item.DirectorTool> DIALOGUE_TOOL = ITEMS.register("dialogue_tool", () -> new com.denis.newdawn.item.DirectorTool(new Item.Properties().stacksTo(1),"dialog"));
    public static final Supplier<com.denis.newdawn.item.DirectorTool> SAVE_CARD = ITEMS.register("save_card", () -> new com.denis.newdawn.item.DirectorTool(new Item.Properties().stacksTo(1),"save"));
    public static final Supplier<CreativeModeTab> NEW_DAWN_TAB''')
replace(j/"NewDawn.java","                output.accept(STORY_WINDOW_TUNER.get());","                output.accept(STORY_WINDOW_TUNER.get());\n                output.accept(NPC_TOOL.get());\n                output.accept(DIALOGUE_TOOL.get());\n                output.accept(SAVE_CARD.get());")
replace(j/"network/NewDawnNetwork.java",'PROTOCOL_VERSION = "10"','PROTOCOL_VERSION = "11"')
replace(j/"network/NewDawnNetwork.java","        com.denis.newdawn.resource.StoryAssets.register(registrar);","        com.denis.newdawn.resource.StoryAssets.register(registrar);\n        com.denis.newdawn.npc.DirectorNetwork.register(registrar);")
replace(j/"firstjoin/FirstJoinSavedData.java","    private void load(CompoundTag root)",'''    public void restoreCompletion(CompoundTag root) {
        ListTag players=root.getList("Players",Tag.TAG_COMPOUND);
        for(int i=0;i<players.size();i++){var v=players.getCompound(i);String name=v.getString("Name");if(config.matchesPlayer(name)){config=config.reset(name);if(v.getBoolean("Completed"))config=config.complete(name);}}
        setDirty();
    }
    private void load(CompoundTag root)''')
replace(j/"portal/PortalCommandRuntime.java","    private PortalCommandRuntime() {}","    private PortalCommandRuntime() {}\n    public static void cancelAll(MinecraftServer server){PENDING.remove(server);}")
replace(j/"npc/RelationshipSavedData.java","    @Override public CompoundTag save","    public void restoreStates(CompoundTag root,HolderLookup.Provider p){var saved=new RelationshipSavedData(root,p);states.clear();states.putAll(saved.states);enabled=saved.enabled;setDirty();}\n    @Override public CompoundTag save")
import json
for lang,labels in [("ru_ru",["DEV — Управление персонажами","DEV — Привязка диалогов","Карточка сохранений"]),("en_us",["DEV — NPC manager","DEV — Dialogue binding","Save card"])]:
 path=p/"src/main/resources/assets/newdawn/lang"/(lang+".json")
 data=json.loads(path.read_text())
 for key,label in zip(["npc_tool","dialogue_tool","save_card"],labels):data["item.newdawn."+key]=label
 path.write_text(json.dumps(data,ensure_ascii=False,indent=2))
for key,texture in [("npc_tool","minecraft:item/compass"),("dialogue_tool","minecraft:item/writable_book"),("save_card","minecraft:item/paper")]:
 path=p/"src/main/resources/assets/newdawn/models/item"/(key+".json")
 path.write_text(json.dumps({"parent":"minecraft:item/generated","textures":{"layer0":texture}}))
