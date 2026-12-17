package com.denis.newdawn.client;
import com.denis.newdawn.chat.StorySpeaker;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
/** Reuses the Minecraft skin texture directly. Cache only UV metadata; no per-frame texture allocations. */
public final class StoryHead{
 private static final ResourceLocation DEFAULT=ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
 private record Face(ResourceLocation texture,int width,int height,int unit,boolean portrait){}
 private static final Map<ResourceLocation,Face> cache=new LinkedHashMap<>(128,.75f,true){protected boolean removeEldestEntry(Map.Entry<ResourceLocation,Face> e){return size()>256;}};
 private StoryHead(){}
 public static void clear(){cache.clear();}
 private static Face defaultFace(){return new Face(DEFAULT,64,64,8,false);}
 private static Face player(UUID id){var mc=Minecraft.getInstance();var info=mc.getConnection()==null?null:mc.getConnection().getPlayerInfo(id);ResourceLocation texture=ClientSkinOverrides.texture(id);if(texture!=null)return new Face(texture,64,ClientSkinOverrides.height(id),8,false);if(info!=null)return new Face(info.getSkin().texture(),64,64,8,false);if(mc.player!=null&&mc.player.getUUID().equals(id))return new Face(mc.player.getSkin().texture(),64,64,8,false);return defaultFace();}
 private static Face face(String source){if(source==null||source.isBlank())return defaultFace();if(source.startsWith("player:")){try{return player(UUID.fromString(source.substring(7)));}catch(RuntimeException ex){return defaultFace();}}
 boolean portrait=source.startsWith("portrait:");if(!portrait&&!source.startsWith("skin:"))return defaultFace();String path=source.substring(source.indexOf(':')+1);if(!StorySpeaker.validPath(path))return defaultFace();ResourceLocation id=ResourceLocation.tryParse("newdawn:textures/custom/"+path);if(id==null)return defaultFace();
 // Portrait mode may share a source file with skin mode; cache the dimensions, not the chosen mode.
 Face f=cache.get(id);if(f==null){try{var res=Minecraft.getInstance().getResourceManager().getResource(id);if(res.isEmpty())return defaultFace();try(var in=res.get().open();var image=NativeImage.read(in)){int w=image.getWidth(),h=image.getHeight();if(w<1||h<1||w>2048||h>2048)return defaultFace();f=new Face(id,w,h,w/8,false);cache.put(id,f);}}catch(Exception ex){return defaultFace();}}
 if(portrait)return new Face(id,f.width,f.height,0,true);if(f.width<64||f.width%8!=0||(f.height!=f.width&&f.height*2!=f.width))return defaultFace();return f;
 }
 public static int prefixWidth(Font font){return font.width("[")+font.width("]")+20;}
 public static void prefix(GuiGraphics g,Font font,String source,int x,int y,int rgb,int alpha){int a=Math.max(0,Math.min(255,alpha));if(a<4)return;int color=(a<<24)|(rgb&0xffffff);g.drawString(font,"[",x,y+4,color,false);int head=x+font.width("[")+2;Face f=face(source);RenderSystem.enableBlend();g.setColor(1,1,1,a/255f);
 try{if(f.portrait)g.blit(f.texture,head,y,16,16,0,0,f.width,f.height,f.width,f.height);else{int u=f.unit;g.blit(f.texture,head,y,16,16,u,u,u,u,f.width,f.height);g.blit(f.texture,head,y,16,16,u*5,u,u,u,f.width,f.height);}}finally{g.setColor(1,1,1,1);}
 g.drawString(font,"]",head+18,y+4,color,false);
 }
}