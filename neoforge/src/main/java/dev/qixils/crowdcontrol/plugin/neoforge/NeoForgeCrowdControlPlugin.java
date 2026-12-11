package dev.qixils.crowdcontrol.plugin.neoforge;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.qixils.crowdcontrol.common.VersionMetadata;
import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import dev.qixils.crowdcontrol.plugin.fabric.ModdedCrowdControlPlugin;
import dev.qixils.crowdcontrol.plugin.fabric.packets.*;
import dev.qixils.crowdcontrol.plugin.neoforge.util.NeoForgePermissions;
import dev.qixils.crowdcontrol.plugin.neoforge.util.PermissionCheckUnion;
import lombok.Getter;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static net.kyori.adventure.text.Component.translatable;

// TODO: improve pause checks

@Getter
public class NeoForgeCrowdControlPlugin extends ModdedCrowdControlPlugin {
	private final NeoForgePermissions permissions;
	private final ModContainer container;

	public NeoForgeCrowdControlPlugin(ModContainer container, IEventBus modBus) {
		super();
		this.container = container;
		this.permissions = new NeoForgePermissions(this);

		modBus.addListener(this::registerPayloadHandlers);
		NeoForge.EVENT_BUS.addListener(this::registerChatCommandsEvent);
		NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, event -> handleLivingDeath(event.getEntity(), event.getSource()));

		onInitialize();
	}

	public void registerPayloadHandlers(final RegisterPayloadHandlersEvent event) {
		final PayloadRegistrar registrar = event.registrar("1").optional();
		registrar.playToServer(ResponseVersionC2S.PACKET_ID, ResponseVersionC2S.PACKET_CODEC, this::onResponsePacket);
		registrar.playToServer(ExtraFeatureC2S.PACKET_ID, ExtraFeatureC2S.PACKET_CODEC, this::onFeaturePacket);

		registrar.playToClient(RequestVersionS2C.PACKET_ID, RequestVersionS2C.PACKET_CODEC);
		registrar.playToClient(MovementStatusS2C.PACKET_ID, MovementStatusS2C.PACKET_CODEC);
		registrar.playToClient(SetLanguageS2C.PACKET_ID, SetLanguageS2C.PACKET_CODEC);
		registrar.playToClient(LidarS2C.PACKET_ID, LidarS2C.PACKET_CODEC);
	}

	public void registerChatCommandsEvent(final RegisterCommandsEvent event) {
		var dispatcher = event.getDispatcher();
		for (LiteralArgumentBuilder<CommandSourceStack> command : registerChatCommands()) {
			dispatcher.register(command);
		}
	}

	@Override
	public boolean hasPermission(@NotNull ServerPlayer player, @NotNull PermissionWrapper permission) {
		return permissions.hasPermission(player, permission);
	}

	@Override
	public boolean hasPermission(@NotNull CommandSourceStack source, @NotNull PermissionWrapper permission) {
		ServerPlayer player = source.getPlayer();
		if (player != null) return permissions.hasPermission(player, permission);
		return hasDefaultPermission(source.permissions(), permission);
	}

	/**
	 * {@inheritDoc}
	 * <p>
	 * Command requirements on NeoForge can only see the source's permission set, not the player,
	 * so this cannot query the PermissionAPI and permissions cannot be denied here.
	 * It only decides whether the command is shown, and {@link #guardPermission} enforces the full check.
	 */
	@Override
	public @NotNull Predicate<CommandSourceStack> permissionPredicate(@NotNull PermissionWrapper permission) {
		List<PermissionCheck> checks = new ArrayList<>(2);
		checks.add(new PermissionCheck.Require(new Permission.Atom(permissionId(permission))));
		PermissionLevel level = defaultLevel(permission);
		if (level != null) checks.add(new PermissionCheck.Require(new Permission.HasCommandLevel(level)));
		PermissionCheck check = checks.size() == 1 ? checks.getFirst() : new PermissionCheckUnion(checks);
		return new PermissionProviderCheck<>(check).cast();
	}

	@Override
	public @NotNull Command<CommandSourceStack> guardPermission(@NotNull PermissionWrapper permission, @NotNull Command<CommandSourceStack> command) {
		return ctx -> {
			if (!hasPermission(ctx.getSource(), permission)) {
				commandSenderMapper().asAudience(ctx.getSource()).sendMessage(output(translatable("cc.command.no-permission", NamedTextColor.RED)));
				return 0;
			}
			return command.run(ctx);
		};
	}

	private void onResponsePacket(ResponseVersionC2S payload, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer serverPlayer)) return;
		handleVersionResponse(payload, new ServerPacketContext(serverPlayer));
	}

	private void onFeaturePacket(ExtraFeatureC2S payload, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer serverPlayer)) return;
		handleExtraFeatures(payload, new ServerPacketContext(serverPlayer));
	}

	@Override
	public @Nullable Path getPath(@NotNull String asset) {
		try {
			return NeoForgeInitializer.container.getModInfo().getOwningFile().getFile().getContents().findFile(asset).map(Path::of).orElse(null);
		} catch (Exception ignored) {
			return null;
		}
	}

	@Override
	public @NotNull Stream<String> getPathNames(@NotNull String directory) {
		try {
			if (!directory.endsWith("/")) directory = directory + '/';
			int directories = directory.replaceAll("[^/]", "").length();

			Stream.Builder<String> paths = Stream.builder();
			var contents = NeoForgeInitializer.container.getModInfo().getOwningFile().getFile().getContents();
			contents.visitContent(directory, (path, resource) -> {
				if (path.replaceAll("[^/]", "").length() != directories) return;
				paths.accept(path);
			});
			return paths.build();
		} catch (Exception ignored) {
			getSLF4JLogger().error("kyoritranslator2 failed loadsss", ignored);
			return Stream.empty();
		}
	}

	@Override
	public InputStream getInputStream(@NotNull String asset) {
		try {
			return NeoForgeInitializer.container.getModInfo().getOwningFile().getFile().getContents().openFile(asset);
		} catch (Exception e) {
			getSLF4JLogger().warn("Encountered exception while retrieving asset {}", asset, e);
			return null;
		}
	}

	@Override
	public @NotNull VersionMetadata getVersionMetadata() {
		return new VersionMetadata(
			server().getServerVersion(),
			"NeoForge",
			server().getServerModName(),
			Optional.ofNullable(FMLLoader.getCurrentOrNull()).map(fml -> fml.getVersionInfo().neoForgeVersion()).orElse(null)
		);
	}

	public void sendToPlayer(@NotNull ServerPlayer player, @NotNull CustomPacketPayload payload) {
		// TODO: check can send?
		try {
			PacketDistributor.sendToPlayer(player, payload);
		} catch (UnsupportedOperationException e) {
			getSLF4JLogger().debug("Player {} cannot receive packet {}", player, payload);
		}
	}
}

