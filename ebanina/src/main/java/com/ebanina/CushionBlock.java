package com.ebanina;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Подушка-пердушка: наступил, и она громко пукнула и подбросила тебя. */
public class CushionBlock extends Block {
	// высота 4/16: меньше нельзя, иначе onSteppedOn не сработает
	private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 4, 15);
	private static final Map<UUID, Long> LAST = new HashMap<>();

	public CushionBlock(Settings settings) { super(settings); }

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) { return SHAPE; }

	@Override
	public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
		if (world.isClient || !(entity instanceof LivingEntity)) return;
		long now = world.getTime();
		Long last = LAST.get(entity.getUuid());
		if (last != null && now - last < 60) return;
		if (LAST.size() > 200) LAST.clear();
		LAST.put(entity.getUuid(), now);

		world.playSound(null, pos, SoundEvents.ENTITY_PUFFER_FISH_BLOW_OUT, SoundCategory.BLOCKS, 1.2f, 0.5f);
		((ServerWorld) world).spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.05);
		entity.addVelocity(0, 0.7, 0);
		entity.velocityModified = true;
		if (entity instanceof ServerPlayerEntity sp) {
			sp.sendMessage(Text.literal("Пффффф...").formatted(Formatting.YELLOW), true);
		}
	}
}
