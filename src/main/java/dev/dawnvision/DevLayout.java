package dev.dawnvision;
/** Dedicated rows for list controls and footer; coordinates use GUI-scaled pixels. */
public final class DevLayout {
 private DevLayout(){}
 public static final int ROW=22,BUTTON=20;
 public static int rows(int first,int footer,int max){return Math.max(0,Math.min(max,(footer-first)/ROW));}
 public static int clampPage(int page,int size,int rows){return rows<=0?0:Math.max(0,Math.min(page,Math.max(0,(size-1)/rows)));}
 public static int pageCount(int size,int rows){return rows<=0?1:Math.max(1,(size+rows-1)/rows);}
}