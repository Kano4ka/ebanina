package com.ebanina;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Апгрейдер: ткни блок шмоткой в руке (инструмент / оружие / броня).
 * Стоит уровни опыта, чем выше +N, тем дороже и меньше шанс.
 * Успех = случайное зачарование +1 (можно выше максимума и даже конфликтующие).
 * Фейл = взрыв без разрушений, откат апгрейда или шмотка превращается в гнилое мясо.
 * На +5 шмотка становится неразрушимой.
 */
public class UpgraderBlock extends Block {
	private static final String KEY = "EbaninaUpgrade";
	private static final Random RND = new Random();

	public UpgraderBlock(Settings settings) { super(settings); }

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;

		ServerPlayerEntity sp = (ServerPlayerEntity) player;
		ItemStack stack = player.getMainHandStack();

		if (stack.isEmpty() || !stack.getItem().isDamageable()) {
			sp.sendMessage(Text.literal("Возьми в руку инструмент, оружие или броню, дубина.").formatted(Formatting.RED), true);
			return ActionResult.CONSUME;
		}

		NbtCompound nbt = stack.getOrCreateNbt();
		int lvl = nbt.getInt(KEY);
		int cost = Math.min(30, 3 + lvl * 2);

		if (!player.isCreative() && player.experienceLevel < cost) {
			sp.sendMessage(Text.literal("Нужно " + cost + " ур. опыта. Иди качайся.").formatted(Formatting.RED), true);
			return ActionResult.CONSUME;
		}
		if (!player.isCreative()) player.addExperienceLevels(-cost);

		double chance = Math.max(0.2, 0.95 - lvl * 0.1);
		String itemName = stack.getItem().getName(stack).getString();
		String who = player.getName().getString();

		if (RND.nextDouble() < chance) {
			success(world, pos, sp, stack, nbt, lvl, itemName, who);
		} else {
			fail(world, pos, sp, stack, nbt, lvl, itemName, who);
		}
		return ActionResult.CONSUME;
	}

	private void success(World world, BlockPos pos, ServerPlayerEntity sp, ItemStack stack, NbtCompound nbt, int lvl, String itemName, String who) {
		List<Enchantment> pool = new ArrayList<>();
		for (Enchantment e : Registries.ENCHANTMENT) {
			if (e.isAcceptableItem(stack) && !e.isCursed()) pool.add(e);
		}
		String enchName = "ничего";
		if (!pool.isEmpty()) {
			Enchantment e = pool.get(RND.nextInt(pool.size()));
			Map<Enchantment, Integer> map = EnchantmentHelper.get(stack);
			map.put(e, map.getOrDefault(e, 0) + 1);
			EnchantmentHelper.set(map, stack);
			enchName = Text.translatable(e.getTranslationKey()).getString();
		}

		int n = lvl + 1;
		nbt.putInt(KEY, n);
		if (n >= 5) nbt.putBoolean("Unbreakable", true);
		stack.setCustomName(Text.empty().append(stack.getItem().getName(stack)).append(" +" + n)
				.styled(s -> s.withItalic(false).withColor(Formatting.GOLD)));

		play(world, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, 1f);
		sp.sendMessage(Text.literal("Успех! +" + n + ", бонус: " + enchName).formatted(Formatting.GREEN), true);
		if (n >= 5) {
			broadcast(sp, "★ " + who + " прокачал " + itemName + " до +" + n + ". Зверь!", Formatting.GOLD);
		}
	}

	private void fail(World world, BlockPos pos, ServerPlayerEntity sp, ItemStack stack, NbtCompound nbt, int lvl, String itemName, String who) {
		float r = RND.nextFloat();
		if (r < 0.15f) {
			sp.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.ROTTEN_FLESH));
			play(world, pos, SoundEvents.ENTITY_ZOMBIE_AMBIENT, 0.8f);
			broadcast(sp, who + " слил " + itemName + " в гнилое мясо. F.", Formatting.RED);
		} else if (r < 0.55f) {
			world.createExplosion(null, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 2.0f, World.ExplosionSourceType.NONE);
			sp.sendMessage(Text.literal("БАБАХ! Апгрейдер не выдержал.").formatted(Formatting.RED), true);
		} else if (lvl > 0) {
			nbt.putInt(KEY, lvl - 1);
			if (lvl - 1 < 5) nbt.remove("Unbreakable");
			play(world, pos, SoundEvents.BLOCK_ANVIL_BREAK, 1f);
			sp.sendMessage(Text.literal("Фейл, апгрейд откатился до +" + (lvl - 1)).formatted(Formatting.RED), true);
		} else {
			play(world, pos, SoundEvents.BLOCK_ANVIL_LAND, 1f);
			sp.sendMessage(Text.literal("Не вышло, но хоть ничего не потерял.").formatted(Formatting.YELLOW), true);
		}
	}

	private static void play(World w, BlockPos p, SoundEvent s, float pitch) {
		w.playSound(null, p, s, SoundCategory.BLOCKS, 1f, pitch);
	}

	private static void broadcast(ServerPlayerEntity sp, String msg, Formatting f) {
		sp.getServer().getPlayerManager().broadcast(Text.literal(msg).formatted(f), false);
	}
}
