package net.wulfnet.ctcl.client.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A widget's {@code visible} field. It's public up to 26.3 and protected from 26.4, which adds {@code isVisible} and
 * {@code setVisible} instead, so no plain call works on every version in the band, and a 26.1-built jar's direct field
 * access would fail with {@code IllegalAccessError} on 26.4. The accessor is the same bytecode on every version.
 */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("visible")
	boolean ctcl$isVisible();

	@Accessor("visible")
	void ctcl$setVisible(boolean visible);
}
