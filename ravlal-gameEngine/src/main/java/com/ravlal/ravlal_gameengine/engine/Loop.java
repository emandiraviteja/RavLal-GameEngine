package com.ravlal.ravlal_gameengine.engine;

import java.util.concurrent.locks.LockSupport;

public abstract class Loop extends Thread implements Loopable {

    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final long MAX_ELAPSED_MILLIS = 50L;

    protected final GameEngine mGameEngine;

    private volatile boolean mIsRunning;
    private volatile boolean mIsPause;

    private final Object mLock = new Object();

    public Loop(GameEngine gameEngine) {
        mGameEngine = gameEngine;
    }

    @Override
    public void run() {
        long previousTimeNanos = System.nanoTime();
        long residualNanos = 0L;

        while (true) {
            synchronized (mLock) {
                if (!mIsRunning) {
                    break;
                }
                if (mIsPause) {
                    while (mIsPause && mIsRunning) {
                        try {
                            mLock.wait();
                        } catch (InterruptedException e) {
                            // Re-check mIsPause and mIsRunning
                        }
                    }
                    if (!mIsRunning) {
                        break;
                    }
                    previousTimeNanos = System.nanoTime();
                    residualNanos = 0L;
                }
            }
            long currentTimeNanos = System.nanoTime();
            long elapsedNanos = (currentTimeNanos - previousTimeNanos) + residualNanos;
            previousTimeNanos = currentTimeNanos;
            if (elapsedNanos < 0L) {
                elapsedNanos = 0L;
            }

            long elapsedTimeMillis = elapsedNanos / NANOS_PER_MILLI;
            residualNanos = elapsedNanos % NANOS_PER_MILLI;

            if (elapsedTimeMillis > MAX_ELAPSED_MILLIS) {
                elapsedTimeMillis = MAX_ELAPSED_MILLIS;
                residualNanos = 0L;
            }

            onLoopUpdate(elapsedTimeMillis);
        }
    }

    @Override
    public void startLoop() {
        synchronized (mLock) {
            if (mIsRunning || getState() != State.NEW) {
                return;
            }
            mIsRunning = true;
            mIsPause = false;
        }
        start();
    }

    @Override
    public void stopLoop() {
        synchronized (mLock) {
            mIsRunning = false;
            mIsPause = false;
            mLock.notifyAll();
        }
        LockSupport.unpark(this);
    }

    @Override
    public void pauseLoop() {
        synchronized (mLock) {
            if (!mIsRunning) {
                return;
            }
            mIsPause = true;
        }
        LockSupport.unpark(this);
    }

    @Override
    public void resumeLoop() {
        synchronized (mLock) {
            if (mIsPause) {
                mIsPause = false;
                mLock.notifyAll();
            }
        }
    }

    @Override
    public boolean isRunning() {
        return mIsRunning;
    }

    @Override
    public boolean isPaused() {
        return mIsPause;
    }

}
