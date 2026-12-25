package com.ravlal.ravlal_gameengine.engine;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;

public class UpdateLoop extends Loop {

    private static final long DEFAULT_FRAME_BUDGET_NANOS = 16_666_667L;
    private static final int REFRESH_CHECK_INTERVAL = 120;

    private final AtomicBoolean mVsyncSignaled = new AtomicBoolean(false);
    private volatile long mFrameBudgetNanos = DEFAULT_FRAME_BUDGET_NANOS;
    private int mTickCount = 0;

    public UpdateLoop(GameEngine gameEngine) {
        super(gameEngine);
        refreshFrameBudget();
    }

    public void onVsync() {
        mVsyncSignaled.set(true);
        LockSupport.unpark(this);
    }

    private void refreshFrameBudget() {
        long budget = mGameEngine.getFrameBudgetNanos();
        if (budget > 0L) {
            mFrameBudgetNanos = budget;
        }
    }

    @Override
    public void onLoopUpdate(long elapsedMillis) {
        if (++mTickCount >= REFRESH_CHECK_INTERVAL) {
            mTickCount = 0;
            refreshFrameBudget();
        }

        long frameStartNanos = System.nanoTime();
        mVsyncSignaled.set(false);
        mGameEngine.update(elapsedMillis);

        long deadlineNanos = frameStartNanos + mFrameBudgetNanos;
        while (!mVsyncSignaled.get() && isRunning() && !isPaused()) {
            long remainingNanos = deadlineNanos - System.nanoTime();
            if (remainingNanos <= 0L) {
                break;
            }
            LockSupport.parkNanos(remainingNanos);
        }
    }

}
