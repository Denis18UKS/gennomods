package dev.dawnvision;
import java.util.*;
public final class Model {
 public static class Point {public String id,name,dimension; public double x,y,z; public float yaw,pitch;}
 public static class Surface {public String id,name,dimension,kind,point="",media=""; public Geometry.Rect rect; public boolean playing=false,loop=false; public long start=0; public double offset=0;public float volume=.8f;public int radius=96;}
 public static class Group {public String id,name;public List<String> members=new ArrayList<>();}
 public static class Library {public List<Point> points=new ArrayList<>();public List<Surface> surfaces=new ArrayList<>();public List<Group> groups=new ArrayList<>();}
 public static class Request {public String action="",id="",name="",kind="",point="",media="",face="";public int[] a,b;public List<String> members=new ArrayList<>();public boolean loop=false;public float volume=.8f;public int radius=96;}
}