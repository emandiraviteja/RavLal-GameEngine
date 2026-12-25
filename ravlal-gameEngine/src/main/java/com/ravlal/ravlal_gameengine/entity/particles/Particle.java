package com.ravlal.ravlal_gameengine.entity.particles;

import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite;

public class Particle extends Sprite {

    private final ParticleSystem mParent;

    public float mSpeedX;
    public float mSpeedY;
    public float mRotationSpeed;
    public float mScaleSpeed;
    public float mAlphaSpeed;

    public float mAccelerationX;
    public float mAccelerationY;

    public long mDuration;
    public long mScaleStartDelay;
    public long mAlphaStartDelay;
    private long mTotalTime;

    public Particle(ParticleSystem particleSystem, Game game, int drawableId) {
        super(game, drawableId);
        mParent = particleSystem;
    }

    public void activate(float x, float y, int layer) {
        mX = x - mWidth / 2f;
        mY = y - mHeight / 2f;
        mLayer = layer;
        mTotalTime = 0;
        addToGame();
    }

    void resetState() {
        mSpeedX = 0f;
        mSpeedY = 0f;
        mRotationSpeed = 0f;
        mScaleSpeed = 0f;
        mAlphaSpeed = 0f;
        mAccelerationX = 0f;
        mAccelerationY = 0f;
        mRotation = 0f;
        mScale = 1f;
        mAlpha = 255f;
        mDuration = 0L;
        mScaleStartDelay = 0L;
        mAlphaStartDelay = 0L;
        mTotalTime = 0L;
    }

    @Override
    public void onRemove() {
        mParent.returnToPool(this);
    }

    @Override
    public void onUpdate(long elapsedMillis) {
        if (elapsedMillis <= 0L) {
            return;
        }
        mTotalTime += elapsedMillis;
        if (mTotalTime >= mDuration) {
            // Remove from engine and return it to the pool
            removeFromGame();
        } else {
            updateParticle(elapsedMillis);
        }
    }

    private void updateParticle(long elapsedMillis) {
        if (Float.isFinite(mSpeedX)) {
            mX += mSpeedX * elapsedMillis;
        }
        if (Float.isFinite(mSpeedY)) {
            mY += mSpeedY * elapsedMillis;
        }
        if (Float.isFinite(mAccelerationX)) {
            mSpeedX += mAccelerationX * elapsedMillis;
        }
        if (Float.isFinite(mAccelerationY)) {
            mSpeedY += mAccelerationY * elapsedMillis;
        }
        if (Float.isFinite(mRotationSpeed)) {
            mRotation += mRotationSpeed * elapsedMillis;
        }

        // Update alpha after delay time
        if (mTotalTime >= mAlphaStartDelay && Float.isFinite(mAlphaSpeed)) {
            mAlpha += mAlphaSpeed * elapsedMillis;
            if (!Float.isFinite(mAlpha) || mAlpha < 0f) {
                mAlpha = 0f;
            } else if (mAlpha > 255f) {
                mAlpha = 255f;
            }
        }

        // Update scale after delay time
        if (mTotalTime >= mScaleStartDelay && Float.isFinite(mScaleSpeed)) {
            mScale += mScaleSpeed * elapsedMillis;
            if (!Float.isFinite(mScale) || mScale < 0f) {
                mScale = 0f;
            }
        }
    }

}
