package dev.masterki.utilities;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.*;
import javax.imageio.stream.*;
public final class PhotoCodec{
 public static final int WIDTH=320,HEIGHT=180;
 private PhotoCodec(){}
 public static byte[] encode(BufferedImage image)throws IOException{
  if(image.getWidth()!=WIDTH||image.getHeight()!=HEIGHT)throw new IOException("size");
  var writer=ImageIO.getImageWritersByFormatName("jpeg").next();
  try{for(float q:new float[]{.78f,.60f,.42f,.26f}){
   var bytes=new ByteArrayOutputStream();try(var out=new MemoryCacheImageOutputStream(bytes)){
    writer.setOutput(out);var param=writer.getDefaultWriteParam();param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);param.setCompressionQuality(q);writer.write(null,new IIOImage(image,null,null),param);out.flush();
   }
   if(bytes.size()<=NavigatorNetwork.MAX_PHOTO)return bytes.toByteArray();
  }}finally{writer.dispose();}throw new IOException("photo too large");
 }
 // Decode only the expected bounded JPEG dimensions. Re-encode server-side
 // to strip metadata and reject malformed images before persistence.
 public static BufferedImage decode(byte[] data)throws IOException{
  if(data.length<4||data.length>NavigatorNetwork.MAX_PHOTO||(data[0]&255)!=255||(data[1]&255)!=216)throw new IOException("bad photo");
  try(var stream=new MemoryCacheImageInputStream(new ByteArrayInputStream(data))){
   var readers=ImageIO.getImageReaders(stream);if(!readers.hasNext())throw new IOException("format");
   var r=readers.next();try{r.setInput(stream,true,true);if(!r.getFormatName().equalsIgnoreCase("JPEG")||r.getWidth(0)!=WIDTH||r.getHeight(0)!=HEIGHT)throw new IOException("dimensions");return r.read(0);}finally{r.dispose();}
  }
 }
 public static byte[] sanitize(byte[] data)throws IOException{return data.length==0?data:encode(decode(data));}
}
