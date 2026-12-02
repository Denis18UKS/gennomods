package dev.dawnvision;
import java.io.*;
import java.util.*;
import java.util.zip.*;
/** Server block states, not captured screenshots. */
public record VisionData(int x0,int y0,int z0,int w,int h,int d,long time,boolean rain,boolean thunder,boolean sky,int[] cells,Map<Integer,Integer> colors) {
 public static final int R=80,H=129,W=161,D=161,MAX_BYTES=950000;
 public int cell(int x,int y,int z){int i=x-x0,j=y-y0,k=z-z0;if(i<0||i>=w||j<0||j>=h||k<0||k>=d)return 0;return cells[(j*d+k)*w+i];}
 public boolean contains(int x,int y,int z){return x>=x0&&x<x0+w&&y>=y0&&y<y0+h&&z>=z0&&z<z0+d;}
 public static int pack(int stateId,int light){if(stateId<0||stateId>=0xfffffe)throw new IllegalArgumentException("Invalid block state");return (Math.max(0,Math.min(15,light))<<24)|(stateId+1);}
 public static int id(int v){return (v&0xffffff)-1;}
 public static int light(int v){return (v>>>24)&15;}
 public byte[] encode()throws IOException{
 ByteArrayOutputStream bytes=new ByteArrayOutputStream();Deflater def=new Deflater(Deflater.BEST_SPEED);
 try(DataOutputStream out=new DataOutputStream(new DeflaterOutputStream(bytes,def))){
 out.writeInt(0x44563131);out.writeInt(x0);out.writeInt(y0);out.writeInt(z0);out.writeShort(w);out.writeShort(h);out.writeShort(d);out.writeLong(time);out.writeBoolean(rain);out.writeBoolean(thunder);out.writeBoolean(sky);
 out.writeInt(colors.size());for(var e:colors.entrySet()){out.writeInt(e.getKey());out.writeInt(e.getValue());}
 for(int i=0;i<cells.length;){int v=cells[i],j=i+1;while(j<cells.length&&cells[j]==v&&j-i<65535)j++;out.writeShort(j-i);out.writeInt(v);i=j;}
 }finally{def.end();}
 if(bytes.size()>MAX_BYTES)throw new IOException("Слишком большой снимок мира");
 return bytes.toByteArray();
 }
 public static VisionData decode(byte[] bytes)throws IOException{
 if(bytes.length>MAX_BYTES)throw new IOException("Snapshot too large");
 try(DataInputStream in=new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(bytes)))){
 if(in.readInt()!=0x44563131)throw new IOException("Snapshot version");
 int x=in.readInt(),y=in.readInt(),z=in.readInt(),w=in.readUnsignedShort(),h=in.readUnsignedShort(),d=in.readUnsignedShort();
 if(w<1||w>W||h<1||h>H||d<1||d>D)throw new IOException("Snapshot dimensions");
 long time=in.readLong();boolean rain=in.readBoolean(),thunder=in.readBoolean(),sky=in.readBoolean();
 int n=in.readInt();if(n<0||n>65536)throw new IOException("Palette size");
 Map<Integer,Integer> colors=new HashMap<>();for(int i=0;i<n;i++)colors.put(in.readInt(),in.readInt());
 int[] cells=new int[w*h*d];for(int i=0;i<cells.length;){int count=in.readUnsignedShort(),v=in.readInt();if(count==0||count>cells.length-i)throw new IOException("Invalid RLE");Arrays.fill(cells,i,i+count,v);i+=count;}
 if(in.read()!=-1)throw new IOException("Trailing snapshot data");
 return new VisionData(x,y,z,w,h,d,time,rain,thunder,sky,cells,Map.copyOf(colors));
 }}
}