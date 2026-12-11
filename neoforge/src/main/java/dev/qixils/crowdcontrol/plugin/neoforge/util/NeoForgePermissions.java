package dev.qixils.crowdcontrol.plugin.neoforge.util;

import dev.qixils.crowdcontrol.common.AbstractPlayerManager;
import dev.qixils.crowdcontrol.common.Plugin;
import dev.qixils.crowdcontrol.common.command.AbstractCommandRegister;
import dev.qixils.crowdcontrol.common.command.Command;
import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import dev.qixils.crowdcontrol.plugin.fabric.ModdedCrowdControlPlugin;
import net.kyori.adventure.key.Key;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// TODO: NeoForge 26.4 is still in beta; once it is fully released, re-check whether:
//  - the PermissionAPI can be checked from command requirements (currently they only receive a PermissionSet),
//  - CommandEvent exposes the executing source (currently it does not),
//  - the PermissionAPI is bridged to vanilla's Permission.Atom checks.
//  Any of these would let us check permissions in command requirements instead of NeoForgeCrowdControlPlugin#guardPermission.

/**
 * Checks permissions through NeoForge's {@link PermissionAPI}, falling back to vanilla command levels.
 * <p>
 * Unlike vanilla permission checks, this lets permission mods like LuckPerms deny a permission
 * to players who would otherwise be granted it by their command level.
 * <p>
 * Note that the PermissionAPI only supports online and offline players, not other command sources,
 * and only supports nodes registered at server startup.
 */
public final class NeoForgePermissions {
	private final @NotNull ModdedCrowdControlPlugin plugin;
	private final @NotNull Map<String, PermissionNode<Boolean>> nodes = new ConcurrentHashMap<>();
	// latest permission wrapper for each node, as defaults can change on config reload (see Plugin#getUsePermission)
	private final @NotNull Map<String, PermissionWrapper> wrappers = new ConcurrentHashMap<>();

	public NeoForgePermissions(@NotNull ModdedCrowdControlPlugin plugin) {
		this.plugin = plugin;
		NeoForge.EVENT_BUS.addListener(PermissionGatherEvent.Nodes.class, this::registerNodes);
	}

	private @NotNull PermissionNode<Boolean> node(@NotNull PermissionWrapper permission) {
		String name = permission.getNode();
		wrappers.put(name, permission);
		// NeoForge nodes are dot-separated, so this can't use PermissionNode's Identifier constructor (it would keep the slashes)
		//  TODO: luckperms will probably manage this eventually, maybe we should just commit to it?
		Key key = permission.getKey();
		return nodes.computeIfAbsent(name, $ -> new PermissionNode<>(
			key.namespace(),
			key.value().replace('/', '.'),
			PermissionTypes.BOOLEAN,
			(player, uuid, context) -> resolveDefault(name, player)
		));
	}

	private boolean resolveDefault(@NotNull String name, @Nullable ServerPlayer player) {
		PermissionWrapper permission = wrappers.get(name);
		if (permission == null) return false;
		if (player != null) return ModdedCrowdControlPlugin.hasDefaultPermission(player.permissions(), permission);
		// offline player; we can't know their command level
		return ModdedCrowdControlPlugin.defaultLevel(permission) == PermissionLevel.ALL;
	}

	private void registerNodes(@NotNull PermissionGatherEvent.Nodes event) {
		List<PermissionWrapper> permissions = new ArrayList<>();
		permissions.add(plugin.getUsePermission());
		permissions.add(Plugin.ADMIN_PERMISSION);

		AbstractCommandRegister<ServerPlayer, ?> register = plugin.commandRegister();
		if (register.isReady()) {
			for (Command<ServerPlayer> command : register.getCommands())
				permissions.add(AbstractPlayerManager.effectPermission(command.getEffectName()));
		} else {
			plugin.getSLF4JLogger().warn("Effects are not yet loaded; per-effect permissions will only use their defaults");
		}

		Set<String> registered = new HashSet<>();
		for (PermissionWrapper permission : permissions) {
			if (registered.add(permission.getNode()))
				event.addNodes(node(permission));
		}
		plugin.getSLF4JLogger().debug("Registered {} permission nodes", registered.size());
	}

	/**
	 * Checks if a player has a permission.
	 *
	 * @param player player to check
	 * @param permission permission to check
	 * @return whether the player has the permission
	 */
	public boolean hasPermission(@NotNull ServerPlayer player, @NotNull PermissionWrapper permission) {
		PermissionNode<Boolean> node = node(permission);
		try {
			if (PermissionAPI.getRegisteredNodes().contains(node)) {
				Boolean value = PermissionAPI.getPermission(player, node);
				if (value != null) return value;
			}
		} catch (RuntimeException e) {
			plugin.getSLF4JLogger().debug("Failed to check permission {} for {}", permission.getNode(), player, e);
		}
		return ModdedCrowdControlPlugin.hasDefaultPermission(player.permissions(), permission);
	}
}
