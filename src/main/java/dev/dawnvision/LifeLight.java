package dev.dawnvision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import java.util.List;
public final class LifeLight extends Block {
 public static final BooleanProperty LIT=BlockStateProperties.LIT;
 public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
 public static final IntegerProperty U=IntegerProperty.create("panel_u",0,2),V=IntegerProperty.create("panel_v",0,2);
 private static final ThreadLocal<Boolean> BATCH=ThreadLocal.withInitial(()->false);
 public LifeLight(Properties p){super(p.lightLevel(s->s.getValue(LIT)&&center(s)?15:0));registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(FACING,Direction.NORTH).setValue(U,1).setValue(V,1));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(LIT,FACING,U,V);}
 static boolean center(BlockState s){return s.getValue(U)==1&&s.getValue(V)==1;}
 static BlockPos at(BlockPos center,Direction face,int u,int v){return center.relative(face.getClockWise(),u-1).above(v-1);}
 static BlockPos centerOf(BlockPos p,BlockState s){return p.relative(s.getValue(FACING).getClockWise(),1-s.getValue(U)).above(1-s.getValue(V));}
 boolean part(BlockState s,Direction face,int u,int v){return s.is(this)&&s.getValue(FACING)==face&&s.getValue(U)==u&&s.getValue(V)==v;}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){
 Direction face=c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():c.getHorizontalDirection().getOpposite();
 BlockPos middle=c.getClickedPos();Level level=c.getLevel();
 for(int u=0;u<3;u++)for(int v=0;v<3;v++){
 BlockPos pos=at(middle,face,u,v);
 if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos)||!level.getBlockState(pos).canBeReplaced())return null;
 }
 return defaultBlockState().setValue(FACING,face);
 }
 @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
 super.setPlacedBy(level,pos,state,placer,stack);if(level.isClientSide)return;
 Direction face=state.getValue(FACING);boolean lit=scheduled(level,pos);
 BATCH.set(true);
 try{for(int u=0;u<3;u++)for(int v=0;v<3;v++)level.setBlock(at(pos,face,u,v),state.setValue(U,u).setValue(V,v).setValue(LIT,lit),3);}finally{BATCH.remove();}
 level.scheduleTick(pos,this,80+level.random.nextInt(81));
 }
 @Override protected void onPlace(BlockState s,Level level,BlockPos pos,BlockState old,boolean moving){
 super.onPlace(s,level,pos,old,moving);
 if(!level.isClientSide&&!old.is(this)&&center(s)&&!BATCH.get())level.scheduleTick(pos,this,20+level.random.nextInt(21));
 }
 static boolean scheduled(Level level,BlockPos center){
 long seed=LifeSchedule.seed(center.asLong(),0L,level.dimension().location().hashCode());
 return LifeSchedule.lit(level.getDayTime(),seed);
 }
 @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){
 if(!s.is(this)||!center(s))return;Direction face=s.getValue(FACING);boolean lit=scheduled(level,pos);
 for(int u=0;u<3;u++)for(int v=0;v<3;v++)if(!level.hasChunkAt(at(pos,face,u,v))){level.scheduleTick(pos,this,40);return;}
 for(int u=0;u<3;u++)for(int v=0;v<3;v++){
 BlockPos p=at(pos,face,u,v);if(!level.hasChunkAt(p))continue;BlockState q=level.getBlockState(p);
 if(part(q,face,u,v)&&q.getValue(LIT)!=lit)level.setBlock(p,q.setValue(LIT,lit),2);
 }
 level.scheduleTick(pos,this,40+random.nextInt(61));
 }
 @Override protected void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving){
 super.onRemove(s,level,pos,next,moving);if(level.isClientSide||next.is(this)||BATCH.get())return;
 Direction face=s.getValue(FACING);BlockPos mid=centerOf(pos,s);BATCH.set(true);
 try{for(int u=0;u<3;u++)for(int v=0;v<3;v++){BlockPos p=at(mid,face,u,v);if(p.equals(pos)||!level.hasChunkAt(p))continue;
 if(part(level.getBlockState(p),face,u,v))level.removeBlock(p,false);}}finally{BATCH.remove();}
 }
 @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){return List.of(new ItemStack(DawnVision.LIGHT_ITEM.get()));}
}