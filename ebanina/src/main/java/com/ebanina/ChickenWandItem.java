package com.ebanina;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Жезл Курятины: ПКМ по мобу превращает его в курицу, по игроку включает случайный прикол. */
public class ChickenWandItem extends Item {
	public ChickenWandItem(Settings settings) { super(settings); }

	@Override
	public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
		World w = user.getWorld();
		if (w.isClient) return ActionResult.SUCCESS;

		if (entity instanceof ChickenEntity) {
			user.sendMessage(Text.literal("Он и так курица.").formatted(Formatting.YELLOW), true);
			return ActionResult.FAIL;
		}

		if (entity instanceof ServerPlayerEntity target) {
			Prikols.randomPrank(target);
		} else if (entity instanceof MobEntity mob) {
			ChickenEntity c = EntityType.CHICKEN.create(w);
			if (c == null) return ActionResult.PASS;
			c.refreshPositionAndAngles(mob.getX(), mob.getY(), mob.getZ(), mob.getYaw(), 0);
			c.setCustomName(Text.literal(mob.getName().getString() + " (бывший)"));
			((ServerWorld) w).spawnParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.5, mob.getZ(), 15, 0.3, 0.3, 0.3, 0.05);
			mob.discard();
			w.spawnEntity(c);
		} else {
			return ActionResult.PASS;
		}

		w.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_CHICKEN_AMBIENT, SoundCategory.NEUTRAL, 1f, 1f);
		user.getItemCooldownManager().set(this, 40);
		return ActionResult.SUCCESS;
	}
}
