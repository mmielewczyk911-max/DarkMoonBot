package pl.darkmoon.bot.service;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.BotData;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Asynchroniczne pobieranie, buforowanie i nakładanie skinów na encje Mannequin oraz głowy w GUI.
 */
public final class SkinService {

    private static final class CachedProfile {
        final PlayerProfile profile;
        final long expiresAtMillis;

        CachedProfile(PlayerProfile profile, long expiresAtMillis) {
            this.profile = profile;
            this.expiresAtMillis = expiresAtMillis;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }

    private final DarkMoonBotPlugin plugin;
    private final Map<String, CachedProfile> cache = new ConcurrentHashMap<>();

    public SkinService(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void clearCache() {
        cache.clear();
    }

    public CompletableFuture<Boolean> applySkinAsync(BotData bot, Mannequin mannequin) {
        if (bot == null || mannequin == null || !mannequin.isValid()) {
            return CompletableFuture.completedFuture(false);
        }

        // Jeśli zapisano surowe tekstury Base64 w bots.yml, używamy ich natychmiast bez zapytań HTTP
        if (bot.getSkinTextureValue() != null && !bot.getSkinTextureValue().isBlank()) {
            PlayerProfile direct = buildTextureProfile(bot.getId(), bot.getSkinTextureValue(), bot.getSkinTextureSignature());
            mannequin.setProfile(ResolvableProfile.resolvableProfile(direct));
            return CompletableFuture.completedFuture(true);
        }

        String skinName = bot.getSkin();
        if (skinName == null || skinName.isBlank()) {
            skinName = plugin.getConfigManager().getDefaultSkin();
        }

        String cacheKey = skinName.toLowerCase();
        CachedProfile cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            mannequin.setProfile(ResolvableProfile.resolvableProfile(cached.profile));
            return CompletableFuture.completedFuture(true);
        }

        if (!plugin.getConfigManager().isSkinAutoFetch()) {
            return CompletableFuture.completedFuture(false);
        }

        final String targetSkin = skinName;
        PlayerProfile pendingProfile = Bukkit.createProfile(targetSkin);

        return pendingProfile.update().handle((updated, error) -> {
            if (error != null || updated == null || !updated.hasTextures()) {
                if (plugin.getConfigManager().isDebug() && error != null) {
                    plugin.getLogger().log(Level.FINE, "Błąd pobierania skina: " + targetSkin, error);
                }
                return null;
            }
            return updated;
        }).thenApplyAsync(resolved -> {
            if (resolved == null) {
                return false;
            }
            long ttlMillis = plugin.getConfigManager().getSkinCacheMinutes() * 60_000L;
            cache.put(cacheKey, new CachedProfile(resolved, System.currentTimeMillis() + ttlMillis));

            // Zapisanie surowych tekstur przyspiesza przyszłe restarty serwera
            for (ProfileProperty prop : resolved.getProperties()) {
                if ("textures".equals(prop.getName())) {
                    bot.setSkinTextureValue(prop.getValue());
                    bot.setSkinTextureSignature(prop.getSignature());
                    break;
                }
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (mannequin.isValid()) {
                    mannequin.setProfile(ResolvableProfile.resolvableProfile(resolved));
                }
            });
            return true;
        });
    }

    public ItemStack createBotHeadIcon(BotData bot) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) {
            return head;
        }

        if (bot.getSkinTextureValue() != null && !bot.getSkinTextureValue().isBlank()) {
            meta.setPlayerProfile(buildTextureProfile(bot.getId(), bot.getSkinTextureValue(), bot.getSkinTextureSignature()));
        } else if (bot.getSkin() != null && !bot.getSkin().isBlank()) {
            CachedProfile cached = cache.get(bot.getSkin().toLowerCase());
            if (cached != null) {
                meta.setPlayerProfile(cached.profile);
            } else {
                meta.setPlayerProfile(Bukkit.createProfile(bot.getSkin()));
            }
        }
        head.setItemMeta(meta);
        return head;
    }

    private PlayerProfile buildTextureProfile(String name, String value, String signature) {
        UUID deterministicId = UUID.nameUUIDFromBytes(("DarkMoonBot:" + name).getBytes(StandardCharsets.UTF_8));
        PlayerProfile profile = Bukkit.createProfile(deterministicId, name.length() > 16 ? name.substring(0, 16) : name);
        profile.setProperty(new ProfileProperty("textures", value, signature));
        return profile;
    }
}
