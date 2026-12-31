package com.franix.banhamer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public class BanHammerPlugin extends JavaPlugin implements Listener {

    private NamespacedKey banHammerKey;

    @Override
    public void onEnable() {
        // Создаём уникальный ключ для метки банхаммера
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

        // Создаём булаву
        ItemStack hammer = new ItemStack(Material.MACE);
        ItemMeta meta = hammer.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§c§l☠ Банхаммер ☠");
            // Добавляем скрытую метку, чтобы отличать его от обычной булавы
            meta.getPersistentDataContainer().set(banHammerKey, PersistentDataType.BYTE, (byte) 1);
            hammer.setItemMeta(meta);
        }

        // Выдаём игроку
        player.getInventory().addItem(hammer);
        player.sendMessage("§6§l[Банхаммер] §aВы получили свой инструмент правосудия!");
        
        return true;
    }

    @EventHandler
    public void onPlayerHit(EntityDamageByEntityEvent event) {
        // Проверяем, что ударил игрок
        if (!(event.getDamager() instanceof Player damager)) return;
        
        // Проверяем, что удар получен другим игроком
        if (!(event.getEntity() instanceof Player target)) return;

        // Получаем предмет в главной руке ударившего
        ItemStack item = damager.getInventory().getItemInMainHand();
        
        // Проверяем, есть ли у предмета метка банхаммера
        if (item.hasItemMeta()) {
            Byte isHammer = item.getItemMeta().getPersistentDataContainer().get(banHammerKey, PersistentDataType.BYTE);
            
            if (isHammer != null && isHammer == 1) {
                // ЭТО БАНХАММЕР!
                
                // Отменяем урон (чтобы игрок не умер, а просто был забанен)
                event.setCancelled(true);

                // Имя цели
                String targetName = target.getName();

                // Выполняем команду бана от имени консоли
                // Можно добавить причину, например: "ban <ник> Использование банхаммера"
                String banCommand = "ban " + targetName + " §cИспользование банхаммера";
                
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), banCommand);

                // Сообщения
                damager.sendMessage("§6§l[Банхаммер] §aИгрок §e" + targetName + " §aбыл успешно забанен!");
                
                // (Опционально) сообщение в чат, что админ забанил игрока
                // Bukkit.broadcastMessage("§c§l[!] §e" + damager.getName() + " §cзабанил игрока §e" + targetName + " §cс помощью Банхаммера!");
            }
        }
    }
}
