package com.ebanina;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Все приколы тут: команды, режим хаоса, смерть, вход и выход игроков. */
public class Prikols {
	private static final Random RND = new Random();
	public static boolean chaos = false;
	private static int timer = 20 * 120;

	private interface Prank { void run(ServerPlayerEntity p); }

	private static final List<Prank> PRANKS = List.of(
			Prikols::launch, Prikols::chickens, Prikols::creeper, Prikols::shuffleHotbar,
			Prikols::fakeChat, Prikols::herobrine, Prikols::levitate,
			Prikols::pigfall, Prikols::fireworks, Prikols::birthday,
			Prikols::lottery, Prikols::dropItem, Prikols::statue);

	private static final String[] FAKE_PHRASES = {
			"Я люблю репу", "Мама, я в майнкрафте", "Кто прочитал тот сдох",
			"Я боюсь пауков", "Всем привет, я новенький", "Алло, это ферма?",
			"Кто взял мою кирку", "Я не крипер, я просто красивый"};

	private static final String[] DEATH_MSGS = {
			"%s скончался. F в чат.", "%s умер от кринжа.",
			"Земля пухом %s. Курицы скорбят.", "%s сдох. Ну и ладно."};

	private static final String[] JOIN_MSGS = {
			"%s зашёл. Прячьте куриц.", "%s снова с нами. Радуйтесь.", "%s присоединился. Он принёс пиво?"};

	private static final String[] LEAVE_MSGS = {
			"%s сбежал, трус.", "%s ушёл за хлебушком.", "%s вышел. Мама позвала."};

	public static void registerCommand(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("prikol")
				.executes(ctx -> {
					List<ServerPlayerEntity> all = ctx.getSource().getServer().getPlayerManager().getPlayerList();
					if (all.isEmpty()) return 0;
					randomPrank(all.get(RND.nextInt(all.size())));
					return 1;
				})
				.then(CommandManager.argument("target", EntityArgumentType.player())
						.executes(ctx -> {
							randomPrank(EntityArgumentType.getPlayer(ctx, "target"));
							return 1;
						}))
				.then(CommandManager.literal("chaos")
						.requires(s -> s.hasPermissionLevel(2))
						.then(CommandManager.argument("on", BoolArgumentType.bool())
								.executes(ctx -> {
									chaos = BoolArgumentType.getBool(ctx, "on");
									ctx.getSource().sendFeedback(() -> Text.literal("Режим хаоса: " + (chaos ? "ВКЛ" : "выкл")), true);
									return 1;
								}))));

