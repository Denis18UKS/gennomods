package dev.dawnvision;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.zip.*;
/** Client-local helper; never installs globally or accepts paths from the game server. */
public final class Ffmpeg {
 private Ffmpeg(){}
 static final String VERSION="8.1.2";
 static final String URL="https://github.com/GyanD/codexffmpeg/releases/download/8.1.2/ffmpeg-8.1.2-full_build.zip";
 static final String SHA="B8CDEFAB5F50590A076C27C2B56B0294A0E6154FADED28BA1BA05EBC4F801F57";
 static final long LIMIT=400L*1024*1024;
 private static volatile boolean installing=false;
 private static volatile String status="";
 public static String status(){return status;}public static boolean installing(){return installing;}
 static boolean windows(){return System.getProperty("os.name","").toLowerCase(Locale.ROOT).contains("win");}
 static Path home(Path game){return game.resolve("dawnvision").resolve("ffmpeg");}
 static Path portable(Path game){return home(game).resolve(windows()?"ffmpeg.exe":"ffmpeg");}
 static Path valid(String value){try{if(value==null||value.isBlank())return null;Path p=Path.of(value).toAbsolutePath().normalize();return Files.isRegularFile(p)&&(windows()||Files.isExecutable(p))?p:null;}catch(Exception e){return null;}}
 public static String resolve(Path game){
 Path p=valid(System.getProperty("dawnvision.ffmpeg"));if(p!=null)return p.toString();
 try{p=valid(Files.readString(home(game).resolve("path.txt")).strip());if(p!=null)return p.toString();}catch(IOException ignored){}
 p=valid(portable(game).toString());if(p!=null)return p.toString();
 String env=System.getenv("PATH");if(env!=null)for(String dir:env.split(java.util.regex.Pattern.quote(File.pathSeparator))){if(dir.isBlank())continue;try{p=valid(Path.of(dir.replace("\"",""),windows()?"ffmpeg.exe":"ffmpeg").toString());if(p!=null)return p.toString();}catch(Exception ignored){}}
 return null;
 }
 public static void select(Path game,String input)throws IOException{
 Path p=valid(input);if(p==null||!p.getFileName().toString().equalsIgnoreCase(windows()?"ffmpeg.exe":"ffmpeg"))throw new IOException("Выберите файл ffmpeg"+(windows()?".exe":""));
 Files.createDirectories(home(game));Files.writeString(home(game).resolve("path.txt"),p.toString());status="FFmpeg выбран. Перезапустите только трансляцию.";
 }
 public static synchronized void install(Path game){
 if(installing)return;if(!windows()||!Set.of("amd64","x86_64").contains(System.getProperty("os.arch","").toLowerCase(Locale.ROOT))){status="Автоустановка только для Windows x64. Выберите FFmpeg вручную.";return;}
 installing=true;status="Загрузка FFmpeg "+VERSION+"…";
 Thread.ofVirtual().start(()->{Path archive=null,tmp=null;
 try{
 Files.createDirectories(home(game));archive=Files.createTempFile(home(game),"ffmpeg-",".zip");
 var client=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();
 var request=HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofMinutes(5)).GET().build();
 var response=client.send(request,HttpResponse.BodyHandlers.ofInputStream());
 try(InputStream in=response.body();OutputStream out=Files.newOutputStream(archive)){
 if(response.statusCode()!=200)throw new IOException("HTTP "+response.statusCode());
 MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];int n;long size=0,last=0;
 while((n=in.read(b))!=-1){size+=n;if(size>LIMIT)throw new IOException("Слишком большой архив");md.update(b,0,n);out.write(b,0,n);if(size-last>4*1024*1024){last=size;status="Загружено "+size/1024/1024+" МБ";}}
 if(!HexFormat.of().formatHex(md.digest()).equalsIgnoreCase(SHA))throw new IOException("SHA-256 не совпадает; архив не запущен");
 }
 status="Проверено. Распаковка…";tmp=Files.createTempFile(home(game),"ffmpeg-",".tmp");
 boolean found=false;
 try(ZipInputStream zip=new ZipInputStream(Files.newInputStream(archive))){ZipEntry entry;while((entry=zip.getNextEntry())!=null){
 if(!entry.isDirectory()&&entry.getName().equals("ffmpeg-"+VERSION+"-full_build/bin/ffmpeg.exe")){
 try(OutputStream out=Files.newOutputStream(tmp)){byte[] b=new byte[65536];long size=0;int n;while((n=zip.read(b))!=-1){size+=n;if(size>LIMIT)throw new IOException("Слишком большой EXE");out.write(b,0,n);}}found=true;break;}
 }}
 if(!found)throw new IOException("ffmpeg.exe не найден в проверенном архиве");
 Files.move(tmp,portable(game),StandardCopyOption.REPLACE_EXISTING);Files.writeString(home(game).resolve("source.txt"),URL+"\nSHA256 "+SHA+"\nFFmpeg: https://ffmpeg.org/\n");status="FFmpeg установлен. Перезапустите только трансляцию.";
 }catch(Exception e){status="FFmpeg: "+e.getMessage();}finally{try{if(archive!=null)Files.deleteIfExists(archive);if(tmp!=null)Files.deleteIfExists(tmp);}catch(IOException ignored){}installing=false;}});
 }
}