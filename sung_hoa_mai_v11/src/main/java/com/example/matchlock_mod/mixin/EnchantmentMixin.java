package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    @Inject(method = "isAcceptableItem", at = @At("HEAD"), cancellable = true)
    private void matchlock$allowMusketEnchants(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof MatchlockMod.MatchlockMusketItem) {
            Enchantment self = (Enchantment) (Object) this;
            if (self == Enchantments.POWER
                    || self == Enchantments.QUICK_CHARGE
                    || self == Enchantments.PIERCING) {
                cir.setReturnValue(true);
            }
        }
    }
}
