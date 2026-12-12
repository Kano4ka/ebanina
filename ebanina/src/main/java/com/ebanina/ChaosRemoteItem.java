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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Пульт Хаоса: ПКМ, и случайный другой игрок получает случайный прикол. Кулдаун 45 сек. */
public class ChaosRemoteItem extends Item {
	private static final Random RND = new Random();

	public ChaosRemoteItem(Settings settings) { super(settings); }

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (world.isClient) return TypedActionResult.success(stack);

		ServerPlayerEntity me = (ServerPlayerEntity) user;
		List<ServerPlayerEntity> others = new ArrayList<>();
		for (ServerPlayerEntity o : ((ServerWorld) world).getPlayers()) {
			if (o != me && !o.isSpectator()) others.add(o);
		}
		ServerPlayerEntity target = others.isEmpty() ? me : others.get(RND.nextInt(others.size()));

		world.playSound(null, me.getBlockPos(), SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 1f, 1.4f);
		me.sendMessage(Text.literal("Жмёшь кнопку... жертва: " + target.getName().getString()).formatted(Formatting.RED), true);
		Prikols.randomPrank(target);
		user.getItemCooldownManager().set(this, 20 * 45);
		return TypedActionResult.success(stack);
	}
}
