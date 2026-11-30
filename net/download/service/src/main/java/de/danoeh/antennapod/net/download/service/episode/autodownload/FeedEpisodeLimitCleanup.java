package de.danoeh.antennapod.net.download.service.episode.autodownload;

import android.content.Context;
import android.util.Log;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import de.danoeh.antennapod.model.feed.FeedItem;
import de.danoeh.antennapod.model.feed.FeedItemFilter;
import de.danoeh.antennapod.model.feed.SortOrder;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.database.DBWriter;
import de.danoeh.antennapod.storage.preferences.FeedEpisodeLimitPreferences;
import de.danoeh.antennapod.storage.preferences.PlaybackPreferences;

public class FeedEpisodeLimitCleanup {
    private static final String TAG = "FeedEpisodeLimitCleanup";

    private FeedEpisodeLimitCleanup() {
    }

    public static synchronized void performCleanup(Context context, long protectedMediaId) {
        List<FeedItem> downloadedItems = DBReader.getEpisodes(0, Integer.MAX_VALUE,
                new FeedItemFilter(FeedItemFilter.DOWNLOADED), SortOrder.DATE_NEW_OLD);
        long playingMediaId = PlaybackPreferences.getCurrentlyPlayingFeedMediaId();
        Map<Long, Integer> keptPerFeed = new HashMap<>();
        int deleted = 0;
        for (FeedItem item : downloadedItems) {
            if (!item.hasMedia() || !item.getMedia().isDownloaded()
                    || item.getFeed() == null || item.getFeed().isLocalFeed()) {
                continue;
            }
            int limit = FeedEpisodeLimitPreferences.getLimit(context, item.getFeed().getDownloadUrl());
            if (limit <= FeedEpisodeLimitPreferences.UNLIMITED) {
                continue;
            }
            Integer kept = keptPerFeed.get(item.getFeedId());
            int keptCount = kept == null ? 0 : kept;
            if (keptCount < limit) {
                keptPerFeed.put(item.getFeedId(), keptCount + 1);
                continue;
            }
            long mediaId = item.getMedia().getId();
            if (item.isTagged(FeedItem.TAG_FAVORITE) || mediaId == playingMediaId || mediaId == protectedMediaId) {
                continue;
            }
            try {
                DBWriter.deleteFeedMediaOfItem(context, item.getMedia()).get();
                if (item.isTagged(FeedItem.TAG_QUEUE)) {
                    DBWriter.removeQueueItem(context, false, item).get();
                }
                deleted++;
            } catch (InterruptedException | ExecutionException e) {
                Log.e(TAG, Log.getStackTraceString(e));
            }
        }
        Log.i(TAG, "Deleted " + deleted + " episodes exceeding the per-podcast limit");
    }
}
