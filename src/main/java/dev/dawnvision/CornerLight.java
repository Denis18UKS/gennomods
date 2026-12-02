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
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams;
import java.util.List;
/** Two perpendicular 3x3 wings, one empty corner column for the building's pillar. */
public final class CornerLight extends Block {
 static final BooleanProperty LIT=BlockStateProperties.LIT,MIRROR=BooleanProperty.create("mirror");
 static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
 static final IntegerProperty PART=IntegerProperty.create("part",0,17);
 static final int ANCHOR=1;
 private static final ThreadLocal<Boolean> BATCH=ThreadLocal.withInitial(()->false);
 public CornerLight(Properties p){super(p.lightLevel(s->s.getValue(LIT)?15:0));registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(MIRROR,false).setValue(FACING,Direction.NORTH).setValue(PART,ANCHOR));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(LIT,MIRROR,FACING,PART);}
 static Direction side(Direction f,boolean mirror){return mirror?f.getCounterClockWise():f.getClockWise();}
 static BlockPos offset(Direction f,boolean mirror,int i){
 Direction d=side(f,mirror);int u=(i%9)/3,v=i%3-1;
 BlockPos p=BlockPos.ZERO.above(v);
 return i<9?p.relative(d,u):p.relative(d.getOpposite()).relative(f,u+1);
 }
 static BlockPos at(BlockPos anchor,Direction f,boolean m,int i){return anchor.offset(offset(f,m,i));}
 static BlockPos anchor(BlockPos p,BlockState s){BlockPos off=offset(s.getValue(FACING),s.getValue(MIRROR),s.getValue(PART));return p.offset(-off.getX(),-off.getY(),-off.getZ());}
 boolean part(BlockState s,Direction f,boolean m,int i){return s.is(this)&&s.getValue(FACING)==f&&s.getValue(MIRROR)==m&&s.getValue(PART)==i;}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){
 Direction f=c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():c.getHorizontalDirection().getOpposite();
 boolean m=c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown();
 BlockPos a=c.getClickedPos();Level level=c.getLevel();
 for(int i=0;i<18;i++){BlockPos p=at(a,f,m,i);if(level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)||!level.hasChunkAt(p)||!level.getBlockState(p).canBeReplaced())return null;}
 return defaultBlockState().setValue(FACING,f).setValue(MIRROR,m);
 }
 @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
 super.setPlacedBy(level,pos,state,placer,stack);if(level.isClientSide)return;
 Direction f=state.getValue(FACING);boolean m=state.getValue(MIRROR),lit=LifeLight.scheduled(level,pos);
 BATCH.set(true);
 try{for(int i=0;i<18;i++)level.setBlock(at(pos,f,m,i),state.setValue(PART,i).setValue(LIT,lit),3);}finally{BATCH.remove();}
 level.scheduleTick(pos,this,40+level.random.nextInt(61));
 }
 @Override protected void onPlace(BlockState s,Level level,BlockPos pos,BlockState old,boolean moving){
 super.onPlace(s,level,pos,old,moving);if(!level.isClientSide&&!old.is(this)&&s.getValue(PART)==ANCHOR&&!BATCH.get())level.scheduleTick(pos,this,20+level.random.nextInt(21));
 }
 @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){
 if(!s.is(this)||s.getValue(PART)!=ANCHOR)return;Direction f=s.getValue(FACING);boolean m=s.getValue(MIRROR),lit=LifeLight.scheduled(level,pos);
 for(int i=0;i<18;i++)if(!level.hasChunkAt(at(pos,f,m,i))){level.scheduleTick(pos,this,40);return;}
 for(int i=0;i<18;i++){BlockPos p=at(pos,f,m,i);BlockState q=level.getBlockState(p);if(part(q,f,m,i)&&q.getValue(LIT)!=lit)level.setBlock(p,q.setValue(LIT,lit),3);}
 level.scheduleTick(pos,this,40+random.nextInt(61));
 }
 @Override protected void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving){
 super.onRemove(s,level,pos,next,moving);if(level.isClientSide||next.is(this)||BATCH.get())return;Direction f=s.getValue(FACING);boolean m=s.getValue(MIRROR);BlockPos a=anchor(pos,s);
 BATCH.set(true);
 try{for(int i=0;i<18;i++){BlockPos p=at(a,f,m,i);if(!p.equals(pos)&&level.hasChunkAt(p)&&part(level.getBlockState(p),f,m,i))level.removeBlock(p,false);}}finally{BATCH.remove();}
 }
 @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){return List.of(new ItemStack(DawnVision.CORNER_ITEM.get()));}
}