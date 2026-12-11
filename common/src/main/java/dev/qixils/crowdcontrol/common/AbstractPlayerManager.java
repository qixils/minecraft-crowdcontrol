package dev.qixils.crowdcontrol.common;

import dev.qixils.crowdcontrol.common.util.PermissionWrapper;
import live.crowdcontrol.cc4j.websocket.payload.PublicEffectPayload;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

/**
 * Abstraction layer for {@link PlayerManager} which implements platform-agnostic methods.
 *
 * @param <P> class used to represent online players
 */
public abstract class AbstractPlayerManager<P> implements PlayerManager<P> {

	/**
	 * Gets the permission required to receive this effect request, if supplied.
	 *
	 * @param request effect request
	 * @return permission, if available
	 */
	@NotNull
	protected Optional<PermissionWrapper> getEffectPermission(@Nullable PublicEffectPayload request) {
		if (request == null) return Optional.empty();
		return Optional.of(effectPermission(request.getEffect().getEffectId()));
	}

	/**
	 * Gets the permission required to receive an effect.
	 *
	 * @param effect effect ID
	 * @return effect permission
	 */
	@NotNull
	public static PermissionWrapper effectPermission(@NotNull String effect) {
		StringBuilder path = new StringBuilder("use/");
		// sanitize
		for (char c : effect.toLowerCase(Locale.US).toCharArray())
			path.append(Key.allowedInValue(c) && c != '/' ? c : '_');

		return PermissionWrapper.builder()
			.key(Key.key(Plugin.NAMESPACE, path.toString()))
			.description("Whether a player is allowed to receive the " + effect + " effect")
			.defaultPermission(PermissionWrapper.DefaultPermission.ALL)
			.build();
	}
}
