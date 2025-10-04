package com.example.dupenames.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.GameProfileRequestEvent;
import com.velocitypowered.api.event.player.LoginEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.util.GameProfile;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Plugin(id = "dupenames", name = "DupeNamesVelocity", version = "1.0.0", authors = {"YourName"})
public final class DupeNamesVelocity {

    // Map visible display name -> counter for suffixes in this runtime
    private final Map<String, Integer> counters = new ConcurrentHashMap<>();

    private final ProxyServer proxy;

    @Inject
    public DupeNamesVelocity(ProxyServer proxy) {
        this.proxy = proxy;
    }

    // Heuristic: if the profile's UUID equals the offline UUID derived from the requested name,
    // we treat it as OFFLINE; otherwise assume ONLINE (premium). Works when the proxy is doing
    // mixed-mode via something like FastLogin. If the proxy is strictly offline, everything
    // will be OFFLINE and we still allow duplicates by suffixing internal names.
    private static boolean isOfflineLike(String requestedName, UUID incomingUuid) {
        UUID offline = offlineUuidFromName(requestedName);
        return offline.equals(incomingUuid);
    }

    private static UUID offlineUuidFromName(String name) {
        String s = "OfflinePlayer:" + name;
        return UUID.nameUUIDFromBytes(s.getBytes(StandardCharsets.UTF_8));
    }

    // Make an internal name that is unique server-side but visually equivalent.
    // We default to appending a zero-width space + index.
    private String makeInternalName(String displayName, String flavorHint) {
        // Count how many of this display name are about to join / are online
        int idx = counters.merge(displayName, 1, Integer::sum) - 1;
        char ZWSP = '​';
        String suffix = (flavorHint != null ? flavorHint : "") + idx;
        return displayName + ZWSP + suffix;
    }

    // Strip our zero-width suffix for UI
    private static String toDisplay(String internalName) {
        int i = internalName.indexOf('​');
        return i >= 0 ? internalName.substring(0, i) : internalName;
    }

    @Subscribe
    public void onGameProfileRequest(GameProfileRequestEvent event) {
        String requested = event.getUsername();
        GameProfile original = event.getGameProfile();
        UUID inUuid = original.getId();

        boolean offlineLike = isOfflineLike(requested, inUuid);
        String flavor = offlineLike ? "of" : "ms";

        // Determine if the visible name is currently online; if so, ensure uniqueness
        boolean nameInUse = proxy.getAllPlayers().stream()
                .map(Player::getUsername)
                .map(DupeNamesVelocity::toDisplay)
                .anyMatch(n -> n.equalsIgnoreCase(requested));

        String internalName = nameInUse ? makeInternalName(requested, flavor) : requested;

        // Always give a deterministic internal UUID from the internal name to avoid collisions
        UUID internalUuid = offlineUuidFromName(internalName);

        // Carry over properties (textures etc.)
        List<GameProfile.Property> props = new ArrayList<>(original.getProperties());

        // Also stash the "display" name into a synthetic property for the backend plugin (fallback)
        props.add(new GameProfile.Property("dupenames_display", requested));

        GameProfile rewritten = new GameProfile(internalUuid, internalName, props);
        event.setGameProfile(rewritten);
    }

    // Optional: when a player finally logs in, tidy the counter so it doesn't balloon
    @Subscribe
    public void onLogin(LoginEvent event) {
        // Recompute how many of this display name are online (for neatness)
        String disp = toDisplay(event.getPlayer().getUsername());
        long count = proxy.getAllPlayers().stream()
                .map(Player::getUsername)
                .map(DupeNamesVelocity::toDisplay)
                .filter(n -> n.equalsIgnoreCase(disp))
                .count();
        counters.put(disp, (int) count);
    }
}
