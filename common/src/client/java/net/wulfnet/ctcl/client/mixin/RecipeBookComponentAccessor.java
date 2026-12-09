package net.wulfnet.ctcl.client.mixin;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Whether the window is too narrow to show the recipe book beside the GUI, so it's drawn over it. The screen kept its
 * own copy of this flag up to 26.3 and dropped it in 26.4; the recipe book's own field exists on every version in the band.
 */
@Mixin(RecipeBookComponent.class)
public interface RecipeBookComponentAccessor {
	@Accessor("widthTooNarrow")
	boolean ctcl$isWidthTooNarrow();
}
