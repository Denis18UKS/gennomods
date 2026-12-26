package dev.zunserz.amulets.client;
import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import org.joml.Matrix4f;
import dev.zunserz.amulets.*;

public final class PowerWheel extends Screen {
 private static final KeyMapping EXTRACT=new KeyMapping("key.modularamulets.extract",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_K,"key.categories.modularamulets");
 private static final KeyMapping KEY=new KeyMapping("key.modularamulets.radial",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.modularamulets");
 @EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
 public static class ModEvents {@SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);e.register(EXTRACT);}}
 @EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT)
 public static class GameEvents {@SubscribeEvent public static void tick(ClientTickEvent.Post e){var mc=Minecraft.getInstance();while(EXTRACT.consumeClick())if(mc.player!=null&&mc.screen==null&&mc.getConnection()!=null&&CrystalStacks.isAmulet(mc.player.getMainHandItem()))mc.getConnection().sendCommand("amulet_extract");while(KEY.consumeClick())if(mc.player!=null&&mc.screen==null&&ModularAmulets.primary(mc.player).isPresent())mc.setScreen(new PowerWheel());}}
 private CrystalData data;private final List<String> keys=new ArrayList<>();private int page;
 private static final int PAGE=8;
 private long opened=System.nanoTime(),closing=0;
 private int focus=-1;
 private PowerWheel(){super(Component.translatable("gui.modularamulets.title"));}
 @Override protected void init(){
  if(data==null){data=ModularAmulets.primary(minecraft.player).map(s->CrystalStacks.read(s.stack())).orElse(ModularAmulets.BLANK);keys.addAll(data.keys());}
  page=Math.min(page,pages()-1);
 }
 private int pages(){return Math.max(1,(keys.size()+PAGE-1)/PAGE);}
 private int count(){return Math.min(PAGE,keys.size()-page*PAGE);}
 private int cx(){return width/2;} private int cy(){return (height-45)/2;}
 private int controlsY(){return height-46;}
 private String selectedId(){return focus>=0&&focus<count()?keys.get(page*PAGE+focus):null;}
 private int step(){return hasShiftDown()?10:1;}
 private void adjust(int delta){String id=selectedId();if(id==null)return;int current=data.selectedLevel(id),max=data.maxLevel(id),next=Math.clamp(current+delta,1,max);if(next==current)return;boolean active=data.active(id);data=data.selectLevel(id,next);if(minecraft.getConnection()!=null)minecraft.getConnection().sendCommand("amulet_level "+id+" "+next);if(!active){data=data.toggle(id,false);send(id,false);}}
 private float outer(){return Math.max(14,Math.min(100,Math.min(width/2f-10,(height-(pages()>1?145:129))/2f)));}
 private float inner(){return outer()*.48f;}
 private double angle(int i){return -Math.PI/2+2*Math.PI*i/Math.max(1,count());}
 private double half(){return Math.PI/Math.max(1,count())-.035;}
 private int hit(double mx,double my){
  double dx=mx-cx(),dy=my-cy(),dist=Math.hypot(dx,dy);if(dist<inner()||dist>outer())return -1;
  double a=Math.atan2(dy,dx);
  for(int i=0;i<count();i++){double delta=Math.atan2(Math.sin(a-angle(i)),Math.cos(a-angle(i)));if(Math.abs(delta)<half())return i;}
  return -1;
 }
 private void send(String id,boolean on){if(minecraft.getConnection()!=null)minecraft.getConnection().sendCommand("amulet_toggle "+id+" "+on);}
 private void all(boolean on){data=data.all(on);send("all",on);}
 private void toggle(int i){String id=keys.get(page*PAGE+i);boolean on=!data.active(id);data=data.toggle(id,on);send(id,on);focus=i;}
 private int bw(){return Math.min(115,Math.max(60,(width-24)/2));}
 private boolean within(double x,double y,int l,int t,int w,int h){return x>=l&&x<l+w&&y>=t&&y<t+h;}
 @Override public boolean mouseClicked(double mx,double my,int button){
  if(closing!=0)return false;
  if(button==0&&selectedId()!=null){int y=controlsY();if(within(mx,my,cx()-87,y,20,18)){adjust(-step());return true;}if(within(mx,my,cx()+67,y,20,18)){adjust(step());return true;}if(within(mx,my,cx()-65,y,40,18)){toggle(focus);return true;}}
  int i=hit(mx,my);if(i>=0&&(button==0||button==1)){focus=i;if(button==1)toggle(i);return true;}if(button!=0)return false;
  if(within(mx,my,cx()-bw()-3,height-25,bw(),19)){all(true);return true;}
  if(within(mx,my,cx()+3,height-25,bw(),19)){all(false);return true;}
  if(pages()>1&&within(mx,my,cx()-51,27,19,15)){page=Math.max(0,page-1);focus=-1;return true;}
  if(pages()>1&&within(mx,my,cx()+32,27,19,15)){page=Math.min(pages()-1,page+1);focus=-1;return true;}
  return super.mouseClicked(mx,my,button);
 }
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
  if(selectedId()!=null&&within(x,y,cx()-87,controlsY(),174,18)&&vertical!=0){adjust(vertical>0?step():-step());return true;}
  if(pages()>1&&vertical!=0){page=Math.clamp(page+(vertical>0?-1:1),0,pages()-1);focus=-1;return true;}return false;
 }
 @Override public boolean keyPressed(int key,int scan,int mods){
  if(key==GLFW.GLFW_KEY_ESCAPE||KEY.matches(key,scan)){onClose();return true;}
  if(selectedId()!=null&&(key==GLFW.GLFW_KEY_EQUAL||key==GLFW.GLFW_KEY_KP_ADD)){adjust(step());return true;}
  if(selectedId()!=null&&(key==GLFW.GLFW_KEY_MINUS||key==GLFW.GLFW_KEY_KP_SUBTRACT)){adjust(-step());return true;}
  if(key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_8&&key-GLFW.GLFW_KEY_1<count()){toggle(key-GLFW.GLFW_KEY_1);return true;}
  return super.keyPressed(key,scan,mods);
 }
 @Override public void onClose(){if(closing==0)closing=System.nanoTime();}
 private static int mix(int a,int b,float t){int out=0xff000000;for(int s:new int[]{16,8,0})out|=Math.round(((a>>s)&255)*(1-t)+((b>>s)&255)*t)<<s;return out;}
 private int accent(){return mix(0xff000000|data.color(),0xffe6d9fc,.36f);}
 private static int alpha(int c,float a){return (Math.round(((c>>>24)&255)*a)<<24)|(c&0xffffff);}
 private static void vertex(BufferBuilder b,Matrix4f m,float x,float y,int c){b.addVertex(m,x,y,0).setColor(c);}
 private static void arc(BufferBuilder b,Matrix4f m,float x,float y,float r1,float r2,double a,double end,int c1,int c2){
  int n=Math.max(4,(int)Math.ceil((end-a)*24));
  for(int i=0;i<n;i++){double t=a+(end-a)*i/n,u=a+(end-a)*(i+1)/n;float ct=(float)Math.cos(t),st=(float)Math.sin(t),cu=(float)Math.cos(u),su=(float)Math.sin(u);
   vertex(b,m,x+r1*ct,y+r1*st,c1);vertex(b,m,x+r2*ct,y+r2*st,c2);vertex(b,m,x+r2*cu,y+r2*su,c2);
   vertex(b,m,x+r1*ct,y+r1*st,c1);vertex(b,m,x+r2*cu,y+r2*su,c2);vertex(b,m,x+r1*cu,y+r1*su,c1);
  }
 }
 private void drawWheel(GuiGraphics g,int hovered,float opacity){
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
  RenderSystem.setShader(GameRenderer::getPositionColorShader);
  Matrix4f m=g.pose().last().pose();BufferBuilder b=Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_COLOR);
  float x=cx(),y=cy(),r=outer(),in=inner();int accent=accent();
  arc(b,m,x,y,0,r+3,0,Math.PI*2,alpha(0xea17131e,opacity),alpha(0xea17131e,opacity));
  arc(b,m,x,y,r+1,r+3,0,Math.PI*2,alpha(0xff625569,opacity),alpha(0xff332d3c,opacity));
  for(int i=0;i<count();i++){
   boolean on=data.active(keys.get(page*PAGE+i)),hover=i==hovered||i==focus;
   double a=angle(i)-half(),z=angle(i)+half();
   int near=on?mix(0xff201a2a,accent,.23f):0xff24222c;
   int far=on?mix(0xff201a2a,accent,.48f):0xff34313b;
   if(hover){near=mix(near,0xffeee0c8,.22f);far=mix(far,0xffeee0c8,.28f);}
   arc(b,m,x,y,in+2,r-2,a,z,alpha(near,opacity),alpha(far,opacity));
   int line=on?accent:0xff625c68;
   arc(b,m,x,y,r-4,r-2,a,z,alpha(line,opacity),alpha(line,opacity));
   if(hover)arc(b,m,x,y,in+2,in+4,a,z,alpha(0xffeee0c8,opacity),alpha(0xffeee0c8,opacity));
  }
  arc(b,m,x,y,0,in,0,Math.PI*2,alpha(0xff201b29,opacity),alpha(0xff100e16,opacity));
  arc(b,m,x,y,in-1,in+1,0,Math.PI*2,alpha(0xff77647e,opacity),alpha(0xff77647e,opacity));
  BufferUploader.drawWithShader(b.buildOrThrow());RenderSystem.enableCull();
 }
 private ItemStack specialIcon(String id){return new ItemStack(switch(id){
  case "modularamulets:repel_creepers"->Items.CREEPER_HEAD;case "modularamulets:repel_phantoms"->Items.PHANTOM_MEMBRANE;
  case "modularamulets:item_magnet"->Items.IRON_INGOT;case "modularamulets:xp_magnet","modularamulets:xp_bonus"->Items.EXPERIENCE_BOTTLE;
  case "modularamulets:kill_heal"->Items.GOLDEN_APPLE;case "modularamulets:hunger_guard"->Items.GOLDEN_CARROT;
  case "modularamulets:fall_guard"->Items.FEATHER;case "modularamulets:levitation_guard"->Items.SHULKER_SHELL;
  case "modularamulets:swim"->Items.PRISMARINE_CRYSTALS;case "modularamulets:knockback_guard"->Items.SHIELD;
  case "modularamulets:freeze_guard"->Items.BLUE_ICE;case "modularamulets:reach"->Items.SPYGLASS;
  case "modularamulets:poison_guard"->Items.MILK_BUCKET;case "modularamulets:periodic_absorption"->Items.ENCHANTED_GOLDEN_APPLE;default->Items.AMETHYST_SHARD;});}
 private void effectIcon(GuiGraphics g,String id,int x,int y){
  var loc=ResourceLocation.tryParse(id);
  var holder=loc==null?java.util.Optional.<net.minecraft.core.Holder.Reference<net.minecraft.world.effect.MobEffect>>empty():BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT,loc));
  if(holder.isPresent()){g.blit(x-9,y-9,0,18,18,minecraft.getMobEffectTextures().get(holder.get()));}
  else g.renderItem(specialIcon(id),x-8,y-8);
 }
 private void pill(GuiGraphics g,int x,int y,int w,int h,Component label,int mx,int my,boolean selected){
  boolean over=within(mx,my,x,y,w,h);int c=selected?accent():0xff827887;
  g.fill(x+2,y,x+w-2,y+h,0xeb191622);g.fill(x,y+2,x+w,y+h-2,0xeb191622);
  g.fill(x+2,y,x+w-2,y+1,c);g.fill(x+2,y+h-1,x+w-2,y+h,c);
  if(over)g.fill(x+2,y+2,x+w-2,y+h-2,0x334d435b);
  g.drawCenteredString(font,font.plainSubstrByWidth(label.getString(),w-6),x+w/2,y+(h-8)/2,0xffeee8f5);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  long now=System.nanoTime();float t=closing==0?Math.clamp((now-opened)/160000000f,0,1):1-Math.clamp((now-closing)/120000000f,0,1);
  if(closing!=0&&t<=0){minecraft.setScreen(null);return;}
  g.fill(0,0,width,height,alpha(0x95100d17,t));
  int hovered=hit(mx,my);float ease=1-(1-t)*(1-t);
  g.pose().pushPose();g.pose().translate(cx(),cy(),0);g.pose().scale(.94f+.06f*ease,.94f+.06f*ease,1);g.pose().translate(-cx(),-cy(),0);
  drawWheel(g,hovered,ease);
  if(t>.18f){
   for(int i=0;i<count();i++){
    String id=keys.get(page*PAGE+i);float radius=(outer()+inner())/2;int x=cx()+Math.round(radius*(float)Math.cos(angle(i))),y=cy()+Math.round(radius*(float)Math.sin(angle(i)));
    effectIcon(g,id,x,y-(outer()>55?5:0));
    if(outer()>55){String level=id.equals(CrystalData.CREEPER)?data.selectedLevel(id)+"m":Integer.toString(data.selectedLevel(id));g.drawCenteredString(font,(data.active(id)?"+ ":"- ")+level,x,y+7,data.active(id)?0xffede5ff:0xffaaa3b0);}
   }
   ModularAmulets.primary(minecraft.player).ifPresent(s->{
    ItemStack copy=CrystalStacks.write(s.stack().copy(),data);
    g.pose().pushPose();g.pose().translate(cx(),cy()-2,100);float scale=Math.clamp(inner()/10f,1f,3.5f);g.pose().scale(scale,scale,scale);
    AmuletRenderer.ACTIVE_PREVIEW.set(true);try{g.renderItem(copy,-8,-8);}finally{AmuletRenderer.ACTIVE_PREVIEW.remove();g.pose().popPose();}
   });
  }
  g.pose().popPose();
  g.drawCenteredString(font,title,cx(),6,0xffeee8f5);
  int active=data.keys().size()-data.disabled().size();
  g.drawCenteredString(font,Component.translatable("gui.modularamulets.active_count",active,keys.size()),cx(),17,active>0?accent():0xffa49ba8);
  if(pages()>1){pill(g,cx()-51,27,19,15,Component.literal("<"),mx,my,false);pill(g,cx()+32,27,19,15,Component.literal(">"),mx,my,false);g.drawCenteredString(font,(page+1)+"/"+pages(),cx(),31,0xffc7bacd);}
  int detail=focus>=0?focus:hovered;
  if(detail>=0&&detail<count()){
   String id=keys.get(page*PAGE+detail);
   String label=font.plainSubstrByWidth(SpecialNames.label(id).getString(),width-12);
   g.drawCenteredString(font,label,cx(),height-59,0xffeee8f5);
   String value=data.selectedLevel(id)+" / "+data.maxLevel(id)+(id.equals(CrystalData.CREEPER)?" m":"");
   int yy=controlsY();if(focus>=0){pill(g,cx()-87,yy,20,18,Component.literal("−"),mx,my,data.selectedLevel(id)>1);pill(g,cx()+67,yy,20,18,Component.literal("+"),mx,my,data.selectedLevel(id)<data.maxLevel(id));pill(g,cx()-65,yy,40,18,Component.translatable(data.active(id)?"gui.modularamulets.short_on":"gui.modularamulets.short_off"),mx,my,data.active(id));g.drawCenteredString(font,value,cx()+21,yy+5,data.active(id)?accent():0xffaaa3b0);}else g.drawCenteredString(font,value,cx(),yy+5,0xffaaa3b0);
  }else g.drawCenteredString(font,Component.translatable("gui.modularamulets.hint"),cx(),height-46,0xffb7acbf);
  pill(g,cx()-bw()-3,height-25,bw(),19,Component.translatable("gui.modularamulets.on"),mx,my,active>0);
  pill(g,cx()+3,height-25,bw(),19,Component.translatable("gui.modularamulets.off"),mx,my,active==0);
 }
 @Override public boolean isPauseScreen(){return false;}
}
