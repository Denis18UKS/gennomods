package com.denis.newdawn.client;
import com.denis.newdawn.entity.StoryNpc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public final class StoryNpcRenderer extends GeoEntityRenderer<StoryNpc>{
 public StoryNpcRenderer(EntityRendererProvider.Context c){super(c,new GeoModel<StoryNpc>(){
 public ResourceLocation getModelResource(StoryNpc n){return asset(n.model(),"geo/custom/",ResourceLocation.fromNamespaceAndPath("newdawn","geo/story_npc.geo.json"));}
 public ResourceLocation getTextureResource(StoryNpc n){return asset(n.skin(),"textures/custom/",ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png"));}
 public ResourceLocation getAnimationResource(StoryNpc n){return asset(n.animationFile(),"animations/custom/",ResourceLocation.fromNamespaceAndPath("newdawn","animations/story_npc.animation.json"));}
 });shadowRadius=.3f;}
 private static ResourceLocation asset(String name,String prefix,ResourceLocation fallback){if(name.isBlank())return fallback;ResourceLocation id=ResourceLocation.tryParse("newdawn:"+prefix+name);return id!=null&&net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(id).isPresent()?id:fallback;}
}