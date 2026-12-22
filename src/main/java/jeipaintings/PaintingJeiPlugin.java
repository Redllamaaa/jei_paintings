package jeipaintings;

import java.util.List;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

public class PaintingJeiPlugin implements IModPlugin {
	static final Identifier UID = Identifier.fromNamespaceAndPath("jeipaintings", "main");
	static final IRecipeType<Holder<PaintingVariant>> TYPE =
		IRecipeType.create("jeipaintings", "painting", (Class<Holder<PaintingVariant>>) (Class<?>) Holder.class);

	@Override
	public Identifier getPluginUid() { return UID; }

	@Override
	public void registerItemSubtypes(ISubtypeRegistration reg) {
		reg.registerFromDataComponentTypes(Items.PAINTING, DataComponents.PAINTING_VARIANT);
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration reg) {
		reg.addRecipeCategories(new Category(reg.getJeiHelpers().getGuiHelper()
			.createDrawableItemStack(new ItemStack(Items.PAINTING))));
	}

	@Override
	public void registerRecipes(IRecipeRegistration reg) {
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		var variants = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT)
			.listElements().map(h -> (Holder<PaintingVariant>) h).toList();
		reg.addRecipes(TYPE, variants);
	}

	static ItemStack stackOf(Holder<PaintingVariant> v) {
		ItemStack s = new ItemStack(Items.PAINTING);
		s.set(DataComponents.PAINTING_VARIANT, v);
		return s;
	}

	record Category(IDrawable icon) implements IRecipeCategory<Holder<PaintingVariant>> {
		// art is fitted into a BOX_W x BOX_H area starting at TOP, with the size label under it
		static final int W = 150, TOP = 24, BOX_W = 120, BOX_H = 72, H = TOP + BOX_H + 13;

		public IRecipeType<Holder<PaintingVariant>> getRecipeType() { return TYPE; }
		public Component getTitle() { return Component.translatable("jeipaintings.category"); }
		public int getWidth() { return W; }
		public int getHeight() { return H; }
		public @Nullable IDrawable getIcon() { return icon; }

		@Override
		public void setRecipe(IRecipeLayoutBuilder b, Holder<PaintingVariant> v, IFocusGroup f) {
			b.addSlot(RecipeIngredientRole.OUTPUT, W - 20, 2).setStandardSlotBackground().add(VanillaTypes.ITEM_STACK, stackOf(v));
			// right-clicking the plain "Random variant" painting (JEI "uses") lists every variant
			b.addInvisibleIngredients(RecipeIngredientRole.INPUT).add(VanillaTypes.ITEM_STACK, new ItemStack(Items.PAINTING));
		}

		@Override
		public void draw(Holder<PaintingVariant> h, IRecipeSlotsView views, GuiGraphicsExtractor g, double mx, double my) {
			PaintingVariant v = h.value();
			// scale to fit, keeping the aspect ratio; centered in the art area
			float s = Math.min((float) BOX_W / v.width(), (float) BOX_H / v.height());
			int w = Math.round(v.width() * s), ht = Math.round(v.height() * s);
			int x = (W - w) / 2, y = TOP + (BOX_H - ht) / 2;
			Identifier a = v.assetId();
			g.blit(a.withPath(p -> "textures/painting/" + p + ".png"), x, y, x + w, y + ht, 0f, 1f, 0f, 1f);
			var font = Minecraft.getInstance().font;
			g.text(font, v.title().orElse(Component.literal(a.toString())), 2, 2, 0xFF404040, false);
			// getString drops the light gray style vanilla puts on authors, which is hard to read here
			v.author().ifPresent(author -> g.text(font, author.getString(), 2, 12, 0xFF404040, false));
			g.text(font, Component.literal(v.width() + "x" + v.height()), (W - font.width(v.width() + "x" + v.height())) / 2, H - 9, 0xFF606060, false);
		}
	}
}
