package com.ebanina;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Жезл Обмена: меняет тебя местами с ближайшим игроком. */
public class SwapWandItem extends Item {
	public SwapWandItem(Settings settings) { super(settings); }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (world.isClient) return TypedActionResult.success(stack);

		ServerPlayerEntity me = (ServerPlayerEntity) user;
		ServerPlayerEntity target = null;
		double best = Double.MAX_VALUE;
		for (ServerPlayerEntity o : ((ServerWorld) world).getPlayers()) {
			if (o == me || o.isSpectator()) continue;
			double d = o.squaredDistanceTo(me);
			if (d < best) { best = d; target = o; }
		}
		if (target == null) {
			me.sendMessage(Text.literal("Не с кем меняться. У тебя нет друзей.").formatted(Formatting.RED), true);
			return TypedActionResult.fail(stack);
		}

		double mx = me.getX(), my = me.getY(), mz = me.getZ();
		me.requestTeleport(target.getX(), target.getY(), target.getZ());
		target.requestTeleport(mx, my, mz);

		world.playSound(null, me.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 1f);
		world.playSound(null, target.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 1f);
		me.sendMessage(Text.literal("Ты поменялся с " + target.getName().getString()).formatted(Formatting.LIGHT_PURPLE), true);
		target.sendMessage(Text.literal(me.getName().getString() + " поменялся с тобой местами!").formatted(Formatting.LIGHT_PURPLE), true);

		user.getItemCooldownManager().set(this, 20 * 20);
		return TypedActionResult.success(stack);
	}
}
