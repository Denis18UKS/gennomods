package dev.dawnvision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.*;
/** Reads the actual baked quads, per-face UVs and texture alpha from the resource pack. */
final class WindowModels {
 static final Map<Integer,RayModel.Mesh> meshes=new HashMap<>();
 static final Set<Integer> failed=new HashSet<>();
 static final Map<ResourceLocation,int[]> images=new HashMap<>();
 static final int SIZE=32;
 static void clear(){meshes.clear();failed.clear();images.clear();}
 static int[] image(Minecraft m,TextureAtlasSprite sprite)throws Exception{
  var name=sprite.contents().name();int[] old=images.get(name);if(old!=null)return old;
  var loc=ResourceLocation.fromNamespaceAndPath(name.getNamespace(),"textures/"+name.getPath()+".png");
  var resource=m.getResourceManager().getResource(loc);
  if(resource.isEmpty())throw new java.io.IOException("No texture "+loc);
  try(var stream=resource.get().open();NativeImage im=NativeImage.read(stream)){
   int w=Math.min(im.getWidth(),sprite.contents().width()),h=Math.min(im.getHeight(),sprite.contents().height());
   if(w<1||h<1)throw new java.io.IOException("Empty sprite");
   int[] out=new int[SIZE*SIZE];
   for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){int c=im.getPixelRGBA(x*w/SIZE,y*h/SIZE);out[y*SIZE+x]=(c&0xff00ff00)|((c&255)<<16)|((c>>16)&255);}
   images.put(name,out);return out;
  }
 }
 static void sample(VisionData d,Minecraft m){
  int budget=10;
  for(int id:d.colors().keySet()){
   if(budget<=0)break;if(meshes.containsKey(id)||failed.contains(id))continue;budget--;
   try{
    var state=Block.stateById(id);var model=m.getBlockRenderer().getBlockModel(state);
    List<BakedQuad> quads=new ArrayList<>(model.getQuads(state,null,RandomSource.create(42)));
    for(Direction face:Direction.values())quads.addAll(model.getQuads(state,face,RandomSource.create(42)));
    if(quads.isEmpty()){failed.add(id);continue;}
    List<RayModel.Triangle> tris=new ArrayList<>();
    for(BakedQuad quad:quads){
     int[] data=quad.getVertices();int stride=data.length/4;if(stride<6||data.length%4!=0)continue;
     var sprite=quad.getSprite();int[] pix;
     try{pix=image(m,sprite);}catch(Exception ex){pix=new int[SIZE*SIZE];Arrays.fill(pix,0xff000000|d.colors().getOrDefault(id,0x999999));}
     RayModel.Vertex[] vs=new RayModel.Vertex[4];double du=sprite.getU1()-sprite.getU0(),dv=sprite.getV1()-sprite.getV0();if(du<=0||dv<=0)continue;
     for(int i=0;i<4;i++){int j=i*stride;vs[i]=new RayModel.Vertex(Float.intBitsToFloat(data[j]),Float.intBitsToFloat(data[j+1]),Float.intBitsToFloat(data[j+2]),(Float.intBitsToFloat(data[j+4])-sprite.getU0())/du,(Float.intBitsToFloat(data[j+5])-sprite.getV0())/dv);}
     var face=quad.getDirection();int axis=face.getAxis()==Direction.Axis.X?0:face.getAxis()==Direction.Axis.Y?1:2;
     int tint=0xffffff;if(quad.isTinted()){int col=m.getBlockColors().getColor(state,null,null,quad.getTintIndex());if(col!=-1)tint=col&0xffffff;else tint=d.colors().getOrDefault(id,0xffffff);}
     tris.add(new RayModel.Triangle(vs[0],vs[1],vs[2],pix,SIZE,tint,axis,face==Direction.UP));
     tris.add(new RayModel.Triangle(vs[0],vs[2],vs[3],pix,SIZE,tint,axis,face==Direction.UP));
    }
    if(tris.isEmpty())failed.add(id);else meshes.put(id,new RayModel.Mesh(List.copyOf(tris)));
   }catch(Exception e){failed.add(id);}
  }
  if(meshes.size()>4096||images.size()>4096)clear();
 }
}