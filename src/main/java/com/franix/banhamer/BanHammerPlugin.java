package com.franix.banhamer;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.UUID;

public class BanHammerPlugin extends JavaPlugin implements Listener {

    private NamespacedKey banHammerKey;
    
    // Кулдаун, чтобы случайно не забанить кого-то дважды
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 2000; // 2 секунды

    @Override
    public void onEnable() {
        saveDefaultConfig();
        banHammerKey = new NamespacedKey(this, "is_ban_hammer");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("§6§l[Flowersssun-banhamer] §aПлагин активирован!");
    }

    @Override
    public void onDisable() {
        getLogger().info("§6§l[Flowersssun-banhamer] §cПлагин деактивирован!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cЭту команду может использовать только игрок!");
            return true;
        }

        if (!player.hasPermission("banhamer.use")) {
            player.sendMessage("§cУ вас нет прав для использования этой команды!");
            return true;
        }

        ItemStack hammer = new ItemStack(Material.MACE);
        ItemMeta meta = hammer.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§c§l☠ Банхаммер ☠");
            meta.getPersistentDataContainer().set(banHammerKey, PersistentDataType.BYTE, (byte) 1);
            hammer.setItemMeta(meta);
        }

        player.getInventory().addItem(hammer);
        player.sendMessage("§6§l[Банхаммер] §aВы получили свой инструмент правосудия!");
        player.sendMessage("§7Наведите булаву на игрока и нажмите §eПКМ §7для наказания.");
        
        return true;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEntityEvent event) {
        // Проверяем, что кликнул игрок
        if (!(event.getRightClicked() instanceof Player target)) return;
        
        Player damager = event.getPlayer();

        // Получаем предмет в главной руке
        ItemStack item = damager.getInventory().getItemInMainHand();
        
        // Проверяем, есть ли у предмета метка банхаммера
        if (!item.hasItemMeta()) return;
        
        Byte isHammer = item.getItemMeta().getPersistentDataContainer().get(banHammerKey, PersistentDataType.BYTE);
        if (isHammer == null || isHammer != 1) return;

        // Проверка кулдауна
        long now = System.currentTimeMillis();
        Long lastUse = cooldowns.get(damager.getUniqueId());
        if (lastUse != null && now - lastUse < COOLDOWN_MS) {
            long remaining = (COOLDOWN_MS - (now - lastUse)) / 1000;
            damager.sendMessage("§c[Банхаммер] §7Подождите ещё §e" + remaining + " сек§7.");
            return;
        }
        cooldowns.put(damager.getUniqueId(), now);

        // ЭТО БАНХАММЕР! Отменяем стандартное взаимодействие
        event.setCancelled(true);

        // Получаем никнейм цели
        String targetName = target.getName();

        // Читаем команду из конфига и заменяем {player}
        String rawCommand = getConfig().getString("ban-command", "ban {player} Нарушение правил");
        String finalCommand = rawCommand.replace("{player}", targetName);

        // Выполняем команду от имени консоли
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand);

        // Отправляем сообщение админу
        String rawMessage = getConfig().getString("success-message", "&6[Банхаммер] &aИгрок &e{player} &aнаказан!");
        String finalMessage = ChatColor.translateAlternateColorCodes('&', rawMessage).replace("{player}", targetName);
        damager.sendMessage(finalMessage);

        // Проигрываем звук
        String soundName = getConfig().getString("success-sound", "");
        if (!soundName.isEmpty()) {
            try {
                Sound sound = Sound.valueOf(soundName.toUpperCase());
                damager.playSound(damager.getLocation(), sound, 1.0f, 1.0f);
                // Также проигрываем звук жертве (чтобы было эффектнее)
                target.playSound(target.getLocation(), Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.0f, 0.5f);
            } catch (IllegalArgumentException e) {
                getLogger().warning("Неверное название звука в конфиге: " + soundName);
            }
        }
    }
}
