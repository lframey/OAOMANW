package com.example.dupenames.paper;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerProfile;

public final class DupeNamesPaper extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("DupeNamesPaper enabled");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        String internal = p.getName();
        String visible = stripZeroWidthSuffix(internal);

        // Если Velocity прокинул свойство dupenames_display — используем его как видимый ник
        try {
            PlayerProfile profile = p.getPlayerProfile();
            for (PlayerProfile.Property prop : profile.getProperties()) {
                if ("dupenames_display".equals(prop.getName())) {
                    String val = prop.getValue();
                    if (val != null && !val.isBlank()) {
                        visible = val;
                    }
                    break;
                }
            }
        } catch (Throwable ignored) {
            // безопасно игнорируем, оставляем visible как есть
        }

        // Применяем отображаемые имена
        p.setPlayerListName(visible);
        p.displayName(Component.text(visible));
    }

    private static String stripZeroWidthSuffix(String s) {
        // Ищем U+200B (zero-width space)
        int i = s.indexOf('\u200B');
        if (i >= 0) return s.substring(0, i);

        // На всякий случай — если IDE вставила реальный символ при копировании
        int j = s.indexOf('​'); // <- сюда IDE может подставить сам символ
        return j >= 0 ? s.substring(0, j) : s;
    }
}
