package com.denis.newdawn.npc;
import net.minecraft.core.BlockPos;
public record RoutePoint(int x,int y,int z,int waitTicks,double speed,String animation,int animationTicks){
 public static RoutePoint at(BlockPos p){return new RoutePoint(p.getX(),p.getY(),p.getZ(),20,1,"",0);}
 public BlockPos pos(){return new BlockPos(x,y,z);}
 public void validate(){if(Math.abs((long)x)>30000000||Math.abs((long)z)>30000000||y< -2048||y>2048||waitTicks<0||waitTicks>72000||!Double.isFinite(speed)||speed<.1||speed>3||animation==null||!animation.matches("[a-zA-Z0-9_.:-]{0,128}")||animationTicks<0||animationTicks>72000||(!animation.isEmpty()&&animationTicks<1))throw new IllegalArgumentException("Некорректная точка маршрута");}
}