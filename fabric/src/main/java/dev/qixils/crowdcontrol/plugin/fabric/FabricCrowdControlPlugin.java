package dev.qixils.crowdcontrol.plugin.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.qixils.crowdcontrol.common.VersionMetadata;
import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import dev.qixils.crowdcontrol.plugin.fabric.packets.fabric.PacketUtilImpl;
import lombok.Getter;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

@Getter
public class FabricCrowdControlPlugin extends ModdedCrowdControlPlugin implements ModInitializer {
	private static boolean checkPermission(@NotNull PermissionContextOwner owner, @NotNull PermissionWrapper permission) {
		Identifier id = permissionId(permission);
		PermissionLevel level = defaultLevel(permission);
		return level == null
			? owner.checkPermission(id, false)
			: owner.checkPermission(id, level);
	}

	@Override
	public boolean hasPermission(@NotNull CommandSourceStack source, @NotNull PermissionWrapper permission) {
		return checkPermission(source, permission);
	}

	@Override
	public boolean hasPermission(@NotNull ServerPlayer player, @NotNull PermissionWrapper permission) {
		return checkPermission(player, permission);
	}

	@Override
	public @NotNull Predicate<CommandSourceStack> permissionPredicate(@NotNull PermissionWrapper permission) {
		Identifier id = permissionId(permission);
		PermissionLevel level = defaultLevel(permission);
		return level == null
			? PermissionPredicates.require(id)
			: PermissionPredicates.require(id, level);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		PacketUtilImpl.registerPackets();
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			for (LiteralArgumentBuilder<CommandSourceStack> command : registerChatCommands()) {
				dispatcher.register(command);
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register(this::handleLivingDeath);
	}

	@Override
	public @Nullable Path getPath(@NotNull String asset) {
		return FabricLoader.getInstance()
			.getModContainer("crowdcontrol")
			.flatMap(container -> container.findPath(asset))
			.orElse(null);
	}

	@Override
	public InputStream getInputStream(@NotNull String asset) {
		Path path = getPath(asset);

		if (path == null)
			return null;

		try {
			return Files.newInputStream(path);
		} catch (IOException e) {
			getSLF4JLogger().warn("Encountered exception while retrieving asset {}", asset, e);
			return null;
		}
	}

	@Override
	public @NotNull VersionMetadata getVersionMetadata() {
		return new VersionMetadata(
			server().getServerVersion(),
			"Fabric",
			server().getServerModName(),
			FabricLoader.getInstance().getModContainer("fabricloader")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse(null)
		);
	}

	public void sendToPlayer(@NotNull ServerPlayer player, @NotNull CustomPacketPayload payload) {
		if (!ServerPlayNetworking.canSend(player, payload.type())) return;
		try {
			ServerPlayNetworking.send(player, payload);
		} catch (UnsupportedOperationException e) {
			getSLF4JLogger().debug("Player {} cannot receive packet {}", player, payload);
		}
	}
}
