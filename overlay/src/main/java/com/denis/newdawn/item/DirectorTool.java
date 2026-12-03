package com.denis.newdawn.item;
import com.denis.newdawn.npc.*;
import com.denis.newdawn.entity.StoryNpc;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
public final class DirectorTool extends Item {
 private final String kind;
 public DirectorTool(Properties p,String kind){super(p);this.kind=kind;}
 public String kind(){return kind;}
 public void open(ServerPlayer p,StoryNpc n){if(!NpcNetwork.isAuthor(p))return;switch(kind){case "npc"->{if(n==null)NpcNetwork.library(p);else NpcNetwork.open(p,n);}case "dialog"->DirectorNetwork.library(p,n==null?"":n.characterId());case "save"->DirectorNetwork.checkpoints(p);}}
 @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c){if(kind.equals("npc")&&c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown()){if(c.getPlayer() instanceof ServerPlayer p)RouteRecorder.record(p,c.getClickedPos().relative(c.getClickedFace()));return InteractionResult.sidedSuccess(c.getLevel().isClientSide());}if(c.getPlayer() instanceof ServerPlayer p)open(p,null);return InteractionResult.sidedSuccess(c.getLevel().isClientSide());}
 @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){if(p instanceof ServerPlayer sp)open(sp,null);return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide());}
}