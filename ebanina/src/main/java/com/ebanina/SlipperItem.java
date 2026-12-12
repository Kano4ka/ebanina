package com.ebanina;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/** Тапок: бьёшь кого-нибудь, и он улетает в небо. */
public class SlipperItem extends Item {
	public SlipperItem(Settings settings) { super(settings); }

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		target.addVelocity(0, 1.8, 0);
		target.velocityModified = true;
		target.getWorld().playSound(null, target.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1f, 0.5f);
		return true;
	}
}
