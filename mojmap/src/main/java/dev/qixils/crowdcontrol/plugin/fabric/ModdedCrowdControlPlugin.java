package dev.qixils.crowdcontrol.plugin.fabric;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.qixils.crowdcontrol.TriState;
import dev.qixils.crowdcontrol.common.EntityMapper;
import dev.qixils.crowdcontrol.common.PlayerEntityMapper;
import dev.qixils.crowdcontrol.common.PlayerManager;
import dev.qixils.crowdcontrol.common.Plugin;
import dev.qixils.crowdcontrol.common.command.Command;
import dev.qixils.crowdcontrol.common.command.CommandConstants;
import dev.qixils.crowdcontrol.common.mc.MCCCPlayer;
import dev.qixils.crowdcontrol.common.packets.util.ExtraFeature;
import dev.qixils.crowdcontrol.common.util.GameEvents;
import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import dev.qixils.crowdcontrol.common.util.SemVer;
import dev.qixils.crowdcontrol.plugin.fabric.event.EventManager;
import dev.qixils.crowdcontrol.plugin.fabric.event.Join;
import dev.qixils.crowdcontrol.plugin.fabric.event.Leave;
import dev.qixils.crowdcontrol.plugin.fabric.mc.FabricPlayer;
import dev.qixils.crowdcontrol.plugin.fabric.packets.ExtraFeatureC2S;
import dev.qixils.crowdcontrol.plugin.fabric.packets.RequestVersionS2C;
import dev.qixils.crowdcontrol.plugin.fabric.packets.ResponseVersionC2S;
import dev.qixils.crowdcontrol.plugin.fabric.packets.ServerPacketContext;
import dev.qixils.crowdcontrol.plugin.fabric.utils.ClientAdapter;
import dev.qixils.crowdcontrol.plugin.fabric.utils.MojmapTextUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.modcommon.MinecraftAudiences;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.flag.FeatureElement;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.stream.Stream;

import static net.minecraft.resources.Identifier.fromNamespaceAndPath;

// TODO: can no longer connect to paper servers

/**
 * The main class used by a Crowd Control implementation based on the decompiled code of Minecraft
 * for managing Crowd Control server/client connections and handling
 * {@link Command Commands}.
 */
@Getter
public abstract class ModdedCrowdControlPlugin extends Plugin<ServerPlayer, CommandSourceStack> {
	// client stuff
	public static boolean CLIENT_INITIALIZED = false;
	public static boolean CLIENT_AVAILABLE = false;
	// variables
	@NotNull
	private final EventManager eventManager = new EventManager();
	@Accessors(fluent = true)
	private final CommandRegister commandRegister = new CommandRegister(this);
	@Nullable
	protected MinecraftServer server;
	@Nullable @Accessors(fluent = true)
	protected MinecraftServerAudiences adventure;
	@NotNull
	private MojmapTextUtil textUtil = new MojmapTextUtil(this);
	@NotNull
	private Executor syncExecutor = runnable -> {
		try {
			if (server != null) {
				server.executeIfPossible(runnable);
			} else {
				runnable.run();
			}
		} catch (Exception e) {
			getSLF4JLogger().error("Error while executing sync task", e);
		}
	};
	private final ExecutorService asyncExecutor = Executors.newCachedThreadPool();
	private final Logger SLF4JLogger = LoggerFactory.getLogger("CrowdControl");
	private final PlayerManager<ServerPlayer> playerManager = new MojmapPlayerManager(this);
	@Accessors(fluent = true)
	private final PlayerEntityMapper<ServerPlayer> playerMapper = new ServerPlayerMapper(this);
	@Accessors(fluent = true)
	private final EntityMapper<CommandSourceStack> commandSenderMapper = new CommandSourceStackMapper(this);
	private final SoftLockResolver softLockResolver = new SoftLockResolver(this);
	private final @NotNull HoconConfigurationLoader configLoader = createConfigLoader(Path.of("config"), "crowdcontrol.conf", HoconConfigurationLoader.builder());
	private static @MonotonicNonNull ModdedCrowdControlPlugin instance;
	@Getter @Setter
	private boolean paused = false;

	public ModdedCrowdControlPlugin() {
		super(ServerPlayer.class, CommandSourceStack.class);
		CommandConstants.SOUND_VALIDATOR = key -> BuiltInRegistries.SOUND_EVENT.containsKey(fromNamespaceAndPath(key.namespace(), key.value()));
		instance = this;
		getEventManager().registerListeners(softLockResolver);
		getEventManager().register(Join.class, join -> onPlayerJoin(join.player()));
		getEventManager().register(Leave.class, leave -> onPlayerLeave(leave.player()));
	}

