package com.ravlal.ravlal_gameengine.sound;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public abstract class SoundManager {

    private static final int MAX_STREAMS = 10;
    private static final float DEFAULT_MUSIC_VOLUME = 0.6f;

    private static final String PREFS_NAME = "prefs_sound";
    private static final String SOUNDS_PREF_KEY = "sound";
    private static final String MUSIC_PREF_KEY = "music";

    private final Context mContext;
    private final SharedPreferences mPrefs;
    private final Object mMusicLock = new Object();
    private final Object mSoundPoolLock = new Object();
    private MediaPlayer mMusicPlayer;
    private boolean mMusicPrepared;
    private boolean mMusicPaused;
    private volatile SoundPool mSoundPool;

    private final ConcurrentHashMap<SoundEvent, Sound> mSoundsMap = new ConcurrentHashMap<>();
    private final Set<Integer> mLoadedSoundIds = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<Integer> mPendingPlayIds = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private volatile boolean mSoundEnabled;
    private volatile boolean mMusicEnabled;

    protected SoundManager(Context context) {
        Context appContext = context.getApplicationContext();
        mContext = (appContext != null) ? appContext : context;
        mPrefs = mContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        mSoundEnabled = mPrefs.getBoolean(SOUNDS_PREF_KEY, true);
        mMusicEnabled = mPrefs.getBoolean(MUSIC_PREF_KEY, true);
        initSoundPool();
    }

    private void initSoundPool() {
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
        SoundPool pool = new SoundPool.Builder()
                .setAudioAttributes(audioAttributes)
                .setMaxStreams(MAX_STREAMS)
                .build();
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (status == 0) {
                mLoadedSoundIds.add(sampleId);
                if (mPendingPlayIds.remove(sampleId) && mSoundEnabled && mSoundPool == soundPool) {
                    soundPool.play(sampleId, 1.0f, 1.0f, 0, 0, 1.0f);
                }
            } else {
                mPendingPlayIds.remove(sampleId);
            }
        });
        synchronized (mSoundPoolLock) {
            mSoundPool = pool;
        }
    }

    public void reinitSoundPool() {
        synchronized (mSoundPoolLock) {
            if (mSoundPool == null) {
                initSoundPool();
            }
        }
    }

    //--------------------------------------------------------
    // Methods to change state of sound
    //--------------------------------------------------------
    public void loadSound(SoundEvent event, int soundId) {
        SoundPool pool = mSoundPool;
        if (pool == null || event == null) {
            return;
        }
        int soundPoolId = pool.load(mContext, soundId, 1);
        if (soundPoolId > 0) {
            mSoundsMap.put(event, new Sound(soundPoolId));
        }
    }

    public void unloadSound() {
        SoundPool pool;
        synchronized (mSoundPoolLock) {
            pool = mSoundPool;
            mSoundPool = null;
        }
        mSoundsMap.clear();
        mLoadedSoundIds.clear();
        mPendingPlayIds.clear();
        if (pool != null) {
            pool.setOnLoadCompleteListener(null);
            pool.release();
        }
    }

    public void playSound(SoundEvent event) {
        SoundPool pool = mSoundPool;
        if (!mSoundEnabled || pool == null || event == null) {
            return;
        }
        Sound sound = mSoundsMap.get(event);
        if (sound != null) {
            int sampleId = sound.getSoundPoolId();
            if (mLoadedSoundIds.contains(sampleId)) {
                sound.play(pool);
            } else if (sampleId > 0) {
                mPendingPlayIds.add(sampleId);
            }
        }
    }

    public void pauseAllSounds() {
        mPendingPlayIds.clear();
        SoundPool pool = mSoundPool;
        if (pool != null) {
            pool.autoPause();
        }
    }

    public void resumeAllSounds() {
        SoundPool pool = mSoundPool;
        if (pool != null) {
            pool.autoResume();
        }
    }
    //========================================================

    //--------------------------------------------------------
    // Methods to change state of music
    //--------------------------------------------------------
    public void loadMusic(int musicId) {
        boolean wasPaused;
        synchronized (mMusicLock) {
            wasPaused = mMusicPaused;
        }
        unloadMusic();
        MediaPlayer player = new MediaPlayer();
        try {
            AssetFileDescriptor afd = mContext.getResources().openRawResourceFd(musicId);
            if (afd == null) {
                player.release();
                return;
            }
            try {
                player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            } finally {
                afd.close();
            }
            player.setLooping(true);
            player.setVolume(DEFAULT_MUSIC_VOLUME, DEFAULT_MUSIC_VOLUME);
            synchronized (mMusicLock) {
                mMusicPlayer = player;
                mMusicPrepared = false;
                mMusicPaused = wasPaused;
            }
            player.setOnErrorListener((mp, what, extra) -> {
                synchronized (mMusicLock) {
                    if (mMusicPlayer == mp) {
                        mMusicPrepared = false;
                    }
                }
                return true;
            });
            player.setOnPreparedListener(mp -> {
                synchronized (mMusicLock) {
                    if (mMusicPlayer != mp) {
                        return;
                    }
                    mMusicPrepared = true;
                    if (mMusicEnabled && !mMusicPaused) {
                        try {
                            mp.start();
                        } catch (IllegalStateException ignored) {
                        }
                    }
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            player.setOnPreparedListener(null);
            player.setOnErrorListener(null);
            player.release();
            synchronized (mMusicLock) {
                if (mMusicPlayer == player) {
                    mMusicPlayer = null;
                    mMusicPrepared = false;
                }
            }
        }
    }

    public void pauseMusic() {
        synchronized (mMusicLock) {
            mMusicPaused = true;
            if (mMusicPlayer != null && mMusicPrepared && mMusicEnabled) {
                try {
                    if (mMusicPlayer.isPlaying()) {
                        mMusicPlayer.pause();
                    }
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    public void resumeMusic() {
        synchronized (mMusicLock) {
            mMusicPaused = false;
            if (mMusicPlayer != null && mMusicPrepared && mMusicEnabled) {
                try {
                    mMusicPlayer.start();
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    public void unloadMusic() {
        MediaPlayer player;
        synchronized (mMusicLock) {
            player = mMusicPlayer;
            mMusicPlayer = null;
            mMusicPrepared = false;
            mMusicPaused = false;
        }
        if (player != null) {
            player.setOnPreparedListener(null);
            player.setOnErrorListener(null);
            try {
                if (player.isPlaying()) {
                    player.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            player.release();
        }
    }
    //========================================================

    public void switchMusicState() {
        boolean enabled;
        synchronized (mMusicLock) {
            mMusicEnabled = !mMusicEnabled;
            enabled = mMusicEnabled;
            if (mMusicPlayer != null && mMusicPrepared) {
                try {
                    if (enabled) {
                        if (!mMusicPaused) {
                            mMusicPlayer.start();
                        }
                    } else if (mMusicPlayer.isPlaying()) {
                        mMusicPlayer.pause();
                    }
                } catch (IllegalStateException ignored) {
                }
            }
        }
        // Save it to preferences
        mPrefs.edit()
                .putBoolean(MUSIC_PREF_KEY, enabled)
                .apply();
    }

    public void switchSoundState() {
        boolean enabled = !mSoundEnabled;
        mSoundEnabled = enabled;
        // Save it to preferences
        mPrefs.edit()
                .putBoolean(SOUNDS_PREF_KEY, enabled)
                .apply();
    }

    public boolean getMusicState() {
        return mMusicEnabled;
    }

    public boolean getSoundState() {
        return mSoundEnabled;
    }

}
