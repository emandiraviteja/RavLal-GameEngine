package com.ravlal.ravlal_gameengine.entity.particles.initializer;

import com.ravlal.ravlal_gameengine.entity.particles.Particle;

import java.util.Random;

public class AlphaInitializer implements ParticleInitializer {

    private final float mInitialValue;
    private final float mFinalValue;
    private final long mStartDelay;

    public AlphaInitializer(float initialValue, float finalValue, long startDelay) {
        mInitialValue = initialValue;
        mFinalValue = finalValue;
        mStartDelay = startDelay;
    }

    @Override
    public void initParticle(Particle particle, Random random) {
        particle.mAlpha = mInitialValue;
        long span = particle.mDuration - mStartDelay;
        particle.mAlphaSpeed = (span > 0L) ? (mFinalValue - mInitialValue) / span : 0f;
        particle.mAlphaStartDelay = Math.max(0L, mStartDelay);
    }

}
