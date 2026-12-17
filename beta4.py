from pathlib import Path
import json
p=Path("project");j=p/"src/main/java/com/denis/newdawn"
def rep(path,a,b):
 s=path.read_text()
 assert a in s,(str(path),a)
 path.write_text(s.replace(a,b))
for path in [p/"gradle.properties",p/"src/main/resources/META-INF/neoforge.mods.toml"]:
 path.write_text(path.read_text().replace("1.5.0-beta.3","1.5.0-beta.4"))
rep(j/"network/NewDawnNetwork.java",'PROTOCOL_VERSION = "12"','PROTOCOL_VERSION = "13"')
rep(j/"network/NewDawnNetwork.java","        com.denis.newdawn.resource.ResourceImport.register(registrar);","        com.denis.newdawn.resource.ResourceImport.register(registrar);\n        com.denis.newdawn.chat.StoryChatNetwork.register(registrar);")
rep(j/"network/NewDawnNetwork.java","PacketDistributor.sendToPlayer(player,new ShowStoryWindowPayload(visible));",'''var presentation=com.denis.newdawn.chat.StoryChatSettings.get(player.serverLevel()).presentation(window.id());
            String speaker=com.denis.newdawn.chat.StorySpeaker.resolve(player,presentation.source().isBlank()?window.title():presentation.source(),null);
            PacketDistributor.sendToPlayer(player,new ShowStoryWindowPayload(visible,speaker,presentation.thought(),presentation.rgb()));''')
rep(j/"client/FadeClientHooks.java","        event.registerAboveAll(","        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(NewDawn.MOD_ID,\"story_chat\"), ClientStoryChat::render);\n        event.registerAboveAll(")
rep(j/"client/ClientSkinOverrides.java","    private ClientSkinOverrides() {}","    private static final Map<UUID,Integer> HEIGHTS=new HashMap<>();\n    public static ResourceLocation texture(UUID id){return TEXTURES.get(id);}\n    public static int height(UUID id){return HEIGHTS.getOrDefault(id,64);}\n    public static void clear(){var tm=Minecraft.getInstance().getTextureManager();for(var id:TEXTURES.values())tm.release(id);TEXTURES.clear();HEIGHTS.clear();}\n    private ClientSkinOverrides() {}")
rep(j/"client/ClientSkinOverrides.java","        ResourceLocation old = TEXTURES.put(payload.playerId(), id);","        ResourceLocation old = TEXTURES.put(payload.playerId(), id);\n        HEIGHTS.put(payload.playerId(),height);\n        if(id.equals(old)){image.close();return;}")
rep(j/"client/NpcAssetPack.java"," public static void refresh()throws IOException {"," public static void refresh()throws IOException {\n  StoryHead.clear();")
rep(j/"command/DeveloperCommands.java","        DeveloperMode.setEnabled(enabled);","        DeveloperMode.setEnabled(enabled);\n        source.getServer().getPlayerList().getPlayers().forEach(com.denis.newdawn.chat.StoryChatNetwork::mode);")
s=j/"command/StoryProgressCommands.java"
v=s.read_text()
a=v.index('String n=StoryProgress');b=v.index('return 1;',a)
s.write_text(v[:a]+'com.denis.newdawn.chat.StoryChatNetwork.send(p,"target",StringArgumentType.getString(c,"message"),false,0xB57EDC,0);'+v[b:])
rep(j/"client/ClientStoryWindowState.java","new StoryWindowScreen(payload.window())","new StoryWindowScreen(payload.window(),null,true,payload.speaker(),payload.thought(),payload.color())")
rep(j/"client/StoryWindowScreen.java","    private int boxX, boxY, boxW, boxH;","    private final String speaker;private final boolean thought;private final int color;\n    private int boxX, boxY, boxW, boxH;")
rep(j/"client/StoryWindowScreen.java","        super(Component.literal(window == null ? \"Новый рассвет\" : window.name()));",'''        this(window,parent,executeChoices,"default",false,0xB57EDC);
    }
    public StoryWindowScreen(StoryWindow window,Screen parent,boolean executeChoices,String speaker,boolean thought,int color){
        super(Component.literal(window == null ? "Новый рассвет" : window.name()));
        this.speaker=speaker;this.thought=thought;this.color=color;''')
rep(j/"client/StoryWindowScreen.java","        g.drawString(font, heading, boxX + 16, boxY + 10, StoryWindowStyle.PARCHMENT, false);","        if(!executeChoices)g.drawString(font,heading,boxX+16,boxY+10,StoryWindowStyle.PARCHMENT,false);")
rep(j/"client/StoryWindowScreen.java","        FormattedText formattedBody = Component.literal(window.body());","        if(executeChoices){StoryHead.prefix(g,font,speaker,bodyX,bodyY-4,color,255);int prefix=StoryHead.prefixWidth(font);bodyX+=prefix;bodyW=Math.max(20,bodyW-prefix);}\n        FormattedText formattedBody = Component.literal(window.body()).withStyle(s->s.withItalic(thought));")
rep(j/"client/StoryWindowStyle.java","    private static void drawIronCorners",'''    public static void drawChatPlate(GuiGraphics g,int x,int y,int w,int h,int alpha){
        g.fill(x-2,y+2,x+w+2,y+h+3,fadeColor(SHADOW,alpha));
        g.fill(x-1,y-1,x+w+1,y+h+1,fadeColor(IRON,alpha));
        g.fill(x,y,x+w,y+h,fadeColor(WOOD_DARK,alpha));
        g.fill(x+3,y+3,x+w-3,y+h-3,fadeColor(0xEC120F0C,alpha));
        g.fill(x+3,y+3,x+5,y+h-3,fadeColor(BRASS_DARK,alpha));
        g.fill(x+w-5,y+3,x+w-3,y+h-3,fadeColor(BRASS_DARK,alpha));
    }
    private static int fadeColor(int rgb,int alpha){return (((rgb>>>24)*alpha/255)<<24)|(rgb&0xffffff);}
    private static void drawIronCorners''')
