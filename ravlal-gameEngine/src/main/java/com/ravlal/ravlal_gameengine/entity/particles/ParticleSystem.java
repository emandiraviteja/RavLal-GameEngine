package com.ravlal.ravlal_gameengine.entity.particles;

import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.GameObject;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.AccelerationXInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.AccelerationYInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.AlphaInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.DurationInitialize;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.ParticleInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.RotationInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.RotationSpeedInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.ScaleInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.SpeedAngleInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.SpeedXInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.SpeedYInitializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ParticleSystem extends GameObject {

    public static final int RATE_LOW = 10;
    public static final int RATE_NORMAL = 20;
    public static final int RATE_HIGH = 50;

    private final float mPixelFactor;
    private final Random mRandom;

    private final List<ParticleInitializer> mInitializers = new ArrayList<>();
    private final List<Particle> mParticlePool = new ArrayList<>();

    private float mEmissionX;
    private float mEmissionY;
    private float mEmissionMinX;
    private float mEmissionMaxX;
    private float mEmissionMinY;
    private float mEmissionMaxY;
    private int mLayer;

    private final Object mStateLock = new Object();
    private volatile long mTimePerParticles = 1000 / RATE_NORMAL;
    private volatile long mDuration;
    private long mCurrentDuration;
    private long mTotalTime;

    private volatile boolean mIsEmitting;

    public ParticleSystem(Game game, int[] drawableIds, int size) {
        super(game);
        mPixelFactor = game.getPixelFactor();
        mRandom = game.getRandom();
        if (drawableIds == null || drawableIds.length == 0 || size <= 0) {
            return;
        }
        // We add them to the pool now
        for (int i = 0; i < size; i++) {
            // Generate a random int from [0, length - 1]
            int random = mRandom.nextInt(drawableIds.length);
            mParticlePool.add(new Particle(this, game, drawableIds[random]));
        }
    }

    public ParticleSystem(Game game, int drawableId, int size) {
        this(game, new int[]{drawableId}, size);
    }

    public ParticleSystem setLayer(int layer) {
        mLayer = layer;
        return this;
    }

    public ParticleSystem setDuration(long duration) {
        mDuration = duration;
        return this;
    }

    public ParticleSystem setDurationPerParticle(long duration) {
        mInitializers.add(new DurationInitialize(duration));
        return this;
    }

    public ParticleSystem setEmissionRate(int particlesPerSecond) {
        if (particlesPerSecond <= 0) {
            mTimePerParticles = Long.MAX_VALUE;
        } else {
            mTimePerParticles = Math.max(1L, 1000L / particlesPerSecond);
        }
        return this;
    }

    public ParticleSystem setEmissionPosition(float x, float y) {
        mEmissionX = x;
        mEmissionY = y;
        return this;
    }

    public ParticleSystem setEmissionPositionX(float x) {
        mEmissionX = x;
        return this;
    }

    public ParticleSystem setEmissionPositionY(float y) {
        mEmissionY = y;
        return this;
    }

    public ParticleSystem setEmissionRangeX(float minX, float maxX) {
        mEmissionMinX = minX;
        mEmissionMaxX = maxX;
        return this;
    }

    public ParticleSystem setEmissionRangeY(float minY, float maxY) {
        mEmissionMinY = minY;
        mEmissionMaxY = maxY;
        return this;
    }

    public ParticleSystem setSpeedAngle(float speedMin, float speedMax) {
        mInitializers.add(new SpeedAngleInitializer(speedMin * mPixelFactor,
                speedMax * mPixelFactor, 0, 360));
        return this;
    }

    public ParticleSystem setSpeedAngle(float speedMin, float speedMax, int minAngle, int maxAngle) {
        mInitializers.add(new SpeedAngleInitializer(speedMin * mPixelFactor,
                speedMax * mPixelFactor, minAngle, maxAngle));
        return this;
    }

    public ParticleSystem setSpeedX(float speedX) {
        mInitializers.add(new SpeedXInitializer(speedX * mPixelFactor, speedX * mPixelFactor));
        return this;
    }

    public ParticleSystem setSpeedX(float speedMinX, float speedMaxX) {
        mInitializers.add(new SpeedXInitializer(speedMinX * mPixelFactor, speedMaxX * mPixelFactor));
        return this;
    }

    public ParticleSystem setSpeedY(float speedY) {
        mInitializers.add(new SpeedYInitializer(speedY * mPixelFactor, speedY * mPixelFactor));
        return this;
    }

    public ParticleSystem setSpeedY(float speedMinY, float speedMaxY) {
        mInitializers.add(new SpeedYInitializer(speedMinY * mPixelFactor, speedMaxY * mPixelFactor));
        return this;
    }

    public ParticleSystem setAccelerationX(float accelerateX) {
        mInitializers.add(new AccelerationXInitializer(accelerateX * mPixelFactor, accelerateX * mPixelFactor));
        return this;
    }

    public ParticleSystem setAccelerationX(float minAccelerateX, float maxAccelerateX) {
        mInitializers.add(new AccelerationXInitializer(minAccelerateX * mPixelFactor, maxAccelerateX * mPixelFactor));
        return this;
    }

    public ParticleSystem setAccelerationY(float accelerateY) {
        mInitializers.add(new AccelerationYInitializer(accelerateY * mPixelFactor, accelerateY * mPixelFactor));
        return this;
    }

    public ParticleSystem setAccelerationY(float minAccelerateY, float maxAccelerateY) {
        mInitializers.add(new AccelerationYInitializer(minAccelerateY * mPixelFactor, maxAccelerateY * mPixelFactor));
        return this;
    }

    public ParticleSystem setInitialRotation(int minAngle, int maxAngle) {
        mInitializers.add(new RotationInitializer(minAngle, maxAngle));
        return this;
    }

    public ParticleSystem setRotationSpeed(float minRotationSpeed, float maxRotationSpeed) {
        mInitializers.add(new RotationSpeedInitializer(minRotationSpeed, maxRotationSpeed));
        return this;
    }

    public ParticleSystem setAlpha(float initialValue, float finalValue) {
        mInitializers.add(new AlphaInitializer(initialValue, finalValue, 0));
        return this;
    }

    public ParticleSystem setAlpha(float initialValue, float finalValue, long startDelay) {
        mInitializers.add(new AlphaInitializer(initialValue, finalValue, startDelay));
        return this;
    }

    public ParticleSystem setScale(float initialValue, float finalValue) {
        mInitializers.add(new ScaleInitializer(initialValue, finalValue, 0));
        return this;
    }

    public ParticleSystem setScale(float initialValue, float finalValue, long startDelay) {
        mInitializers.add(new ScaleInitializer(initialValue, finalValue, startDelay));
        return this;
    }

    public ParticleSystem addInitializer(ParticleInitializer initializer) {
        mInitializers.add(initializer);
        return this;
    }

    public ParticleSystem clearInitializers() {
        mInitializers.clear();
        return this;
    }

    public void emit() {
        synchronized (mStateLock) {
            mIsEmitting = true;
            mTotalTime = 0;
            mCurrentDuration = 0;
        }
    }

    public void stopEmit() {
        synchronized (mStateLock) {
            mIsEmitting = false;
        }
    }

    public void oneShot(float x, float y, int numParticles) {
        stopEmit();
        for (int i = 0; i < numParticles; i++) {
            if (!addOneParticle(x, y)) {
                break;
            }
        }
    }

    @Override
    public void onUpdate(long elapsedMillis) {
        if (elapsedMillis <= 0L) {
            return;
        }
        int emitCount = 0;
        synchronized (mStateLock) {
            if (!mIsEmitting) {
                return;
            }
            mTotalTime += elapsedMillis;
            long interval = mTimePerParticles;
            while (interval > 0L && mTotalTime >= interval) {
                emitCount++;
                mTotalTime -= interval;
            }
            if (mDuration > 0L) {
                mCurrentDuration += elapsedMillis;
                if (mCurrentDuration >= mDuration) {
                    mIsEmitting = false;
                    mCurrentDuration = 0;
                }
            }
        }
        for (int i = 0; i < emitCount; i++) {
            updatePosition();
            if (!addOneParticle(mEmissionX, mEmissionY)) {
                synchronized (mStateLock) {
                    mTotalTime = 0L;
                }
                break;
            }
        }
    }

    private boolean addOneParticle(float x, float y) {
        Particle p;
        synchronized (mParticlePool) {
            if (mParticlePool.isEmpty()) {
                return false;
            }
            p = mParticlePool.remove(mParticlePool.size() - 1);
        }
        p.resetState();
        int size = mInitializers.size();
        // Run DurationInitialize first so alpha/scale speeds never depend on builder call order.
        for (int i = 0; i < size; i++) {
            ParticleInitializer init = mInitializers.get(i);
            if (init instanceof DurationInitialize) {
                init.initParticle(p, mRandom);
            }
        }
        for (int i = 0; i < size; i++) {
            ParticleInitializer init = mInitializers.get(i);
            if (!(init instanceof DurationInitialize)) {
                init.initParticle(p, mRandom);
            }
        }
        p.activate(x, y, mLayer);
        return true;
    }

    private void updatePosition() {
        if (mEmissionMinX != mEmissionMaxX) {
            // Generate random emit x position
            mEmissionX = mRandom.nextFloat() * (mEmissionMaxX - mEmissionMinX) + mEmissionMinX;
        }
        if (mEmissionMinY != mEmissionMaxY) {
            // Generate random emit Y position
            mEmissionY = mRandom.nextFloat() * (mEmissionMaxY - mEmissionMinY) + mEmissionMinY;
        }
    }

    public void returnToPool(Particle particle) {
        if (particle == null) {
            return;
        }
        synchronized (mParticlePool) {
            int size = mParticlePool.size();
            for (int i = 0; i < size; i++) {
                if (mParticlePool.get(i) == particle) {
                    return;
                }
            }
            mParticlePool.add(particle);
        }
    }

}
