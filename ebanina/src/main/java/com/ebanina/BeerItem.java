package com.ebanina;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.Random;

/** Баночка пива: даёт случайный эффект, каждый раз новая лотерея. */
public class BeerItem extends Item {
	private static final Random RND = new Random();

	public BeerItem(Settings settings) { super(settings); }

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		ItemStack result = super.finishUsing(stack, world, user);
		if (!world.isClient) {
			String msg;
			switch (RND.nextInt(6)) {
				case 0 -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200)); msg = "Ик! Мир поплыл."; }
				case 1 -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 300, 2)); msg = "Ик! Я Флэш."; }
				case 2 -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 200, 4)); msg = "Ик! Я кузнечик."; }
				case 3 -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 400)); msg = "Ик! Я светлячок."; }
				case 4 -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 80)); msg = "Ик! Я лечу."; }
				default -> { user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 200, 2)); msg = "Ик! Ноги ватные."; }
			}
			if (user instanceof ServerPlayerEntity sp) sp.sendMessage(Text.literal(msg).formatted(Formatting.YELLOW), true);
		}
		return result;
	}

	@Override public UseAction getUseAction(ItemStack stack) { return UseAction.DRINK; }
	@Override public SoundEvent getDrinkSound() { return SoundEvents.ENTITY_GENERIC_DRINK; }
	@Override public SoundEvent getEatSound() { return SoundEvents.ENTITY_GENERIC_DRINK; }
}
