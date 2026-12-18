package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.Watcher;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.multiplayer.MultiPlayerGameMode", remap = false)
public abstract class GameModeMixin {
    @Inject(method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
        at = @At("HEAD"), remap = false, require = 1)
    private void flashbackhighlights$placing(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<?> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack != null && stack.getItem() instanceof BlockItem) Watcher.onBlockPlaced();
    }
}
