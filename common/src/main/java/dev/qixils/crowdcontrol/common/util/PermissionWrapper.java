package dev.qixils.crowdcontrol.common.util;

import lombok.Builder;
import lombok.Data;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Data
@Builder
public class PermissionWrapper {
	/**
	 * The key identifying this permission, such as {@code crowdcontrol:use/give_diamond}.
	 */
	private final @NotNull Key key;
	/**
	 * Who is allowed to use the permission by default.
	 */
	private final @NotNull DefaultPermission defaultPermission;
	/**
	 * Description to include in help messages.
	 */
	@Builder.Default
	private final @Nullable String description = null;

	/**
	 * Gets this permission as a dot-separated node, such as {@code crowdcontrol.use.give_diamond},
	 * for platforms whose permission systems use plain strings.
	 * <p>
	 * This matches how LuckPerms converts identifier-based permissions into nodes.
	 *
	 * @return permission node
	 */
	public @NotNull String getNode() {
		return key.namespace() + '.' + key.value().replace('/', '.');
	}

	public int getPermissionLevel() {
		return defaultPermission.getPermissionLevel();
	}

	public enum DefaultPermission {
		/**
		 * All players
		 */
		ALL(0),
		/**
		 * Opped players
		 */
		OP(4),
		/**
		 * No players
		 */
		NONE(-1),
		;

		private final int permissionLevel;

		DefaultPermission(int permissionLevel) {
			this.permissionLevel = permissionLevel;
		}

		public int getPermissionLevel() {
			return permissionLevel;
		}
	}
}