	public void onInitialize() {
		getSLF4JLogger().debug("Initializing");
		registerChatCommands();
		MinecraftEvents.SERVER_STARTING.register(newServer -> {
			getSLF4JLogger().debug("Server starting");
			setServer(newServer);
		});
		MinecraftEvents.SERVER_STOPPING.register(_ -> shutdown());
		MinecraftEvents.SERVER_STOPPED.register(_ -> {
			getSLF4JLogger().debug("Server stopped");
			setServer(null);
		});
	}

	public <T> Registry<T> registry(ResourceKey<? extends Registry<? extends T>> key, @Nullable RegistryAccess accessor) {
		if (accessor == null) accessor = server().registryAccess();
		return accessor.lookupOrThrow(key);
	}

	public <T> Iterable<Holder.Reference<T>> registryHolders(ResourceKey<? extends Registry<? extends T>> key, @Nullable RegistryAccess accessor) {
		Registry<T> registry = registry(key, accessor);
		return new Iterable<>() {
            @NotNull
            @Override
            public Iterator<Holder.Reference<T>> iterator() {
                return registry.listElements().iterator();
            }
        };
	}

	@Override
	public @NotNull MCCCPlayer getPlayer(@NotNull ServerPlayer player) {
		return new FabricPlayer(player);
	}

	/**
	 * Gets the instance of the plugin.
	 *
	 * @return the instance of the plugin
	 */
	@NotNull
	public static ModdedCrowdControlPlugin getInstance() {
		if (instance == null)
			throw new IllegalStateException("Plugin instance not initialized");
		return instance;
	}

	/**
	 * Determines whether the plugin instance is available.
	 *
	 * @return {@code true} if the plugin instance is available, {@code false} otherwise
	 */
	public static boolean isInstanceAvailable() {
		return instance != null;
	}

	@Override
	public @NotNull Collection<String> getHosts() {
		Set<String> hosts = new HashSet<>(super.getHosts());
		ClientAdapter.getLocalPlayerId().map(UUID::toString).ifPresent(hosts::add);
		return hosts;
	}

	@NotNull
	public MinecraftServer server() throws IllegalStateException {
		if (this.server == null)
			throw new IllegalStateException("Tried to access server without one running");
		return this.server;
	}

	@NotNull
	public MinecraftServerAudiences adventure() throws IllegalStateException {
		if (this.adventure == null)
			throw new IllegalStateException("Tried to access Adventure without running a server");
		return this.adventure;
	}

	@NotNull
	public Optional<MinecraftServerAudiences> adventureOptional() {
		return Optional.ofNullable(this.adventure);
	}

	protected void setServer(@Nullable MinecraftServer server) {
		if (server == null) {
			this.server = null;
			this.adventure = null;
			this.syncExecutor = Runnable::run;
		} else {
			this.server = server;
			this.adventure = MinecraftServerAudiences.of(server);
			this.syncExecutor = server;
			this.textUtil = new MojmapTextUtil(this);
			initCrowdControl();
		}
	}

	@Override
	public CompletableFuture<?> shutdown() {
		var superShutdown = super.shutdown();
		asyncExecutor.shutdown();
		return CompletableFuture.allOf(
			superShutdown,
			CompletableFuture.supplyAsync(() -> {
				try {
					return asyncExecutor.awaitTermination(3, TimeUnit.SECONDS);
				} catch (InterruptedException e) {
					throw new RuntimeException(e);
				}
			})
		);
	}

	@Override
	public @NotNull Audience getConsole() {
		return adventure().console();
	}

	@Override
	public void onPlayerJoin(ServerPlayer player) {
		// put client version
		ClientAdapter.getLocalPlayerId().ifPresent(uuid -> clientVersions.put(uuid, SemVer.MOD));
		// request client version if not available
		if (!clientVersions.containsKey(player.getUUID())) {
			getSLF4JLogger().debug("Sending version request to {}", player.getUUID());
			sendToPlayer(player, RequestVersionS2C.INSTANCE);
		}
		// super
		super.onPlayerJoin(player);
	}

	@Override
	public @Nullable ServerPlayer asPlayer(@NotNull CommandSourceStack sender) {
		return sender.getPlayer();
	}

	@NotNull
	public TriState isEnabled(FeatureElement feature) {
		if (server == null) return TriState.UNKNOWN;
		return TriState.fromBoolean(feature.isEnabled(server.getWorldData().enabledFeatures()));
	}

	public boolean isDisabled(FeatureElement feature) {
		return isEnabled(feature) == TriState.FALSE;
	}

	public @NotNull Component toAdventure(net.minecraft.network.chat.Component vanilla) {
		return adventure().asAdventure(vanilla);
	}

