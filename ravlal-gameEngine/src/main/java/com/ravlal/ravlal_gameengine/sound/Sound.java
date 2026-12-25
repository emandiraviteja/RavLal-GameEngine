package com.ravlal.ravlal_gameengine.sound;

import android.media.SoundPool;
import android.os.SystemClock;

import java.util.concurrent.atomic.AtomicLong;

public class Sound {

    private static final long MIN_TIMEOUT = 50L;

    private final int mSoundPoolId;

    private final AtomicLong mLastPlayTime = new AtomicLong(0L);

    public Sound(int soundPoolId) {
        mSoundPoolId = soundPoolId;
    }

    public int getSoundPoolId() {
        return mSoundPoolId;
    }

    public void play(SoundPool soundPool) {
        if (soundPool == null || mSoundPoolId <= 0) {
            return;
        }
        // Monotonic clock avoids permanent suppression on wall-clock jumps.
        long currentTime = SystemClock.elapsedRealtime();
        long last = mLastPlayTime.get();
        if (currentTime - last > MIN_TIMEOUT && mLastPlayTime.compareAndSet(last, currentTime)) {
            // Left volume, Right volume, priority (0 = lowest), loop (0 = no), rate (1.0 = normal)
            soundPool.play(mSoundPoolId, 1.0f, 1.0f, 0, 0, 1.0f);
        }
    }

}
