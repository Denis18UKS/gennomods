package dev.dawnvision;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
public final class LifeLight extends Block {
 public static final BooleanProperty LIT=BlockStateProperties.LIT;
 public LifeLight(Properties p){super(p.lightLevel(s->s.getValue(LIT)?15:0));registerDefaultState(stateDefinition.any().setValue(LIT,false));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(LIT);}
 @Override protected void onPlace(BlockState s,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(s,level,pos,old,moving);if(!level.isClientSide&&!old.is(this))level.scheduleTick(pos,this,20+level.random.nextInt(2400));}
 @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){if(!s.is(this))return;boolean lit=random.nextDouble()<Geometry.lightChance(level.getDayTime());if(s.getValue(LIT)!=lit)level.setBlock(pos,s.setValue(LIT,lit),3);level.scheduleTick(pos,this,600+random.nextInt(3000));}
}