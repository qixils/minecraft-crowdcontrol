package dev.qixils.crowdcontrol.plugin.paper;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.qixils.crowdcontrol.common.EntityMapper;
import dev.qixils.crowdcontrol.common.PlayerEntityMapper;
import dev.qixils.crowdcontrol.common.Plugin;
import dev.qixils.crowdcontrol.common.VersionMetadata;
import dev.qixils.crowdcontrol.common.command.CommandConstants;
import dev.qixils.crowdcontrol.common.components.MovementStatusValue;
import dev.qixils.crowdcontrol.common.mc.MCCCPlayer;
import dev.qixils.crowdcontrol.common.packets.*;
import dev.qixils.crowdcontrol.common.packets.util.ExtraFeature;
import dev.qixils.crowdcontrol.common.util.GameEvents;
import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import dev.qixils.crowdcontrol.common.util.SemVer;
import dev.qixils.crowdcontrol.common.util.TextUtilImpl;
import dev.qixils.crowdcontrol.plugin.paper.mc.PaperPlayer;
import dev.qixils.crowdcontrol.plugin.paper.permissions.PaperPermissions;
import dev.qixils.crowdcontrol.plugin.paper.utils.PaperUtil;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.text.PaperComponents;
import io.papermc.paper.world.flag.FeatureDependant;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.experimental.Accessors;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Predicate;

public final class PaperCrowdControlPlugin extends Plugin<Player, CommandSourceStack> implements Listener {
	public static final @NotNull ComponentLogger LOGGER = ComponentLogger.logger("CrowdControl/Plugin");
	public static final @NotNull SemVer MINECRAFT_MIN_VERSION = new SemVer(1, 20, 6);
	public static final @NotNull SemVer MINECRAFT_VERSION;
	private static final Map<String, Boolean> VALID_SOUNDS = new HashMap<>();
	public static final PersistentDataType<Byte, Boolean> BOOLEAN_TYPE = new BooleanDataType();
	public static final PersistentDataType<String, Component> COMPONENT_TYPE = new ComponentDataType();
	public static final PersistentDataType<String, MovementStatusValue> MOVEMENT_STATUS_VALUE_TYPE = new EnumDataType<>(MovementStatusValue.class, o -> o.orElse(MovementStatusValue.ALLOWED));
	public static PaperCrowdControlPlugin INSTANCE = null;

	@Getter
	private final Executor syncExecutor;
	@Getter
	private final Executor asyncExecutor;
	@Getter
	private final Path dataFolder;
	@Getter
	@Accessors(fluent = true)
	private final PlayerEntityMapper<Player> playerMapper = new PlayerMapper(this);
	@Getter
	@Accessors(fluent = true)
	private final EntityMapper<CommandSourceStack> commandSenderMapper = new CommandSourceStackMapper(new CommandSenderMapper<>(this));
	@Getter
	private final PaperPermissions permissions;
	private final SoftLockResolver softLockResolver = new SoftLockResolver(this);
	@Getter
	private final PaperPlayerManager playerManager = new PaperPlayerManager(this);
	@Getter
	private final TextUtilImpl textUtil = new TextUtilImpl(PaperComponents.flattener());
	@Getter
	private final PaperLoader paperPlugin;
	// actual stuff
	@Getter
	@Accessors(fluent = true)
	private final CommandRegister commandRegister = new CommandRegister(this);
	@Getter
	@NotNull
	private final PluginChannel pluginChannel = new PluginChannel(this);
	@Getter
	@NotNull
	private final YamlConfigurationLoader configLoader;

	static {
		String mcVerString = Bukkit.getMinecraftVersion();
		SemVer mcVer = new SemVer(99, 0); // large number to pass "old version unsupported" checks
		try {
			mcVer = new SemVer(mcVerString.split("[^0-9.]", 2)[0]);
			LOGGER.debug("Minecraft version {}", mcVer);
		} catch (RuntimeException e) {
			LOGGER.warn("Unknown Minecraft version '{}'", mcVerString);
		}
		MINECRAFT_VERSION = mcVer;
	}

	public PaperCrowdControlPlugin(@NotNull PaperLoader paperPlugin) {
		super(Player.class, CommandSourceStack.class);
		this.paperPlugin = paperPlugin;
		this.permissions = new PaperPermissions(paperPlugin);
		syncExecutor = runnable -> Bukkit.getGlobalRegionScheduler().execute(paperPlugin, runnable);
		asyncExecutor = runnable -> Bukkit.getAsyncScheduler().runNow(paperPlugin, $ -> runnable.run());
		this.dataFolder = paperPlugin.getDataPath().resolve("Data");
		this.configLoader = createConfigLoader(paperPlugin.getDataPath(), "config.yml", YamlConfigurationLoader.builder());
		INSTANCE = this;
	}

	public void onLoad() {
		// init sound validator
		CommandConstants.SOUND_VALIDATOR = _key -> {
			NamespacedKey key = PaperUtil.toPaper(_key);
			String asString = key.asMinimalString();
			Boolean value = VALID_SOUNDS.get(asString);
			if (value != null)
				return value;

			value = Registry.SOUNDS.get(key) != null;
			VALID_SOUNDS.put(asString, value);
			return value;
		};

		// init plugin channels
		pluginChannel.registerOutgoingPluginChannel(VersionRequestPacketS2C.METADATA);
		pluginChannel.registerOutgoingPluginChannel(MovementStatusPacketS2C.METADATA);
		pluginChannel.registerOutgoingPluginChannel(SetLanguagePacketS2C.METADATA);
		pluginChannel.registerOutgoingPluginChannel(LidarPacketS2C.METADATA);
		pluginChannel.registerIncomingPluginChannel(VersionResponsePacketC2S.METADATA, (player, message) -> {
			UUID uuid = player.getUniqueId();
			SemVer version = message.version();
			getSLF4JLogger().info("Received version {} from client {}", version, uuid);
			clientVersions.put(uuid, version);
			updateConditionalEffectVisibility(player);
		});
		pluginChannel.registerIncomingPluginChannel(ExtraFeaturePacketC2S.METADATA, (player, message) -> {
			UUID uuid = player.getUniqueId();
			Set<ExtraFeature> features = message.features();
			getSLF4JLogger().info("Received features {} from client {}", features, uuid);
			extraFeatures.put(uuid, features);
			updateConditionalEffectVisibility(player);
		});
	}

