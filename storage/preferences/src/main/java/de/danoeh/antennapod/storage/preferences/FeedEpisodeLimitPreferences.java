package de.danoeh.antennapod.storage.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;

public final class FeedEpisodeLimitPreferences {
    public static final int UNLIMITED = 0;
    private static final String PREF_PREFIX = "prefFeedEpisodeLimit_";

    private FeedEpisodeLimitPreferences() {
    }

    public static int getLimit(Context context, long feedId) {
        return PreferenceManager.getDefaultSharedPreferences(context).getInt(PREF_PREFIX + feedId, UNLIMITED);
    }

    public static void setLimit(Context context, long feedId, int limit) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putInt(PREF_PREFIX + feedId, limit).apply();
    }

    public static void clearAll(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith(PREF_PREFIX)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }
}
