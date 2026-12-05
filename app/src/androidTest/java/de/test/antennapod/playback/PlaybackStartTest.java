package de.test.antennapod.playback;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.ActivityTestRule;
import de.danoeh.antennapod.activity.MainActivity;
import de.danoeh.antennapod.model.feed.FeedMedia;
import de.danoeh.antennapod.playback.service.PlaybackServiceInterface;
import de.danoeh.antennapod.playback.service.PlaybackServiceStarter;
import de.test.antennapod.ui.UITestUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class PlaybackStartTest {
    private static final String TAG = "PlaybackStartTest";
    private static final long TIMEOUT_MS = 20000;
    private UITestUtils uiTestUtils;
    private Context context;
    @Rule
    public ActivityTestRule<MainActivity> activityRule = new ActivityTestRule<>(MainActivity.class, false, false);

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        uiTestUtils = new UITestUtils(context);
        uiTestUtils.setMediaFileName("30sec.mp3");
        uiTestUtils.setup();
        uiTestUtils.addLocalFeedData(true);
        activityRule.launchActivity(new Intent());
        Thread.sleep(2000);
    }

    @After
    public void tearDown() throws Exception {
        uiTestUtils.tearDown();
    }

    @Test
    public void testPlaybackStartsLocal() throws Exception {
        FeedMedia media = uiTestUtils.hostedFeeds.get(0).getItems().get(0).getMedia();
        assertTrue(runAndWait(media));
    }

    private boolean runAndWait(FeedMedia media) throws InterruptedException {
        Log.i(TAG, "REPRO start media id=" + media.getId() + " url=" + media.getLocalFileUrl());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
                () -> new PlaybackServiceStarter(context, media).start());
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < TIMEOUT_MS) {
            if (PlaybackServiceInterface.isPlaying) {
                Log.i(TAG, "REPRO playing after " + (System.currentTimeMillis() - start) + " ms");
                Thread.sleep(3000);
                Log.i(TAG, "REPRO still playing after 3s: " + PlaybackServiceInterface.isPlaying);
                return PlaybackServiceInterface.isPlaying;
            }
            Thread.sleep(250);
        }
        Log.i(TAG, "REPRO not playing after " + TIMEOUT_MS + " ms");
        return false;
    }
}
