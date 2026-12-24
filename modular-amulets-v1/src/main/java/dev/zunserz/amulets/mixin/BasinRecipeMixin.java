package dev.zunserz.amulets.mixin;
import java.util.*;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import dev.zunserz.amulets.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=BasinRecipe.class,remap=false)
public abstract class BasinRecipeMixin {
 // Called on the simulation pass before Create consumes anything. The same
 // recipeOutputItems list is used again on the commit pass.
 @Redirect(method="apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
 at=@At(value="INVOKE",target="Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;acceptOutputs(Ljava/util/List;Ljava/util/List;Z)Z"),require=1)
 private static boolean modularamulets$dynamicResult(BasinBlockEntity basin,List<ItemStack> outputs,List<FluidStack> fluids,boolean simulate,
      BasinBlockEntity original,Recipe<?> recipe,boolean test){
  if(simulate&&recipe.getType()==AllRecipeTypes.COMPACTING.getType()&&recipe instanceof BasinRecipe br){
   var roll=br.getRollableResults();
   if(roll.size()==2){
    for(var gem:ModularAmulets.GEMS){
     if(!roll.get(0).getStack().is(gem.item().get())||!roll.get(1).getStack().is(gem.shard().get()))continue;
     ItemStack success=roll.get(0).getStack(),failure=roll.get(1).getStack();
     if(test){return basin.acceptOutputs(List.of(success),fluids,true)&&basin.acceptOutputs(List.of(failure.copyWithCount(3)),fluids,true);}
     boolean ok=basin.getLevel().random.nextFloat()<roll.get(0).getChance();
     outputs.clear();outputs.add(ok?success:failure.copyWithCount(1+basin.getLevel().random.nextInt(3)));break;
    }
   }
  }
  if(simulate&&recipe.getType()==AllRecipeTypes.COMPACTING.getType()&&
     recipe.getIngredients().size()==2&&outputs.size()==1&&outputs.get(0).is(ModularAmulets.CRYSTAL.get())){
   IItemHandler items=basin.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,basin.getBlockPos(),null);
   if(items==null)return false;
   int[] used=new int[items.getSlots()];List<ItemStack> selected=new ArrayList<>();
   // Match the exact slot ordering and extraction algorithm used by BasinRecipe.
   for(var ingredient:recipe.getIngredients()){
    for(int i=0;i<items.getSlots();i++){
     if(items.getStackInSlot(i).getCount()<=used[i])continue;
     ItemStack s=items.extractItem(i,1,true);
     if(!ingredient.test(s))continue;
     if(!CrystalStacks.isCrystal(s))return false;
     used[i]++;selected.add(s.copyWithCount(1));break;
    }
   }
   if(selected.size()!=2)return false;
   outputs.set(0,CrystalStacks.fuse(selected.get(0),selected.get(1)));
  }
  return basin.acceptOutputs(outputs,fluids,simulate);
 }
}
