package dev.qixils.crowdcontrol.plugin.paper.permissions;

import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import net.kyori.adventure.util.TriState;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers and checks the plugin's permissions through the Bukkit permission API.
 * <p>
 * Registering permissions with the {@link PluginManager} lets permission plugins see each node's default and description.
 * This is necessary for LuckPerms which improperly supports the Permissible function-level defaults API.
 */
public final class PaperPermissions {
	private final @NotNull Plugin plugin;
	private final @NotNull Set<String> pendingRegistrations = ConcurrentHashMap.newKeySet();

	public PaperPermissions(@NotNull Plugin plugin) {
		this.plugin = plugin;
	}

	public static @NotNull PermissionDefault toPaper(@NotNull PermissionWrapper.DefaultPermission defaultPermission) {
		return switch (defaultPermission) {
			case ALL -> PermissionDefault.TRUE;
			case OP -> PermissionDefault.OP;
			case NONE -> PermissionDefault.FALSE;
		};
	}

	/**
	 * Registers a permission with the server, or updates its default if it is already registered.
	 * <p>
	 * The server's permission registry is not thread-safe,
	 * so if this is called off the global tick thread,
	 * the registration is scheduled for later.
	 *
	 * @param permission permission to register
	 */
	public void register(@NotNull PermissionWrapper permission) {
		if (Bukkit.isGlobalTickThread()) {
			registerNow(permission);
			return;
		}
		if (!pendingRegistrations.add(permission.getNode())) return;
		Bukkit.getGlobalRegionScheduler().execute(plugin, () -> {
			pendingRegistrations.remove(permission.getNode());
			registerNow(permission);
		});
	}

	private void registerNow(@NotNull PermissionWrapper permission) {
		PluginManager pluginManager = Bukkit.getPluginManager();
		PermissionDefault defaultValue = toPaper(permission.getDefaultPermission());
		Permission existing = pluginManager.getPermission(permission.getNode());
		if (existing == null) {
			pluginManager.addPermission(new Permission(permission.getNode(), permission.getDescription(), defaultValue));
		} else if (existing.getDefault() != defaultValue) {
			// e.g. crowdcontrol.use when admin-required is changed and the config is reloaded
			existing.setDefault(defaultValue);
		}
	}

	/**
	 * Checks if a permissible has a permission.
	 * <p>
	 * A value explicitly set by a permission plugin takes priority;
	 * otherwise the permission's default is used.
	 * The permission is registered with the server if it is not already.
	 *
	 * @param permissible permissible to check
	 * @param permission permission to check
	 * @return whether the permissible has the permission
	 */
	public boolean hasPermission(@NotNull Permissible permissible, @NotNull PermissionWrapper permission) {
		PermissionDefault defaultValue = toPaper(permission.getDefaultPermission());
		Permission registered = Bukkit.getPluginManager().getPermission(permission.getNode());
		if (registered == null || registered.getDefault() != defaultValue)
			register(permission);

		TriState value = permissible.permissionValue(permission.getNode());
		if (value != TriState.NOT_SET)
			return value == TriState.TRUE;
		return defaultValue.getValue(permissible.isOp());
	}
}
