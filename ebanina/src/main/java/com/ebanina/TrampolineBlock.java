package com.ebanina;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Батут: как слизь, только отскок сильнее и с каждым разом выше (до предела). Шифт = не отскакивать. */
public class TrampolineBlock extends Block {
	public TrampolineBlock(Settings settings) { super(settings); }

	@Override
	public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
		if (entity.bypassesLandingEffects()) {
			super.onLandedUpon(world, state, pos, entity, fallDistance);
		} else {
			entity.handleFallDamage(fallDistance, 0.0f, world.getDamageSources().fall());
		}
	}

	@Override
	public void onEntityLand(BlockView world, Entity entity) {
		if (entity.bypassesLandingEffects()) {
			super.onEntityLand(world, entity);
			return;
		}
		Vec3d v = entity.getVelocity();
		if (v.y < 0.0) {
			double k = entity instanceof LivingEntity ? 1.0 : 0.8;
			entity.setVelocity(v.x, Math.min(-v.y * 1.35 * k, 2.2), v.z);
		}
	}
}
