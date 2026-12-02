package com.denis.newdawn.client;
import com.denis.newdawn.entity.StoryNpc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public final class StoryNpcRenderer extends GeoEntityRenderer<StoryNpc>{
 public StoryNpcRenderer(EntityRendererProvider.Context c){super(c,new GeoModel<StoryNpc>(){
 public ResourceLocation getModelResource(StoryNpc n){return ResourceLocation.fromNamespaceAndPath("newdawn","geo/story_npc.geo.json");}
 public ResourceLocation getTextureResource(StoryNpc n){return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");}
 public ResourceLocation getAnimationResource(StoryNpc n){return ResourceLocation.fromNamespaceAndPath("newdawn","animations/story_npc.animation.json");}
 });shadowRadius=.3f;}
}