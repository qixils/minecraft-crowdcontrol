package dev.qixils.crowdcontrol.plugin.paper.utils;

import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class PaperUtil {
	private PaperUtil() {}

	@NotNull
	public static NamespacedKey toPaper(@NotNull Key key) {
		if (key instanceof NamespacedKey nkKey)
			return nkKey;
		return new NamespacedKey(key.namespace(), key.value());
	}

	public static List<Player> toPlayers(@Nullable List<UUID> uuids) {
		if (uuids == null) return Collections.emptyList();
		return uuids.stream().map(Bukkit::getPlayer).filter(Objects::nonNull).toList();
	}
}
