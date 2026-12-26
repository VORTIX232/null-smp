package eu.dzstudio.projectnull;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.stream.Collectors;

public final class ProjectNullPlugin extends JavaPlugin implements CommandExecutor, TabCompleter {
    private final Map<String, LinkedHashSet<UUID>> groups = new LinkedHashMap<>();
    private final Map<String, UUID> leaders = new HashMap<>();
    private NamespacedKey markerKey;
    private BukkitTask ticker;

    @Override public void onEnable() {
        saveDefaultConfig();
        markerKey = new NamespacedKey(this, "projectnull_npc");
        if (getConfig().getBoolean("settings.remove-leftovers-on-start", true)) removeTaggedEntities();
        Objects.requireNonNull(getCommand("nullnpc")).setExecutor(this);
        Objects.requireNonNull(getCommand("nullnpc")).setTabCompleter(this);
        long period = Math.max(2, getConfig().getLong("settings.update-period-ticks", 10));
        ticker = Bukkit.getScheduler().runTaskTimer(this, this::tickGroups, period, period);
        getLogger().info("Project Null SMP enabled. Server-side NPC marker mode is active.");
    }

    @Override public void onDisable() {
        if (ticker != null) ticker.cancel();
        if (getConfig().getBoolean("settings.remove-on-disable", true)) removeTaggedEntities();
        groups.clear(); leaders.clear();
    }

