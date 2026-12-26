package dev.masterki.utilities;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import java.util.Random;
public final class PhotoCodecTest{
 public static void main(String[] args)throws Exception{
  var random=new Random(42);var image=new BufferedImage(320,180,BufferedImage.TYPE_INT_RGB);
  for(int y=0;y<180;y++)for(int x=0;x<320;x++)image.setRGB(x,y,random.nextInt(0x1000000));
  byte[] photo=PhotoCodec.encode(image);if(photo.length>NavigatorNetwork.MAX_PHOTO)throw new AssertionError("size");
  var decoded=PhotoCodec.decode(photo);if(decoded.getWidth()!=320||decoded.getHeight()!=180)throw new AssertionError("dimensions");
  byte[] sanitized=PhotoCodec.sanitize(photo);if(sanitized.length>NavigatorNetwork.MAX_PHOTO)throw new AssertionError("sanitized size");
  var wrong=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(640,360,BufferedImage.TYPE_INT_RGB),"jpeg",wrong);
  for(byte[] invalid:new byte[][]{wrong.toByteArray(),new byte[]{0,1,2,3},new byte[NavigatorNetwork.MAX_PHOTO+1]}){
   try{PhotoCodec.decode(invalid);throw new AssertionError("invalid accepted");}catch(java.io.IOException expected){}
  }
  System.out.println("PASS: bounded screenshot encoding, JPEG round trip, sanitization and invalid photo rejection");
 }
}
