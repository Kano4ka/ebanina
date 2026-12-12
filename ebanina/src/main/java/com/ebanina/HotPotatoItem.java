package com.ebanina;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Горячая картошка. Как только лежит у игрока в инвентаре, тикает 40 секунд, потом бабах.
 * Спасение: ПКМ по другому игроку, картошка улетает к нему с таймером 15 секунд.
 */
public class HotPotatoItem extends Item {
	private static final String KEY = "ExplodeAt";
	private static final int FUSE = 20 * 40;
	private static final int PASS_FUSE = 20 * 15;

	public HotPotatoItem(Settings settings) { super(settings); }

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity sp)) return;

		NbtCompound nbt = stack.getOrCreateNbt();
		long now = world.getTime();
		if (!nbt.contains(KEY)) nbt.putLong(KEY, now + FUSE);
		long left = nbt.getLong(KEY) - now;

		if (left > 0) {
			if (now % 20 == 0) {
				sp.sendMessage(Text.literal("Картошка: " + (left / 20 + 1) + " сек. Передай ПКМ по другу!")
						.formatted(left <= 100 ? Formatting.RED : Formatting.GOLD), true);
				if (left <= 100) {
					world.playSound(null, sp.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 1.5f);
				}
			}
			return;
		}

		String who = sp.getName().getString();
		world.createExplosion(null, sp.getX(), sp.getY(), sp.getZ(), 1.2f, World.ExplosionSourceType.NONE);
		sp.addVelocity(0, 1.0, 0);
		sp.velocityModified = true;
		stack.decrement(1);
		sp.getServer().getPlayerManager().broadcast(
				Text.literal("БАБАХ! " + who + " не успел передать картошку.").formatted(Formatting.RED), false);
	}

	@Override
	public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
		if (user.getWorld().isClient) return ActionResult.SUCCESS;
		if (!(entity instanceof ServerPlayerEntity target) || target == user) return ActionResult.PASS;

		ItemStack copy = stack.copy();
		copy.setCount(1);
		copy.getOrCreateNbt().putLong(KEY, user.getWorld().getTime() + PASS_FUSE);

		if (target.getInventory().insertStack(copy)) {
			stack.decrement(1);
			target.sendMessage(Text.literal(user.getName().getString() + " кинул в тебя горячую картошку!").formatted(Formatting.RED), true);
			user.sendMessage(Text.literal("Передал картошку. Беги.").formatted(Formatting.GREEN), true);
			return ActionResult.SUCCESS;
		}
		user.sendMessage(Text.literal("У него полный инвентарь, повезло ему.").formatted(Formatting.YELLOW), true);
		return ActionResult.FAIL;
	}
}
