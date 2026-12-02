package dev.dawnvision;
import java.io.IOException;
import java.nio.file.*;
public final class MediaLibrary {
 private MediaLibrary(){}
 public static boolean inUse(Model.Library library,String name){
 return library.surfaces.stream().anyMatch(s->"tv".equals(s.kind)&&s.playing&&name.equals(s.media));
 }
 public static void remove(Path directory,String name,Model.Library library)throws IOException{
 if(name==null||!name.matches("[a-zA-Z0-9_-]{1,100}\\.mp4"))throw new IOException("Выберите видео из библиотеки");
 if(inUse(library,name))throw new IOException("Сначала остановите все трансляции этого видео");
 Path root=directory.toAbsolutePath().normalize(),target=root.resolve(name).normalize();
 if(!root.equals(target.getParent())||!Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS))throw new IOException("Видео не найдено");
 Files.delete(target);
 }
}