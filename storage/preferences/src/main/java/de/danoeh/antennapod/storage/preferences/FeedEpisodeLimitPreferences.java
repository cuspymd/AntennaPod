package de.danoeh.antennapod.storage.preferences;

import android.content.Context;
import androidx.preference.PreferenceManager;

public final class FeedEpisodeLimitPreferences {
    public static final int UNLIMITED = 0;
    private static final String PREF_PREFIX = "prefFeedEpisodeLimit_";

    private FeedEpisodeLimitPreferences() {
    }

    public static int getLimit(Context context, String feedDownloadUrl) {
        if (feedDownloadUrl == null) {
            return UNLIMITED;
        }
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getInt(PREF_PREFIX + feedDownloadUrl, UNLIMITED);
    }

    public static void setLimit(Context context, String feedDownloadUrl, int limit) {
        if (feedDownloadUrl == null) {
            return;
        }
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putInt(PREF_PREFIX + feedDownloadUrl, limit).apply();
    }
}