		// Русская рулетка: 1 из 6, что умрёшь
		d.register(CommandManager.literal("ruletka").executes(ctx -> {
			ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
			String name = p.getName().getString();
			say(p, name + " крутит барабан и нажимает на курок...");
			if (RND.nextInt(6) == 0) {
				p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1f, 1.5f);
				p.kill();
				say(p, "БАХ. " + name + " не повезло.");
			} else {
				p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 1f, 1.5f);
				say(p, "Щёлк. " + name + " живой.");
			}
			return 1;
		}));
	}

	public static void randomPrank(ServerPlayerEntity p) {
		PRANKS.get(RND.nextInt(PRANKS.size())).run(p);
	}

	public static void tickChaos(MinecraftServer server) {
		if (!chaos) return;
		if (--timer > 0) return;
		timer = 20 * (180 + RND.nextInt(300)); // раз в 3-8 минут
		List<ServerPlayerEntity> all = server.getPlayerManager().getPlayerList();
		if (!all.isEmpty()) randomPrank(all.get(RND.nextInt(all.size())));
	}

	public static void onPlayerDeath(ServerPlayerEntity p) {
		say(p, String.format(DEATH_MSGS[RND.nextInt(DEATH_MSGS.length)], p.getName().getString()));
		ServerWorld w = p.getServerWorld();
		for (int i = 0; i < 5; i++) {
			ChickenEntity c = EntityType.CHICKEN.create(w);
			if (c == null) continue;
			c.refreshPositionAndAngles(p.getX() + rnd(2), p.getY() + 0.5, p.getZ() + rnd(2), 0, 0);
			c.setCustomName(Text.literal("Скорбящая курица"));
			w.spawnEntity(c);
		}
	}

	public static void onJoin(ServerPlayerEntity p) {
		say(p, String.format(JOIN_MSGS[RND.nextInt(JOIN_MSGS.length)], p.getName().getString()));
	}

	public static void onLeave(ServerPlayerEntity p) {
		say(p, String.format(LEAVE_MSGS[RND.nextInt(LEAVE_MSGS.length)], p.getName().getString()));
	}

	// ---------- сами приколы ----------

	private static void launch(ServerPlayerEntity p) {
		p.addVelocity(0, 2.5, 0);
		p.velocityModified = true;
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200));
		say(p, p.getName().getString() + " полетел в космос!");
	}

	private static void chickens(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		for (int i = 0; i < 10; i++) {
			ChickenEntity c = EntityType.CHICKEN.create(w);
			if (c == null) continue;
			c.refreshPositionAndAngles(p.getX() + rnd(2), p.getY() + 1, p.getZ() + rnd(2), 0, 0);
			w.spawnEntity(c);
		}
		say(p, "На " + p.getName().getString() + " обрушился куриный дождь!");
	}

	private static void creeper(ServerPlayerEntity p) {
		p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.HOSTILE, 1f, 1f);
		p.sendMessage(Text.literal("Тссс...").formatted(Formatting.GREEN), true);
	}

	private static void shuffleHotbar(ServerPlayerEntity p) {
		PlayerInventory inv = p.getInventory();
		List<ItemStack> l = new ArrayList<>();
		for (int i = 0; i < 9; i++) l.add(inv.getStack(i));
		Collections.shuffle(l, RND);
		for (int i = 0; i < 9; i++) inv.setStack(i, l.get(i));
		say(p, "У " + p.getName().getString() + " перемешался хотбар. Удачи найти меч.");
	}

	private static void fakeChat(ServerPlayerEntity p) {
		String phrase = FAKE_PHRASES[RND.nextInt(FAKE_PHRASES.length)];
		p.getServer().getPlayerManager().broadcast(Text.literal("<" + p.getName().getString() + "> " + phrase), false);
	}

	private static void herobrine(ServerPlayerEntity p) {
		p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("За тобой следит Херобрин").formatted(Formatting.DARK_RED)));
		p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1f, 0.6f);
	}

	private static void levitate(ServerPlayerEntity p) {
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 100));
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300));
		say(p, "Гравитация решила отдохнуть от " + p.getName().getString());
	}

	/** Свинопад: свиньи падают с неба, но плавно (медленное падение). */
	private static void pigfall(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		for (int i = 0; i < 6; i++) {
			PigEntity pig = EntityType.PIG.create(w);
			if (pig == null) continue;
			double x = p.getX() + rnd(2), z = p.getZ() + rnd(2);
			pig.refreshPositionAndAngles(x, airAbove(w, p, x, z), z, 0, 0);
			pig.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 400));
			w.spawnEntity(pig);
		}
		say(p, "Над " + p.getName().getString() + " разверзлись небеса: свинопад!");
	}

	private static double airAbove(ServerWorld w, ServerPlayerEntity p, double x, double z) {
		for (int dy = 8; dy >= 2; dy--) {
			BlockPos b = BlockPos.ofFloored(x, p.getY() + dy, z);
			if (w.getBlockState(b).isAir() && w.getBlockState(b.up()).isAir()) return p.getY() + dy;
		}
		return p.getY() + 1;
	}

	private static void fireworks(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		for (int i = 0; i < 3; i++) {
			ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
			NbtCompound fw = rocket.getOrCreateSubNbt("Fireworks");
			fw.putByte("Flight", (byte) (1 + i % 2));
			NbtList list = new NbtList();
			NbtCompound ex = new NbtCompound();
			ex.putByte("Type", (byte) 1);
			ex.putBoolean("Flicker", true);
			ex.putIntArray("Colors", new int[]{0xFF2222, 0xFFDD00, 0x22CCFF});
			list.add(ex);
			fw.put("Explosions", list);
			w.spawnEntity(new FireworkRocketEntity(w, p.getX() + rnd(1), p.getY(), p.getZ() + rnd(1), rocket));
		}
		say(p, "Салют в честь " + p.getName().getString() + "!");
	}

	private static void birthday(ServerPlayerEntity p) {
		say(p, "С ДНЁМ РОЖДЕНИЯ, " + p.getName().getString().toUpperCase() + "!");
		p.getInventory().offerOrDrop(new ItemStack(Items.CAKE));
		fireworks(p);
	}

	private static void lottery(ServerPlayerEntity p) {
		net.minecraft.item.Item[] junk = {Items.ROTTEN_FLESH, Items.DIRT, Items.POISONOUS_POTATO,
				Items.STICK, Items.COBWEB, Items.KELP, Items.DEAD_BUSH};
		ItemStack prize = new ItemStack(junk[RND.nextInt(junk.length)], 1 + RND.nextInt(16));
		String prizeName = prize.getName().getString();
		int count = prize.getCount();
		p.getInventory().offerOrDrop(prize);
		say(p, p.getName().getString() + " выиграл в лотерею: " + prizeName + " x" + count + ". Поздравляем!");
	}

	private static void dropItem(ServerPlayerEntity p) {
		if (p.getMainHandStack().isEmpty()) { creeper(p); return; }
		p.dropSelectedItem(true);
		say(p, p.getName().getString() + " выронил всё из рук. Бывает.");
	}

	private static void statue(ServerPlayerEntity p) {
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 6));
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 4));
		say(p, p.getName().getString() + " окаменел. Ненадолго.");
	}

	private static double rnd(double r) { return (RND.nextDouble() * 2 - 1) * r; }

	private static void say(ServerPlayerEntity p, String msg) {
		p.getServer().getPlayerManager().broadcast(Text.literal(msg).formatted(Formatting.YELLOW), false);
	}
}
