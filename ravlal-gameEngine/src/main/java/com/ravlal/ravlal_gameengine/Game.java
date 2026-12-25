package com.ravlal.ravlal_gameengine;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LongSparseArray;
import android.util.SparseArray;

import com.ravlal.ravlal_gameengine.engine.GameEngine;
import com.ravlal.ravlal_gameengine.input.TouchController;
import com.ravlal.ravlal_gameengine.level.Level;
import com.ravlal.ravlal_gameengine.sound.SoundManager;
import com.ravlal.ravlal_gameengine.ui.GameActivity;

import java.util.Random;

public class Game {

    private static boolean sDebugMode = false;

    private final GameActivity mActivity;
    private final GameView mGameView;
    private final GameEngine mGameEngine;
    private int mScreenWidth;
    private int mScreenHeight;
    private final Random mRandom = new Random();
    private final SparseArray<Bitmap> mBitmapCache = new SparseArray<>();
    private final LongSparseArray<Bitmap> mSampledBitmapCache = new LongSparseArray<>();
    private final SparseArray<int[]> mRawSizeCache = new SparseArray<>();

    private TouchController mTouchController;
    private SoundManager mSoundManager;
    private Level mLevel;
    private float mPixelFactor;

    public Game(GameActivity activity, GameView gameView) {
        mActivity = activity;
        mGameView = gameView;
        mGameEngine = new GameEngine(gameView);
        mScreenWidth = gameView.getWidth();
        mScreenHeight = gameView.getHeight();
    }

    public Bitmap getBitmap(int drawableId) {
        synchronized (mBitmapCache) {
            Bitmap cached = mBitmapCache.get(drawableId);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
            Drawable drawable = mActivity.getResources().getDrawable(drawableId, mActivity.getTheme());
            Bitmap bitmap;
            if (drawable instanceof BitmapDrawable) {
                bitmap = ((BitmapDrawable) drawable).getBitmap();
            } else {
                int w = Math.max(1, drawable.getIntrinsicWidth());
                int h = Math.max(1, drawable.getIntrinsicHeight());
                bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                drawable.setBounds(0, 0, w, h);
                drawable.draw(canvas);
            }
            mBitmapCache.put(drawableId, bitmap);
            return bitmap;
        }
    }

