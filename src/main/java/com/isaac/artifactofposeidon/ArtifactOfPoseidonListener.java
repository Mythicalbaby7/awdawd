package com.isaac.artifactofposeidon;

import org.bukkit.Color;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;

import java.time.Duration;

public class ArtifactOfPoseidonListener implements Listener, CommandExecutor {

    private static final int COOLDOWN_TICKS = 500; // 25s
    private static final int RESISTANCE_DURATION_TICKS = 300; // 15s
    private static final int RESISTANCE_AMPLIFIER = 1; // Resistance II

    private final NamespacedKey itemTagKey;

    public ArtifactOfPoseidonListener(ArtifactOfPoseidon plugin) {
        this.itemTagKey = new NamespacedKey(plugin, "artifact_of_poseidon");
    }

    public ItemStack createArtifact() {
        ItemStack artifact = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = artifact.getItemMeta();

        meta.displayName(
                Component.text("Artifact of Poseidon")
                        .color(NamedTextColor.AQUA)
                        .decorate(TextDecoration.BOLD)
                        .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(java.util.List.of(
                Component.text("Right-click to invoke the sea's protection.")
                        .color(NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Grants Resistance for 15 seconds.")
                        .color(NamedTextColor.DARK_AQUA)
                        .decoration(TextDecoration.ITALIC, false)
        ));

        meta.getPersistentDataContainer().set(itemTagKey, PersistentDataType.BYTE, (byte) 1);

        artifact.setItemMeta(meta);
        return artifact;
    }

    private boolean isArtifact(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        Byte tag = meta.getPersistentDataContainer().get(itemTagKey, PersistentDataType.BYTE);
        return tag != null && tag == (byte) 1;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        var leftover = player.getInventory().addItem(createArtifact());
        if (!leftover.isEmpty()) {
            player.getWorld().dropItemNaturally(player.getLocation(), createArtifact());
        }
        player.sendMessage(Component.text("You have received the Artifact of Poseidon.")
                .color(NamedTextColor.AQUA));
        return true;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack inHand = event.getItem();
        if (!isArtifact(inHand)) return;

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        event.setCancelled(true);

        if (player.hasCooldown(Material.HEART_OF_THE_SEA)) {
            player.sendActionBar(
                    Component.text("Poseidon has not yet renewed his blessing...")
                            .color(NamedTextColor.RED)
            );
            return;
        }

        activate(player);
        player.setCooldown(Material.HEART_OF_THE_SEA, COOLDOWN_TICKS);
    }

    private void activate(Player player) {
        World world = player.getWorld();
        Location loc = player.getLocation();

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.RESISTANCE, RESISTANCE_DURATION_TICKS, RESISTANCE_AMPLIFIER, false, true, true));

        // Reuse the vanilla totem pop animation/sound as the base of the effect
        player.playEffect(EntityEffect.TOTEM_RESURRECT);

        // Layer on oceanic/trident sounds for a Poseidon-flavored activation
        world.playSound(loc, Sound.BLOCK_CONDUIT_ACTIVATE, 1.0f, 1.4f);
        world.playSound(loc, Sound.ITEM_TRIDENT_RETURN, 1.0f, 0.8f);
        world.playSound(loc, Sound.ENTITY_DOLPHIN_SPLASH, 1.0f, 1.0f);

        // Ring of aqua particles around the player, like a shockwave from the sea
        double radius = 1.4;
        int points = 28;
        for (int i = 0; i < points; i++) {
            double angle = (2 * Math.PI * i) / points;
            double x = loc.getX() + radius * Math.cos(angle);
            double z = loc.getZ() + radius * Math.sin(angle);
            Location particleLoc = new Location(world, x, loc.getY() + 0.1, z);
            world.spawnParticle(
                    Particle.DUST, particleLoc, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(Color.fromRGB(0, 140, 255), 1.3f));
        }
        world.spawnParticle(Particle.SPLASH, loc.clone().add(0, 1, 0), 40, 0.6, 0.6, 0.6, 0.05);
        world.spawnParticle(Particle.DOLPHIN, loc.clone().add(0, 1, 0), 15, 0.5, 0.5, 0.5, 0.1);

        Title title = Title.title(
                Component.text("Poseidon's Blessing").color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD),
                Component.text("Resistance granted").color(NamedTextColor.DARK_AQUA),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
        );
        player.showTitle(title);
    }
}
