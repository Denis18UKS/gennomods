package dev.dawnvision;
/** Local coordinates: u along first wall, v vertical, w along second wall.
 * Two 3x3 faces share the three cells of the corner column.
 */
public final class CornerGeometry {
 private CornerGeometry(){}
 public record Cell(int u,int v,int w){}
 public static boolean used(int part,boolean compact){return part>=0&&part<18&&(!compact||part<9||part>=12);}
 public static Cell cell(int part,boolean compact){
 int u=(part%9)/3,v=part%3-1;
 return part<9?new Cell(u,v,0):compact?new Cell(0,v,u):new Cell(-1,v,u+1);
 }
 public static boolean shared(int part){return part>=0&&part<3;}
}