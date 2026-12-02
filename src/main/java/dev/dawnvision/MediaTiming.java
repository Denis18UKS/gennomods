package dev.dawnvision;
public final class MediaTiming {
 private MediaTiming(){}
 // A freshly started broadcast must begin at frame zero even with ordinary client/network delays.
 // Joining a broadcast in progress still seeks to the shared timeline.
 public static double startOffset(double offset,long start,long now){
 double elapsed=Math.max(0,(now-start)/1000.0);
 return Math.max(0,offset)+(elapsed<=3?0:elapsed);
 }
}