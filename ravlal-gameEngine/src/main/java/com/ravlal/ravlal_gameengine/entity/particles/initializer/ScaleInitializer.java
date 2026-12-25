package com.ravlal.ravlal_gameengine.entity.particles.initializer;

import com.ravlal.ravlal_gameengine.entity.particles.Particle;

import java.util.Random;

public class ScaleInitializer implements ParticleInitializer {

    private final float mInitialValue;
    private final float mFinalValue;
    private final long mStartDelay;

    public ScaleInitializer(float initialValue, float finalValue, long startDelay) {
        mInitialValue = initialValue;
        mFinalValue = finalValue;
        mStartDelay = startDelay;
    }

    @Override
    public void initParticle(Particle particle, Random random) {
        particle.mScale = mInitialValue;
        long span = particle.mDuration - mStartDelay;
        particle.mScaleSpeed = (span > 0L) ? (mFinalValue - mInitialValue) / span : 0f;
        particle.mScaleStartDelay = Math.max(0L, mStartDelay);
    }

}
