package dev.pvpclient;

import java.util.HashSet;
import java.util.Set;

public final class ExtraKeys {
    /** translation keys of the physical keys that are down right now */
    public static final Set<String> HELD = new HashSet<>();

    public static boolean holds(String action) {
        for (String key : HELD) {
            if (action.equals(Config.INSTANCE.extraKeys.get(key))) return true;
        }
        return false;
    }
}
