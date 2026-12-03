package dev.dawnvision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

/** Rigid multiblock insignia. Local u runs left to right as seen from the front. */
public final class SigPanel extends Block {
 public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
 public static final IntegerProperty U=IntegerProperty.create("panel_u",0,10),V=IntegerProperty.create("panel_v",0,5);
 private final int width,height;
 private final boolean standing;
 private static final ThreadLocal<Boolean> BATCH=ThreadLocal.withInitial(()->false);
 public SigPanel(Properties p,int w,int h,boolean standing){
  super(p);this.width=w;this.height=h;this.standing=standing;
  registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(U,w/2).setValue(V,0));
 }
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,U,V);}
 static BlockPos at(BlockPos anchor,Direction face,int u,int v,int width){return anchor.relative(face.getCounterClockWise(),u-width/2).above(v);}
 BlockPos anchor(BlockPos p,BlockState s){return p.relative(s.getValue(FACING).getCounterClockWise(),width/2-s.getValue(U)).below(s.getValue(V));}
 boolean part(BlockState s,Direction face,int u,int v){return s.is(this)&&s.getValue(FACING)==face&&s.getValue(U)==u&&s.getValue(V)==v;}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){
  Direction face=(!standing&&c.getClickedFace().getAxis().isHorizontal())?c.getClickedFace():c.getHorizontalDirection().getOpposite();
  Level level=c.getLevel();BlockPos pos=c.getClickedPos();
  for(int u=0;u<width;u++)for(int v=0;v<height;v++){
   BlockPos p=at(pos,face,u,v,width);
   if(level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)||!level.hasChunkAt(p)||!level.getBlockState(p).canBeReplaced())return null;
   if(c.getPlayer()!=null&&!level.mayInteract(c.getPlayer(),p))return null;
  }
  return defaultBlockState().setValue(FACING,face);
 }
 @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
  super.setPlacedBy(level,pos,state,placer,stack);if(level.isClientSide)return;
  Direction face=state.getValue(FACING);
  BATCH.set(true);
  try{
   for(int u=0;u<width;u++)for(int v=0;v<height;v++){
    BlockPos p=at(pos,face,u,v,width);
    level.setBlock(p,state.setValue(U,u).setValue(V,v),3);
    level.scheduleTick(p,this,100+level.random.nextInt(40));
   }
  }finally{BATCH.remove();}
 }
 @Override protected void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving){
  super.onRemove(s,level,pos,next,moving);if(level.isClientSide||next.is(this)||BATCH.get())return;
  Direction face=s.getValue(FACING);BlockPos a=anchor(pos,s);
  BATCH.set(true);
  try{for(int u=0;u<width;u++)for(int v=0;v<height;v++){
   BlockPos p=at(a,face,u,v,width);
   if(!p.equals(pos)&&level.hasChunkAt(p)&&part(level.getBlockState(p),face,u,v))level.removeBlock(p,false);
  }}finally{BATCH.remove();}
 }
 @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){
  if(!s.is(this))return;
  BlockPos a=anchor(pos,s);Direction f=s.getValue(FACING);
  // Repair orphaned parts after neighbouring chunks load; never force-load chunks.
  if(level.hasChunkAt(a)&&!part(level.getBlockState(a),f,width/2,0)){level.removeBlock(pos,false);return;}
  if(s.getValue(U)==width/2&&s.getValue(V)==0){
   for(int u=0;u<width;u++)for(int v=0;v<height;v++){
    BlockPos p=at(a,f,u,v,width);
    if(level.hasChunkAt(p)&&!part(level.getBlockState(p),f,u,v)){level.removeBlock(pos,false);return;}
   }
  }
  level.scheduleTick(pos,this,120+random.nextInt(80));
 }
 @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext ctx){
  Direction f=s.getValue(FACING);
  if(!standing)return CornerLight.slab(f.getOpposite());
  VoxelShape pole=switch(f){
   case NORTH->Block.box(13,0,7,15,16,9);
   case EAST->Block.box(7,0,13,9,16,15);
   case SOUTH->Block.box(1,0,7,3,16,9);
   case WEST->Block.box(7,0,1,9,16,3);
   default->Shapes.block();
  };
  if(s.getValue(V)==0)return Shapes.or(pole,Block.box(4,0,4,12,2,12));
  return Shapes.or(pole,f.getAxis()==Direction.Axis.Z?Block.box(1,2,7,13,15,9):Block.box(7,2,1,9,15,13));
 }
}
