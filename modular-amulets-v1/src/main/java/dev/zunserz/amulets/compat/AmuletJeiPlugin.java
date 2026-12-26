package dev.zunserz.amulets.compat;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import dev.zunserz.amulets.*;

// Loaded only by JEI's plugin discovery; common/server initialization does not reference JEI.
@JeiPlugin
public final class AmuletJeiPlugin implements IModPlugin{
 private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(ModularAmulets.ID,path);}
 private static Component tr(String path,Object... args){return Component.translatable("jei.modularamulets."+path,args);}
 public record Example(String name,String operation,ItemStack first,ItemStack second,ItemStack output,ItemStack extra){}
 public static final RecipeType<Example> TYPE=RecipeType.create(ModularAmulets.ID,"modular_assembly",Example.class);
 @Override public ResourceLocation getPluginUid(){return id("jei_plugin");}
 @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));}
 @Override public void registerRecipes(IRecipeRegistration r){
  List<Example> examples=new ArrayList<>();
  ItemStack pendant=new ItemStack(ModularAmulets.PENDANT.get());
  ItemStack ruby=new ItemStack(ModularAmulets.RUBY.get());
  for(var gem:ModularAmulets.GEMS){
   ItemStack s=new ItemStack(gem.item().get()),amulet=ModularAmulets.assembled(s);
   examples.add(new Example("assemble_"+gem.id(),"assemble",pendant.copy(),s.copy(),amulet.copy(),ItemStack.EMPTY));
   examples.add(new Example("extract_"+gem.id(),"extract",amulet.copy(),ItemStack.EMPTY,pendant.copy(),CrystalStacks.write(new ItemStack(ModularAmulets.CRYSTAL.get()),CrystalStacks.read(s))));
   examples.add(new Example("fuse_"+gem.id(),"fuse",ruby.copy(),s.copy(),CrystalStacks.fuse(ruby,s),ItemStack.EMPTY));
   List<Component> details=new ArrayList<>();
   details.add(tr("gem_chance",gem.chance()));details.add(tr("gem_press"));details.add(tr("gem_smelting"));
   var data=CrystalStacks.read(s);for(String key:data.keys())details.add(SpecialNames.label(key));
   r.addItemStackInfo(s,details.toArray(Component[]::new));
   Component depth=Component.translatable("ore.modularamulets."+gem.id());
   r.addItemStackInfo(new ItemStack(gem.shard().get()),tr("shard"),tr("shard_mining",depth));
   r.addItemStackInfo(new ItemStack(gem.oreItem().get()),tr("ore",depth));
  }
  ItemStack mix=ModularAmulets.exampleComposite();
  examples.add(new Example("assemble_composite","assemble",pendant.copy(),mix.copy(),ModularAmulets.assembled(mix),ItemStack.EMPTY));
  examples.add(new Example("fuse_composite","fuse",mix.copy(),new ItemStack(ModularAmulets.AMETHYST.get()),CrystalStacks.fuse(mix,new ItemStack(ModularAmulets.AMETHYST.get())),ItemStack.EMPTY));
  r.addRecipes(TYPE,examples);
  r.addItemStackInfo(pendant,tr("pendant"));
  r.addItemStackInfo(new ItemStack(ModularAmulets.BLANK_GEM.get()),tr("blank"));
  r.addItemStackInfo(new ItemStack(ModularAmulets.AMULET.get()),tr("amulet"),tr("dynamic"));
  r.addItemStackInfo(ModularAmulets.assembled(new ItemStack(ModularAmulets.AMETHYST.get())),tr("amulet"),tr("dynamic"));
  r.addItemStackInfo(new ItemStack(ModularAmulets.CRYSTAL.get()),tr("composite"),tr("dynamic"));
  r.addItemStackInfo(mix,tr("composite"),tr("dynamic"));
  r.addItemStackInfo(new ItemStack(ModularAmulets.GUIDE.get()),tr("guide"));
 }
 @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalysts(TYPE,ModularAmulets.PENDANT.get(),ModularAmulets.GUIDE.get());}
 private static final class Category implements IRecipeCategory<Example>{
  private final IDrawable bg,icon,slot;
  Category(IGuiHelper h){bg=h.createBlankDrawable(166,88);icon=h.createDrawableItemStack(new ItemStack(ModularAmulets.PENDANT.get()));slot=h.getSlotDrawable();}
  @Override public RecipeType<Example> getRecipeType(){return TYPE;}
  @Override public Component getTitle(){return tr("category");}
  @Override public IDrawable getBackground(){return bg;}
  @Override public IDrawable getIcon(){return icon;}
  @Override public ResourceLocation getRegistryName(Example e){return id("jei/"+e.name);}
  @Override public void setRecipe(IRecipeLayoutBuilder b,Example e,IFocusGroup focuses){
   b.addSlot(RecipeIngredientRole.INPUT,16,24).setBackground(slot,-1,-1).addItemStack(e.first);
   if(!e.second.isEmpty())b.addSlot(RecipeIngredientRole.INPUT,47,24).setBackground(slot,-1,-1).addItemStack(e.second);
   b.addSlot(RecipeIngredientRole.OUTPUT,113,24).setBackground(slot,-1,-1).addItemStack(e.output);
   if(!e.extra.isEmpty())b.addSlot(RecipeIngredientRole.OUTPUT,140,24).setBackground(slot,-1,-1).addItemStack(e.extra);
  }
  @Override public void draw(Example e,IRecipeSlotsView view,GuiGraphics g,double mx,double my){
   var font=Minecraft.getInstance().font;
   g.fill(1,1,165,86,0xffeee0c7);g.fill(1,1,165,17,0xff493652);
   g.drawCenteredString(font,tr(e.operation),83,5,0xfff8e9c9);
   if(!e.second.isEmpty())g.drawCenteredString(font,"+",39,29,0xff65526a);
   g.drawCenteredString(font,"→",87,29,0xff65526a);
   int y=49;for(var line:font.split(tr(e.operation+".hint"),156)){g.drawString(font,line,5,y,0xff4c3b4e,false);y+=10;if(y>80)break;}
  }
 }
}
