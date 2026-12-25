package com.ravlal.ravlal_gameengine.entity.sprite;

import android.graphics.Bitmap;

import com.ravlal.ravlal_gameengine.Game;

public abstract class AnimatedSprite extends Sprite {

    public Bitmap[] mAnimatedBitmaps;
    public int mFrame;
    public long mTimePreFrame;

    private long mTotalTime;
    private boolean mIsRunning = false;

    protected AnimatedSprite(Game game, int drawableId) {
        super(game, drawableId);
    }

    //--------------------------------------------------------
    // Methods to change state of animation
    // start, stop, resume, repeat
    //--------------------------------------------------------
    public final void startAnimation() {
        mIsRunning = true;
        mFrame = 0;
        mTotalTime = 0;
        onAnimationStart();
    }

    public final void stopAnimation() {
        mIsRunning = false;
        onAnimationStop();
    }

    public final void resumeAnimation() {
        mIsRunning = true;
        onAnimationResume();
    }

    public final void repeatAnimation() {
        mFrame = 0;
        mTotalTime = 0;
        onAnimationRepeat();
    }

    public boolean isRunning() {
        return mIsRunning;
    }
    //=================================================================================

    @Override
    public void onPreUpdate(long elapsedMillis) {
        if (!mIsRunning || mAnimatedBitmaps == null || mAnimatedBitmaps.length == 0
                || mTimePreFrame <= 0L || elapsedMillis <= 0L) {
            return;
        }
        mTotalTime += elapsedMillis;
        while (mTotalTime >= mTimePreFrame) {
            mTotalTime -= mTimePreFrame;
            if (mFrame < mAnimatedBitmaps.length - 1) {
                mFrame++;
            } else {
                long remainder = mTotalTime;
                repeatAnimation();
                mTotalTime = remainder;
            }
            if (mFrame >= 0 && mFrame < mAnimatedBitmaps.length) {
                mBitmap = mAnimatedBitmaps[mFrame];
            }
        }
    }

    protected void onAnimationStart() {
    }

    protected void onAnimationStop() {
    }

    protected void onAnimationResume() {
    }

    protected void onAnimationRepeat() {
    }

}
