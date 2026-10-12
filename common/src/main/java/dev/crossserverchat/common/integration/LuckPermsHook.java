package dev.crossserverchat.common.integration;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Optional LuckPerms integration.
 *
 * <p>Everything is done through reflection so the plugin has no hard dependency
 * and cannot fail to load when LuckPerms is absent (or unload first).</p>
 */
public final class LuckPermsHook {

    private static volatile boolean initialised;
    private static volatile boolean available;
    private static volatile long nextAttempt;
    private static Method getUserManager;
    private static Method getUser;
    private static Method getCachedData;
    private static Method getMetaData;
    private static Method getPrefix;
    private static Method getSuffix;
    private static Method getPrimaryGroup;
    private static Object api;

    private LuckPermsHook() {
    }

    private static synchronized void init() {
        if (initialised) {
            return;
        }
        // If an earlier attempt failed (e.g. LuckPerms loaded after us) retry
        // periodically rather than caching "unavailable" forever.
        long now = System.currentTimeMillis();
        if (now < nextAttempt) {
            return;
        }
        nextAttempt = now + 30_000L;
        try {
            Class<?> provider = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object luckPerms = provider.getMethod("get").invoke(null);

            Class<?> luckPermsClass = Class.forName("net.luckperms.api.LuckPerms");
            Class<?> userManagerClass = Class.forName("net.luckperms.api.model.user.UserManager");
            Class<?> userClass = Class.forName("net.luckperms.api.model.user.User");
            Class<?> cachedDataClass = Class.forName("net.luckperms.api.cacheddata.CachedData");
            Class<?> metaDataClass = Class.forName("net.luckperms.api.cacheddata.CachedMetaData");

            api = luckPerms;
            getUserManager = luckPermsClass.getMethod("getUserManager");
            getUser = userManagerClass.getMethod("getUser", UUID.class);
            getCachedData = userClass.getMethod("getCachedData");
            getMetaData = cachedDataClass.getMethod("getMetaData");
            getPrefix = metaDataClass.getMethod("getPrefix");
            getSuffix = metaDataClass.getMethod("getSuffix");
            getPrimaryGroup = metaDataClass.getMethod("getPrimaryGroup");
            available = true;
            initialised = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    public static boolean isAvailable() {
        init();
        return available;
    }

    public static String prefix(UUID uuid) {
        return read(uuid, getPrefix);
    }

    public static String suffix(UUID uuid) {
        return read(uuid, getSuffix);
    }

    public static String group(UUID uuid) {
        return read(uuid, getPrimaryGroup);
    }

    private static String read(UUID uuid, Method reader) {
        if (uuid == null) {
            return "";
        }
        init();
        if (!available || reader == null) {
            return "";
        }
        try {
            Object userManager = getUserManager.invoke(api);
            Object user = getUser.invoke(userManager, uuid);
            if (user == null) {
                return "";
            }
            Object cachedData = getCachedData.invoke(user);
            Object metaData = getMetaData.invoke(cachedData);
            Object value = reader.invoke(metaData);
            return value == null ? "" : value.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
