package dev.dawnvision;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.EXTTextureFilterAnisotropic;
final class ScreenTexture extends DynamicTexture {
 private boolean mipReady;
 ScreenTexture(int width,int height){super(new NativeImage(width,height,false));}
 void uploadFrame(){
  super.upload();bind();
  NativeImage image=getPixels();if(image==null)return;
  int level=Math.min(8,31-Integer.numberOfLeadingZeros(Math.max(image.getWidth(),image.getHeight())));
  GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL12.GL_TEXTURE_MAX_LEVEL,level);
  GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);mipReady=true;setFilter(true,true);
  if(GL.getCapabilities().GL_EXT_texture_filter_anisotropic){
   float max=GL11.glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT);
   GL11.glTexParameterf(GL11.GL_TEXTURE_2D,EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT,Math.min(8f,max));
  }
 }
 @Override public void setFilter(boolean blur,boolean mipmap){super.setFilter(true,mipReady);}
}