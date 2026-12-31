package com.franix.banhamer;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.UUID;

public class BanHammerPlugin extends JavaPlugin implements Listener {

    private NamespacedKey banHammerKey;
    
    // Микро-кулдаун только для ПКМ (чтобы избежать двойного срабатывания)
    private final HashMap<UUID, Long> rClickCooldowns = new HashMap<>();
    private static final long RCLICK_COOLDOWN_MS = 200; // 200мс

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
        player.sendMessage("§7Наведите булаву на игрока и нажмите §eЛКМ §7или §eПКМ §7для наказания.");
        
        return true;
    }

    // ================= ЛКМ (взмах рукой) =================
    @EventHandler
    public void onArmSwing(PlayerAnimationEvent event) {
        // Проверяем, что это именно взмах рукой (ЛКМ)
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        
        Player damager = event.getPlayer();
        ItemStack item = damager.getInventory().getItemInMainHand();
        if (!isBanHammer(item)) return;

        // Получаем игрока, на которого смотрит админ (до 5 блоков)
        Player target = getTargetPlayer(damager);
        if (target == null) return;

        // Применяем наказание
        punishPlayer(damager, target);
    }

    // ================= ПКМ (правый клик) =================
    @EventHandler
    public void onPlayerInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Player target)) return;
        
        Player damager = event.getPlayer();
        ItemStack item = damager.getInventory().getItemInMainHand();
        if (!isBanHammer(item)) return;

        // Микро-кулдаун для ПКМ (чтобы избежать двойного срабатывания в креативе)
        long now = System.currentTimeMillis();
        Long lastClick = rClickCooldowns.get(damager.getUniqueId());
        if (lastClick != null && now - lastClick < RCLICK_COOLDOWN_MS) {
            return; // Игнорируем повторный клик
        }
        rClickCooldowns.put(damager.getUniqueId(), now);

        // Отменяем стандартное взаимодействие
        event.setCancelled(true);

        // Применяем наказание
        punishPlayer(damager, target);
    }

    // ================= Получение игрока, на которого смотрит админ =================
    private Player getTargetPlayer(Player player) {
        // Используем RayTrace для определения, на кого смотрит игрок
        RayTraceResult result = player.rayTraceEntities(5, false);
        
        if (result != null && result.getHitEntity() instanceof Player target) {
            return target;
        }
        
        return null;
    }

    // ================= Проверка предмета =================
    private boolean isBanHammer(ItemStack item) {
        if (item == null || item.getType() != Material.MACE) return false;
        if (!item.hasItemMeta()) return false;
        
        Byte isHammer = item.getItemMeta().getPersistentDataContainer().get(banHammerKey, PersistentDataType.BYTE);
        return isHammer != null && isHammer == 1;
    }

    // ================= Общая логика наказания =================
    private void punishPlayer(Player damager, Player target) {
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
                target.playSound(target.getLocation(), Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.0f, 0.5f);
            } catch (IllegalArgumentException e) {
                getLogger().warning("Неверное название звука в конфиге: " + soundName);
            }
        }
    }
}
