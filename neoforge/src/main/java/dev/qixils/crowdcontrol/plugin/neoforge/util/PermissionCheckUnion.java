package dev.qixils.crowdcontrol.plugin.neoforge.util;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;

import java.util.List;

/**
 * A permission check which passes if any of its child checks pass.
 * <p>
 * Vanilla command requirements must be a {@link net.minecraft.server.permissions.PermissionProviderCheck},
 * which only accepts a {@link PermissionCheck}, and vanilla offers no "any of" check.
 * <p>
 * This check is not registered and so cannot be serialized; {@link #codec()} returns {@code null}.
 * Vanilla only serializes command permission checks when generating data reports.
 */
public record PermissionCheckUnion(List<PermissionCheck> checks) implements PermissionCheck {

	@Override
	public boolean check(PermissionSet permissionSet) {
		for (PermissionCheck check : checks) {
			if (check.check(permissionSet)) return true;
		}
		return false;
	}

	@Override
	public MapCodec<? extends PermissionCheck> codec() {
		return null;
	}
}