    /**
     * Decodes a drawable without density upscaling and subsamples it so neither dimension
     * exceeds maxDimensionPx (within power-of-two bounds). Useful for oversized sprites/effects
     * to avoid GPU texture cache thrashing on high-DPI devices.
     */
    public Bitmap getBitmap(int drawableId, int maxDimensionPx) {
        if (maxDimensionPx <= 0) {
            return getBitmap(drawableId);
        }
        long cacheKey = (((long) drawableId) << 32) | (maxDimensionPx & 0xFFFFFFFFL);
        synchronized (mBitmapCache) {
            Bitmap cached = mSampledBitmapCache.get(cacheKey);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
            Resources res = mActivity.getResources();
            int[] rawSize = getRawDrawableSizeLocked(res, drawableId);
            int rawW = rawSize[0];
            int rawH = rawSize[1];
            if (rawW <= 0 || rawH <= 0) {
                return getBitmap(drawableId);
            }
            int sampleSize = 1;
            int maxRaw = Math.max(rawW, rawH);
            while ((maxRaw / (sampleSize * 2)) >= maxDimensionPx) {
                sampleSize *= 2;
            }
            if ((maxRaw / sampleSize) > (maxDimensionPx * 3) / 2) {
                sampleSize *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            opts.inSampleSize = sampleSize;
            Bitmap bitmap = BitmapFactory.decodeResource(res, drawableId, opts);
            if (bitmap == null) {
                return getBitmap(drawableId);
            }
            mSampledBitmapCache.put(cacheKey, bitmap);
            return bitmap;
        }
    }

    public int[] getRawDrawableSize(int drawableId) {
        synchronized (mBitmapCache) {
            return getRawDrawableSizeLocked(mActivity.getResources(), drawableId);
        }
    }

    private int[] getRawDrawableSizeLocked(Resources res, int drawableId) {
        int[] cached = mRawSizeCache.get(drawableId);
        if (cached != null) {
            return cached;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        bounds.inScaled = false;
        BitmapFactory.decodeResource(res, drawableId, bounds);
        int[] size = new int[]{bounds.outWidth, bounds.outHeight};
        mRawSizeCache.put(drawableId, size);
        return size;
    }

    //--------------------------------------------------------
    // Getter and Setter
    //--------------------------------------------------------
    public GameActivity getGameActivity() {
        return mActivity;
    }

    public GameEngine getGameEngine() {
        return mGameEngine;
    }

    public int getScreenWidth() {
        int liveWidth = mGameView.getWidth();
        if (liveWidth > 0) {
            mScreenWidth = liveWidth;
            return liveWidth;
        }
        return mScreenWidth;
    }

    public int getScreenHeight() {
        int liveHeight = mGameView.getHeight();
        if (liveHeight > 0) {
            mScreenHeight = liveHeight;
            return liveHeight;
        }
        return mScreenHeight;
    }

    public Random getRandom() {
        return mRandom;
    }

    public float getPixelFactor() {
        if (mPixelFactor > 0f && Float.isFinite(mPixelFactor)) {
            return mPixelFactor;
        } else {
            throw new IllegalStateException("PixelFactor must be larger than 0!");
        }
    }

    public void setPixelFactor(float basePixel) {
        if (basePixel <= 0f || !Float.isFinite(basePixel)) {
            throw new IllegalArgumentException("basePixel must be a positive finite number!");
        }
        int width = getScreenWidth();
        mScreenWidth = width;
        mScreenHeight = getScreenHeight();
        mPixelFactor = width / basePixel;
    }

    public TouchController getTouchController() {
        if (mTouchController != null) {
            return mTouchController;
        } else {
            throw new IllegalStateException("You need to initialize the TouchController!");
        }
    }

    public void setTouchController(TouchController touchController) {
        mTouchController = touchController;
        mGameView.setOnTouchListener(touchController);
    }

    public SoundManager getSoundManager() {
        if (mSoundManager != null) {
            return mSoundManager;
        } else {
            throw new IllegalStateException("You need to initialize the SoundManager!");
        }
    }

    public void setSoundManager(SoundManager soundManager) {
        mSoundManager = soundManager;
    }

    public Level getLevel() {
        if (mLevel != null) {
            return mLevel;
        } else {
            throw new IllegalStateException("You need to initialize the Level!");
        }
    }

    public void setLevel(Level level) {
        mLevel = level;
    }
    //========================================================

    //--------------------------------------------------------
    // Methods to change state of game
    // start, stop, pause, resume
    //--------------------------------------------------------
    public final void start() {
        if (mTouchController != null) {
            mTouchController.reset();
            mGameView.setOnTouchListener(mTouchController);
        }
        mGameEngine.startGame();
        onStart();
    }

    public final void stop() {
        boolean wasRunning = mGameEngine.isRunning();
        mGameEngine.stopGame();
        if (mTouchController != null) {
            mTouchController.reset();
        }
        mGameView.setOnTouchListener(null);
        synchronized (mBitmapCache) {
            mBitmapCache.clear();
            mSampledBitmapCache.clear();
            mRawSizeCache.clear();
        }
        if (wasRunning) {
            onStop();
        }
    }

    public final void pause() {
        if (mGameEngine.isRunning() && !mGameEngine.isPaused()) {
            if (mTouchController != null) {
                mTouchController.reset();
            }
            mGameEngine.pauseGame();
            onPause();
        }
    }

    public final void resume() {
        if (mGameEngine.isRunning() && mGameEngine.isPaused()) {
            if (mTouchController != null) {
                mTouchController.reset();
            }
            mGameEngine.resumeGame();
            onResume();
        }
    }

    protected void onStart() {
    }

    protected void onStop() {
    }

    protected void onPause() {
    }

    protected void onResume() {
    }
    //========================================================

    public static boolean getDebugMode() {
        return sDebugMode;
    }

    public static void setDebugMode(boolean debugMode) {
        sDebugMode = debugMode;
    }

}
