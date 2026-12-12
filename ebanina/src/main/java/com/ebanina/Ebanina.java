package com.ebanina;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Material;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class Ebanina implements ModInitializer {
	public static final String MODID = "ebanina";

	public static Block UPGRADER, CUSHION, TRAMPOLINE;
	public static Item SWAP_WAND, BEER, SLIPPER, CHAOS_REMOTE, HOT_POTATO, CHICKEN_WAND;

	public static Identifier id(String path) { return new Identifier(MODID, path); }

	private static Block regBlock(String name, Block b) {
		Registry.register(Registries.BLOCK, id(name), b);
		Registry.register(Registries.ITEM, id(name), new BlockItem(b, new Item.Settings()));
		return b;
	}

	private static Item regItem(String name, Item i) {
		return Registry.register(Registries.ITEM, id(name), i);
	}

	@Override
	public void onInitialize() {
		UPGRADER = regBlock("upgrader", new UpgraderBlock(
				AbstractBlock.Settings.of(Material.METAL).strength(3.5f).sounds(BlockSoundGroup.ANVIL)));
		CUSHION = regBlock("cushion", new CushionBlock(
				AbstractBlock.Settings.of(Material.WOOL).strength(0.4f).sounds(BlockSoundGroup.WOOL).nonOpaque()));
		TRAMPOLINE = regBlock("trampoline", new TrampolineBlock(
				AbstractBlock.Settings.of(Material.WOOL).strength(0.5f).sounds(BlockSoundGroup.SLIME)));

		SWAP_WAND = regItem("swap_wand", new SwapWandItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
		BEER = regItem("beer", new BeerItem(new Item.Settings().maxCount(16).food(
				new FoodComponent.Builder().hunger(2).saturationModifier(0.3f).alwaysEdible().build())));
		SLIPPER = regItem("slipper", new SlipperItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
		CHAOS_REMOTE = regItem("chaos_remote", new ChaosRemoteItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
		HOT_POTATO = regItem("hot_potato", new HotPotatoItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
		CHICKEN_WAND = regItem("chicken_wand", new ChickenWandItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
			e.add(UPGRADER);
			e.add(CUSHION);
			e.add(TRAMPOLINE);
			e.add(SWAP_WAND);
			e.add(BEER);
			e.add(SLIPPER);
			e.add(CHAOS_REMOTE);
			e.add(HOT_POTATO);
			e.add(CHICKEN_WAND);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> Prikols.registerCommand(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(Prikols::tickChaos);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayerEntity p) Prikols.onPlayerDeath(p);
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Prikols.onJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Prikols.onLeave(handler.player));
	}
}