	private static boolean isPaper() {
		// the same check as PaperLib, except it checks a deprecated class so we check a new one too
		for (String className : List.of("io.papermc.paper.configuration.Configuration", "com.destroystokyo.paper.PaperConfig")) {
			try {
				Class.forName(className);
				return true;
			} catch (Throwable ignored) {
			}
		}
		return false;
	}

	@SneakyThrows
	public void onEnable() {
		if (!isPaper()) {
			throw new IllegalStateException("The Paper server software is required. Please upgrade from Spigot to Paper, it should be a simple and painless upgrade in 99.99% of cases.");
		}
		if (MINECRAFT_VERSION.isLessThan(MINECRAFT_MIN_VERSION)) {
			throw new IllegalStateException("Versions prior to " + MINECRAFT_MIN_VERSION + " are no longer supported.");
		}

		initCrowdControl();

		permissions.register(getUsePermission());
		permissions.register(ADMIN_PERMISSION);

		Bukkit.getPluginManager().registerEvents(this, paperPlugin);
		Bukkit.getPluginManager().registerEvents(softLockResolver, paperPlugin);
		paperPlugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
			var registrar = commands.registrar();
			for (LiteralArgumentBuilder<CommandSourceStack> command : registerChatCommands()) {
				registrar.register(command.build());
			}
		});
	}

	@Override
	public @NotNull ComponentLogger getSLF4JLogger() {
		return LOGGER;
	}

	public void onDisable() {
		shutdown();
	}

	@Override
	public @NotNull Audience getConsole() {
		return Bukkit.getConsoleSender();
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		onPlayerJoin(player);
		// Spigot docs allege you have to add a delay before sending plugin channel messages
		// This seems true, so we add a 5 tick delay, but ideally this is short enough to come before the effect visibility update
		if (!clientVersions.containsKey(player.getUniqueId())) {
			player.getScheduler().execute(paperPlugin, () -> pluginChannel.sendMessage(player, VersionRequestPacketS2C.INSTANCE), null, 10);
		}
	}

	@EventHandler
	public void onLeave(PlayerQuitEvent event) {
		Player player = event.getPlayer();
		UUID uuid = player.getUniqueId();
		clientVersions.remove(uuid);
		extraFeatures.remove(uuid);
		onPlayerLeave(event.getPlayer());
	}

	@EventHandler(ignoreCancelled = true)
	public void onDeath(PlayerDeathEvent event) {
		emitGameEvent(event.getPlayer(), GameEvents.death());
	}

	@EventHandler(ignoreCancelled = true)
	public void onAdvancement(PlayerAdvancementDoneEvent event) {
		// only count "real" announced advancements and not roots or datapack triggers or whatever
		if (event.message() == null) return;

		emitGameEvent(event.getPlayer(), GameEvents.advancement(event.getAdvancement().key()));
	}

	@EventHandler(ignoreCancelled = true)
	public void onKill(EntityDeathEvent event) {
		Entity cause = event.getDamageSource().getCausingEntity();
		if (!(cause instanceof Player player)) return;

		emitGameEvent(player, GameEvents.kill(event.getEntityType().key()));
	}

	@Override
	public @NotNull MCCCPlayer getPlayer(@NotNull Player player) {
		return new PaperPlayer(this, player);
	}

	@Override
	public @Nullable Player asPlayer(@NotNull CommandSourceStack sender) {
		return objAsPlayer(sender.getSender());
	}

	@Override
	public @NotNull Predicate<CommandSourceStack> permissionPredicate(PermissionWrapper permission) {
		// TODO: do they have a proper api for this?
		return source -> commandSenderMapper.hasPermission(source, permission);
	}

	@Override
	public void loadConfig() {
		super.loadConfig();
		// conditional prevents a race condition issue with folia
		if (paperPlugin.isEnabled())
			// re-register default value in case it changed
			permissions.register(getUsePermission());
	}

	@Override
	public @NotNull VersionMetadata getVersionMetadata() {
		OptionalInt build = ServerBuildInfo.buildInfo().buildNumber();
		return new VersionMetadata(
			ServerBuildInfo.buildInfo().minecraftVersionId(),
			"Paper",
			ServerBuildInfo.buildInfo().brandName(),
			build.isPresent() ? Integer.toString(build.getAsInt()) : null
		);
	}

	public static boolean isFeatureEnabled(FeatureElementCommand feature) {
		return Bukkit.getWorlds().stream().allMatch(feature::isFeatureEnabled);
	}

	public static boolean isFeatureEnabled(FeatureDependant feature) {
		return Bukkit.getWorlds().stream().allMatch(world -> world.isEnabled(feature));
	}

	public static boolean isFeatureEnabled(Material material) {
		FeatureDependant dependant = material.asBlockType() != null
				? material.asBlockType()
				: material.asItemType();
		if (dependant == null) return false;
		return isFeatureEnabled(dependant);
	}
}