# Existing dialogues get a speaker and thought metadata; old JSON defaults stay compatible.
rep(j/"npc/DialogueData.java","public record Line(String window,String mode,int ticks,String before,String during,String after){}","public record Line(String window,String mode,int ticks,String before,String during,String after,String speaker,boolean thought){public Line{speaker=speaker==null?\"\":speaker;}public Line(String w,String m,int t,String b,String d,String a){this(w,m,t,b,d,a,\"\",false);}}")
rep(j/"npc/DirectorNetwork.java","public record LineView(String token,String title,String body,List<String> choices,boolean auto){}","public record LineView(String token,String title,String body,List<String> choices,boolean auto,String speaker,boolean thought,int color){}")
rep(j/"npc/DirectorNetwork.java","public static void line(ServerPlayer p,StoryWindow w,String token,boolean auto){send(p,\"line\",\"\",new LineView(token,w.title().isBlank()?w.name():w.title(),w.body(),w.choices().stream().map(StoryChoice::label).toList(),auto));}","public static void line(ServerPlayer p,StoryWindow w,String token,boolean auto,StoryNpc npc,DialogueData.Line line){var v=com.denis.newdawn.chat.StoryChatSettings.get(p.serverLevel()).presentation(w.id());String source=line.speaker().isBlank()?v.source():line.speaker();if(source.isBlank()&&(w.title().equals(\"???\")||w.title().equalsIgnoreCase(\"Риша\")))source=\"target\";send(p,\"line\",\"\",new LineView(token,\"\",w.body(),w.choices().stream().map(StoryChoice::label).toList(),auto,com.denis.newdawn.chat.StorySpeaker.resolve(p,source,npc),line.thought()||v.thought(),v.rgb()));}")
rep(j/"npc/DialogueRuntime.java","DirectorNetwork.line(p,r.window,r.token,line.mode().equals(\"auto\"));","DirectorNetwork.line(p,r.window,r.token,line.mode().equals(\"auto\"),r.npc,line);")
rep(j/"client/DirectedLineScreen.java","g.drawString(font,font.plainSubstrByWidth(line.title(),w-28),x+14,y+10,StoryWindowStyle.PARCHMENT,false);int ty=y+32;for(var s:font.split(Component.literal(line.body()),w-28))","int prefix=StoryHead.prefixWidth(font);StoryHead.prefix(g,font,line.speaker(),x+14,y+28,line.color(),255);int ty=y+32;for(var s:font.split(Component.literal(line.body()).withStyle(st->st.withItalic(line.thought())),Math.max(20,w-28-prefix)))")
rep(j/"client/DirectedLineScreen.java","g.drawString(font,s,x+14,ty,StoryWindowStyle.PARCHMENT_DIM,false);","g.drawString(font,s,x+14+prefix,ty,StoryWindowStyle.PARCHMENT_DIM,false);")
# preserve metadata during all existing line edits.
s=j/"client/DialogueEditScreen.java"
v=s.read_text().replace('tab==6?t:l.after()));','tab==6?t:l.after(),l.speaker(),l.thought()));').replace('l.during(),l.after()));','l.during(),l.after(),l.speaker(),l.thought()));').replace('tab==6?value:l.after()));','tab==6?value:l.after(),l.speaker(),l.thought()));').replace('old.during(),old.after()));','old.during(),old.after(),old.speaker(),old.thought()));')
v=v.replace('lines.set(index,new DialogueData.Line(l.window(),l.mode(),ticks,l.before(),l.during(),l.after(),l.speaker(),l.thought()));','lines.set(index,new DialogueData.Line(l.window(),l.mode(),ticks,l.before(),l.during(),l.after(),b==null?l.speaker():b.getValue(),l.thought()));')
needle='if(tab==7){a=field(""+l.ticks(),x,93,w/2,6);'
assert needle in v
v=v.replace(needle,'if(tab==7){b=field(l.speaker(),x,126,w,240);b.setHint(Component.literal("auto / target / npc:ID / player:ник / portrait:файл.png"));button(l.thought()?"Тип: мысль":"Тип: речь",x,150,w,()->{capture();var old=line();lines.set(index,new DialogueData.Line(old.window(),old.mode(),old.ticks(),old.before(),old.during(),old.after(),old.speaker(),!old.thought()));rebuild();});a=field(""+l.ticks(),x,93,w/2,6);')
s.write_text(v)
mix=p/"src/main/resources/newdawn.mixins.json"
m=json.loads(mix.read_text());m["client"].append("ChatComponentMixin");mix.write_text(json.dumps(m,indent=2))
