package de.danoeh.antennapod.playback.service;

import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.media3.common.C;
import androidx.media3.common.DeviceInfo;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import de.danoeh.antennapod.model.feed.FeedMedia;
import de.danoeh.antennapod.playback.base.MediaItemAdapter;

import java.util.concurrent.ExecutionException;

public class PlaybackServiceStarter {
    private static final long RELEASE_TIMEOUT_MS = 10000;
    private final Context context;
    private final FeedMedia media;
    private long startPositionMs = C.TIME_UNSET;

    public PlaybackServiceStarter(Context context, FeedMedia media) {
        this.context = context;
        this.media = media;
    }

    public PlaybackServiceStarter withStartPosition(long startPositionMs) {
        this.startPositionMs = startPositionMs;
        return this;
    }

    public void start() {
        bindUntilPlaying(controller -> {
            if (controller.getCurrentMediaItem() != null
                    && ("" + media.getId()).equals(controller.getCurrentMediaItem().mediaId)) {
                controller.play();
                if (startPositionMs != C.TIME_UNSET) {
                    controller.seekTo(startPositionMs);
                }
                return;
            }
            if (!controller.isPlaying() && controller.getDeviceInfo().playbackType
                    == DeviceInfo.PLAYBACK_TYPE_REMOTE) {
                controller.play(); // Casting somehow does not play when not quickly starting the old episode
            }
            controller.setMediaItem(MediaItemAdapter.fromMediaIdStub(media.getId()), startPositionMs);
            controller.prepare();
            controller.play();
        });
    }

    private void bindUntilPlaying(Consumer<MediaController> consumer) {
        SessionToken sessionToken = new SessionToken(context,
                new ComponentName(context, Media3PlaybackService.class));
        ListenableFuture<MediaController> controllerFuture =
                new MediaController.Builder(context, sessionToken).buildAsync();
        controllerFuture.addListener(() -> {
            MediaController controller;
            try {
                controller = controllerFuture.get();
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
                return;
            }
            Handler handler = new Handler(controller.getApplicationLooper());
            Runnable release = new Runnable() {
                private boolean released = false;

                @Override
                public void run() {
                    if (released) {
                        return;
                    }
                    released = true;
                    handler.removeCallbacks(this);
                    controller.release();
                }
            };
            controller.addListener(new Player.Listener() {
                @Override
                public void onIsPlayingChanged(boolean isPlaying) {
                    if (isPlaying) {
                        release.run();
                    }
                }

                @Override
                public void onPlaybackStateChanged(int playbackState) {
                    if (playbackState == Player.STATE_ENDED) {
                        release.run();
                    }
                }

                @Override
                public void onPlayerError(@NonNull PlaybackException error) {
                    release.run();
                }
            });
            try {
                consumer.accept(controller);
            } catch (RuntimeException e) {
                release.run();
                throw e;
            }
            if (controller.isPlaying() || !controller.getPlayWhenReady()) {
                release.run();
            } else {
                handler.postDelayed(release, RELEASE_TIMEOUT_MS);
            }
        }, MoreExecutors.directExecutor());
    }
}