	public @NotNull Component toAdventure(Component text, @NotNull Pointered viewer) {
		return adventure().renderer().render(text, viewer);
	}

	public @NotNull Component toAdventure(net.minecraft.network.chat.Component vanilla, @NotNull Pointered viewer) {
		return toAdventure(toAdventure(vanilla), viewer);
	}

	public @NotNull net.minecraft.network.chat.Component toNative(Component text, @NotNull Pointered viewer) {
		return adventure().asNative(toAdventure(text, viewer));
	}

	/**
	 * Checks if a command source has a permission.
	 *
	 * @param source command source
	 * @param permission permission to check
	 * @return whether the source has the permission
	 */
	public abstract boolean hasPermission(@NotNull CommandSourceStack source, @NotNull PermissionWrapper permission);

	/**
	 * Checks if a player has a permission.
	 *
	 * @param player player
	 * @param permission permission to check
	 * @return whether the player has the permission
	 */
	public abstract boolean hasPermission(@NotNull ServerPlayer player, @NotNull PermissionWrapper permission);

	/**
	 * Gets the vanilla command level which grants the provided permission by default.
	 *
	 * @param permission permission to look up
	 * @return default command level, or {@code null} if no level grants this permission by default
	 */
	public static @Nullable PermissionLevel defaultLevel(@NotNull PermissionWrapper permission) {
		int level = permission.getPermissionLevel();
		if (level < 0) return null;
		return PermissionLevel.byId(level);
	}

	/**
	 * Checks if a permission set is granted a permission by its {@link #defaultLevel(PermissionWrapper) default level}.
	 *
	 * @param permissions permission set to check
	 * @param permission permission to check
	 * @return whether the permission is granted by default
	 */
	public static boolean hasDefaultPermission(@NotNull PermissionSet permissions, @NotNull PermissionWrapper permission) {
		PermissionLevel level = defaultLevel(permission);
		return level != null && permissions.hasPermission(new Permission.HasCommandLevel(level));
	}

	/**
	 * Gets the identifier of a permission, such as {@code crowdcontrol:use/foo}.
	 *
	 * @param permission permission to convert
	 * @return permission identifier
	 */
	public static @NotNull Identifier permissionId(@NotNull PermissionWrapper permission) {
		return MinecraftAudiences.asNative(permission.getKey());
	}

	@Override
	public @NotNull ArgumentType<String> wordArgument() {
		// 26.4+ introduced some non-brigadier hardcoded nonsense
		return StringArgument.word();
	}

	@Override
	public @NotNull SuggestionProvider<CommandSourceStack> suggestionProvider(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions) {
		// 26.4+ has custom autocompleters that can work client-side so for old behavior you need to specify a custom minecraft class now
		return SuggestionProviders.serverOnly((server, ctx, builder) -> suggestions.apply(builder));
	}

	public @NotNull Stream<ServerPlayer> toPlayerStream(@Nullable Collection<UUID> uuids) {
		MinecraftServer _server = server;
		if (uuids == null || _server == null) return Stream.empty();
		return uuids.stream().map(id -> _server.getPlayerList().getPlayer(id)).filter(Objects::nonNull);
	}

	public @NotNull List<ServerPlayer> toPlayerList(@Nullable Collection<UUID> uuids) {
		return toPlayerStream(uuids).toList();
	}

	public void handleVersionResponse(ResponseVersionC2S payload, ServerPacketContext context) {
		UUID uuid = context.player().getUUID();
		SemVer version = payload.version();
		getSLF4JLogger().info("Received version {} from client {}", version, uuid);
		clientVersions.put(uuid, version);
		updateConditionalEffectVisibility(uuid);
	}

	public void handleExtraFeatures(ExtraFeatureC2S payload, ServerPacketContext context) {
		UUID uuid = context.player().getUUID();
		Set<ExtraFeature> features = payload.features();
		getSLF4JLogger().info("Received features {} from client {}", features, uuid);
		extraFeatures.put(uuid, features);
		updateConditionalEffectVisibility(uuid);
	}

	protected void handleLivingDeath(LivingEntity target, DamageSource source) {
		if (target instanceof ServerPlayer player) {
			emitGameEvent(player, GameEvents.death());
		}
		if (source != null && source.getEntity() instanceof ServerPlayer player) {
			emitGameEvent(player, GameEvents.kill(MinecraftAudiences.asAdventure(EntityType.getKey(target.getType()))));
		}
	}

	public abstract void sendToPlayer(@NotNull ServerPlayer player, @NotNull CustomPacketPayload payload);

	public static void sendToPlayerStatic(@NotNull ServerPlayer player, @NotNull CustomPacketPayload payload) {
		if (!isInstanceAvailable()) return;
		getInstance().sendToPlayer(player, payload);
	}
}