    private void removeTaggedEntities() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) for (Entity entity : world.getEntities()) {
            if (entity.getPersistentDataContainer().has(markerKey, PersistentDataType.BYTE)) {
                entity.remove(); removed++;
            }
        }
        if (removed > 0) getLogger().info("Removed " + removed + " leftover Project Null NPC marker(s).");
    }

    private int countNpcs() { return groups.values().stream().mapToInt(Set::size).sum(); }
    private boolean isAdmin(CommandSender sender) { return sender.hasPermission("projectnull.admin"); }
    private void msg(CommandSender s, String text) { s.sendMessage(ChatColor.AQUA + "[ProjectNull] " + ChatColor.GRAY + text); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("help")) { help(sender); return true; }
        String action = a[0].toLowerCase(Locale.ROOT);
        if (action.equals("list")) { list(sender); return true; }
        if (!isAdmin(sender)) { msg(sender, "You need projectnull.admin for that command."); return true; }
        switch (action) {
            case "create" -> create(sender, a);
            case "follow" -> follow(sender, a);
            case "stop" -> stop(sender, a);
            case "delete" -> delete(sender, a);
            case "clear" -> clear(sender);
            case "reload" -> { reloadConfig(); msg(sender, "Configuration reloaded."); }
            default -> help(sender);
        }
        return true;
    }

    private void create(CommandSender sender, String[] a) {
        if (!(sender instanceof Player player)) { msg(sender, "Run this command in-game."); return; }
        if (a.length < 3) { msg(sender, "Usage: /nullnpc create <group> <name>"); return; }
        int max = Math.max(1, getConfig().getInt("settings.max-npcs", 20));
        if (countNpcs() >= max) { msg(sender, "NPC limit reached (" + max + "). Change settings.max-npcs in config.yml."); return; }
        String group = clean(a[1]); String name = ChatColor.translateAlternateColorCodes('&', String.join(" ", Arrays.copyOfRange(a, 2, a.length)));
        if (group.isBlank() || name.isBlank() || name.length() > 48) { msg(sender, "Invalid group or name (max 48 characters)."); return; }
        Location loc = player.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        ArmorStand npc = player.getWorld().spawn(loc, ArmorStand.class, stand -> {
            stand.setCustomName(name); stand.setCustomNameVisible(getConfig().getBoolean("settings.name-visible", true));
            stand.setVisible(true); stand.setGravity(false); stand.setArms(true); stand.setBasePlate(false);
            stand.setPersistent(true); stand.getPersistentDataContainer().set(markerKey, PersistentDataType.BYTE, (byte) 1);
            stand.setCanPickupItems(false); stand.setInvulnerable(true);
        });
        groups.computeIfAbsent(group, k -> new LinkedHashSet<>()).add(npc.getUniqueId());
        msg(sender, "Created NPC '" + name + "' in group '" + group + "'. Total: " + countNpcs() + "/" + max + ".");
    }

    private void follow(CommandSender sender, String[] a) {
        if (a.length != 3) { msg(sender, "Usage: /nullnpc follow <group> <player>"); return; }
        String group = clean(a[1]); Player target = Bukkit.getPlayerExact(a[2]);
        if (target == null) { msg(sender, "That player is not online."); return; }
        if (!groups.containsKey(group) || groups.get(group).isEmpty()) { msg(sender, "Group not found or empty."); return; }
        leaders.put(group, target.getUniqueId()); msg(sender, "Group '" + group + "' is following " + target.getName() + ".");
    }

    private void stop(CommandSender sender, String[] a) {
        if (a.length != 2) { msg(sender, "Usage: /nullnpc stop <group|all>"); return; }
        if (a[1].equalsIgnoreCase("all")) { leaders.clear(); msg(sender, "All NPC movement stopped."); }
        else { leaders.remove(clean(a[1])); msg(sender, "Stopped group '" + a[1] + "'."); }
    }

    private void delete(CommandSender sender, String[] a) {
        if (a.length != 2) { msg(sender, "Usage: /nullnpc delete <group>"); return; }
        String group = clean(a[1]); LinkedHashSet<UUID> ids = groups.remove(group); leaders.remove(group);
        if (ids == null) { msg(sender, "Group not found."); return; }
        int removed = removeIds(ids); msg(sender, "Deleted group '" + group + "' (" + removed + " NPCs).");
    }

    private void clear(CommandSender sender) {
        int removed = 0; for (Set<UUID> ids : groups.values()) removed += removeIds(ids);
        groups.clear(); leaders.clear(); removeTaggedEntities(); msg(sender, "Emergency stop: all NPCs removed (" + removed + ").");
    }

    private int removeIds(Collection<UUID> ids) { int n = 0; for (UUID id : ids) { Entity e = Bukkit.getEntity(id); if (e != null) { e.remove(); n++; } } return n; }

    private void tickGroups() {
        double range = Math.max(2, getConfig().getDouble("settings.follow-range", 12));
        double speed = Math.max(0.05, Math.min(0.5, getConfig().getDouble("settings.follow-speed", 0.18)));
        Iterator<Map.Entry<String, UUID>> it = leaders.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next(); Player target = Bukkit.getPlayer(entry.getValue());
            if (target == null || !target.isOnline()) { it.remove(); continue; }
            Set<UUID> ids = groups.get(entry.getKey()); if (ids == null) { it.remove(); continue; }
            int index = 0;
            for (UUID id : ids) {
                Entity entity = Bukkit.getEntity(id); if (!(entity instanceof ArmorStand npc) || !npc.isValid()) continue;
                double angle = (2 * Math.PI * index++) / Math.max(1, ids.size());
                Vector offset = new Vector(Math.cos(angle) * 2.2, 0, Math.sin(angle) * 2.2);
                Location desired = target.getLocation().clone().add(offset); desired.setY(target.getLocation().getY());
                if (!npc.getWorld().equals(target.getWorld())) continue;
                Vector delta = desired.toVector().subtract(npc.getLocation().toVector());
                double distance = delta.length();
                if (distance > range) continue; // Never chase across long distances or worlds.
                if (distance > 0.35) {
                    Vector step = delta.normalize().multiply(Math.min(speed, distance));
                    Location next = npc.getLocation().add(step); next.setYaw(target.getLocation().getYaw());
                    if (npc.getWorld().getBlockAt(next).isPassable() && npc.getWorld().getBlockAt(next.clone().add(0, 1, 0)).isPassable()) npc.teleport(next);
                }
            }
        }
    }

    private void list(CommandSender sender) {
        msg(sender, "NPCs: " + countNpcs() + "/" + getConfig().getInt("settings.max-npcs", 20));
        if (groups.isEmpty()) { msg(sender, "No groups yet."); return; }
        groups.forEach((name, ids) -> msg(sender, name + " — " + ids.stream().filter(id -> Bukkit.getEntity(id) != null).count() + " NPC(s)" + (leaders.containsKey(name) ? " [following]" : " [stopped]")));
    }

    private void help(CommandSender sender) {
        msg(sender, "/nullnpc list"); msg(sender, "/nullnpc create <group> <name>");
        msg(sender, "/nullnpc follow <group> <online-player>"); msg(sender, "/nullnpc stop <group|all>");
        msg(sender, "/nullnpc delete <group>"); msg(sender, "/nullnpc clear — emergency stop + remove all");
        msg(sender, "/nullnpc reload");
    }

    private String clean(String input) { return input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", ""); }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] a) {
        if (a.length == 1) return Arrays.asList("help", "list", "create", "follow", "stop", "delete", "clear", "reload").stream().filter(x -> x.startsWith(a[0].toLowerCase(Locale.ROOT))).collect(Collectors.toList());
        if (a.length == 2 && Arrays.asList("follow", "stop", "delete").contains(a[0].toLowerCase(Locale.ROOT))) return new ArrayList<>(groups.keySet());
        if (a.length == 3 && a[0].equalsIgnoreCase("follow")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        return Collections.emptyList();
    }
}
