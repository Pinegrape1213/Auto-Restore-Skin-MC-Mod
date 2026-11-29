package net.pinegrape1213.ars.client.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import net.pinegrape1213.ars.client.gui.common.ArsEditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @WrapOperation(
            method = "extractWidgetRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
            )
    )
    private void ars$renderBackground(
            GuiGraphicsExtractor graphics,
            RenderPipeline renderPipeline,
            Identifier location,
            int x,
            int y,
            int width,
            int height,
            Operation<Void> original
    ) {
        if ((Object) this instanceof ArsEditBox) {
            graphics.fill(x, y, x + width, y + height, 0xAA000000);
            graphics.outline(x, y, width, height, 0xFFFFFFFF);
            return;
        }

        original.call(graphics, renderPipeline, location, x, y, width, height);
    }
}
