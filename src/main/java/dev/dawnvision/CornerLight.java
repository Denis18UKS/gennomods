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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
/** Compact, thin perpendicular 3x3 panels sharing an interior corner column. Legacy panels retain their original layout. */
public final class CornerLight extends Block {
 static final BooleanProperty LIT=BlockStateProperties.LIT,MIRROR=BooleanProperty.create("mirror"),COMPACT=BooleanProperty.create("compact");
 static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
 static final IntegerProperty PART=IntegerProperty.create("part",0,17);
 static final int ANCHOR=1;
 private static final ThreadLocal<Boolean> BATCH=ThreadLocal.withInitial(()->false);
 public CornerLight(Properties p){super(p.lightLevel(s->s.getValue(LIT)&&s.getValue(PART)==ANCHOR?15:0));registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(MIRROR,false).setValue(COMPACT,false).setValue(FACING,Direction.NORTH).setValue(PART,ANCHOR));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(LIT,MIRROR,FACING,PART,COMPACT);}
 static Direction side(Direction f,boolean mirror){return mirror?f.getCounterClockWise():f.getClockWise();}
 static BlockPos offset(Direction f,boolean mirror,int i,boolean compact){
 var cell=CornerGeometry.cell(i,compact);
 return BlockPos.ZERO.above(cell.v()).relative(side(f,mirror),cell.u()).relative(f,cell.w());
 }
 static BlockPos at(BlockPos anchor,Direction f,boolean m,int i,boolean compact){return anchor.offset(offset(f,m,i,compact));}
 static BlockPos anchor(BlockPos p,BlockState s){BlockPos off=offset(s.getValue(FACING),s.getValue(MIRROR),s.getValue(PART),s.getValue(COMPACT));return p.offset(-off.getX(),-off.getY(),-off.getZ());}
 boolean part(BlockState s,Direction f,boolean m,int i,boolean compact){return s.is(this)&&s.getValue(FACING)==f&&s.getValue(MIRROR)==m&&s.getValue(PART)==i&&s.getValue(COMPACT)==compact;}
 static VoxelShape slab(Direction face){return switch(face){
 case NORTH->Block.box(0,0,0,16,16,2);
 case SOUTH->Block.box(0,0,14,16,16,16);
 case WEST->Block.box(0,0,0,2,16,16);
 case EAST->Block.box(14,0,0,16,16,16);
 default->Shapes.block();};}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext ctx){
 if(!s.getValue(COMPACT))return Shapes.block();
 Direction f=s.getValue(FACING),a=f.getOpposite(),b=side(f,s.getValue(MIRROR)).getOpposite();int i=s.getValue(PART);
 if(CornerGeometry.shared(i))return Shapes.or(slab(a),slab(b));
 return slab(i<9?a:b);
 }
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){
 Direction f=c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():c.getHorizontalDirection().getOpposite();
 boolean m=c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown();
 BlockPos a=c.getClickedPos();Level level=c.getLevel();
 for(int i=0;i<18;i++){if(!CornerGeometry.used(i,true))continue;BlockPos p=at(a,f,m,i,true);if(level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)||!level.hasChunkAt(p)||!level.getBlockState(p).canBeReplaced())return null;}
 return defaultBlockState().setValue(FACING,f).setValue(MIRROR,m).setValue(COMPACT,true);
 }
 @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
 super.setPlacedBy(level,pos,state,placer,stack);if(level.isClientSide)return;
 Direction f=state.getValue(FACING);boolean m=state.getValue(MIRROR),compact=state.getValue(COMPACT),lit=LifeLight.scheduled(level,pos);
 BATCH.set(true);
 try{for(int i=0;i<18;i++)if(CornerGeometry.used(i,compact))level.setBlock(at(pos,f,m,i,compact),state.setValue(PART,i).setValue(LIT,lit),3);}finally{BATCH.remove();}
 level.scheduleTick(pos,this,80+level.random.nextInt(81));
 }
 @Override protected void onPlace(BlockState s,Level level,BlockPos pos,BlockState old,boolean moving){
 super.onPlace(s,level,pos,old,moving);if(!level.isClientSide&&!old.is(this)&&s.getValue(PART)==ANCHOR&&!BATCH.get())level.scheduleTick(pos,this,20+level.random.nextInt(21));
 }
 @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){
 if(!s.is(this)||s.getValue(PART)!=ANCHOR)return;Direction f=s.getValue(FACING);boolean m=s.getValue(MIRROR),compact=s.getValue(COMPACT),lit=LifeLight.scheduled(level,pos);
 for(int i=0;i<18;i++)if(CornerGeometry.used(i,compact)&&!level.hasChunkAt(at(pos,f,m,i,compact))){level.scheduleTick(pos,this,40);return;}
 for(int i=0;i<18;i++){if(!CornerGeometry.used(i,compact))continue;BlockPos p=at(pos,f,m,i,compact);BlockState q=level.getBlockState(p);if(part(q,f,m,i,compact)&&q.getValue(LIT)!=lit)level.setBlock(p,q.setValue(LIT,lit),2);}
 level.scheduleTick(pos,this,40+random.nextInt(61));
 }
 @Override protected void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving){
 super.onRemove(s,level,pos,next,moving);if(level.isClientSide||next.is(this)||BATCH.get())return;Direction f=s.getValue(FACING);boolean m=s.getValue(MIRROR),compact=s.getValue(COMPACT);BlockPos a=anchor(pos,s);
 BATCH.set(true);
 try{for(int i=0;i<18;i++){if(!CornerGeometry.used(i,compact))continue;BlockPos p=at(a,f,m,i,compact);if(!p.equals(pos)&&level.hasChunkAt(p)&&part(level.getBlockState(p),f,m,i,compact))level.removeBlock(p,false);}}finally{BATCH.remove();}
 }
 @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){return List.of(new ItemStack(DawnVision.CORNER_ITEM.get()));}
}