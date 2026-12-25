package com.ravlal.ravlal_gameengine.engine;

import java.util.concurrent.locks.LockSupport;

/**
 * @deprecated {@link GameEngine} drives rendering via Choreographer VSYNC on {@link com.ravlal.ravlal_gameengine.GameView}.
 */
@Deprecated
public class DrawLoop extends Loop {

    private static final long FRAME_BUDGET_NANOS = 16_666_667L;   // 60 fps

    public DrawLoop(GameEngine gameEngine) {
        super(gameEngine);
    }

    @Override
    public void onLoopUpdate(long elapsedMillis) {
        long frameStartNanos = System.nanoTime();
        mGameEngine.draw();

        long remainingNanos = FRAME_BUDGET_NANOS - (System.nanoTime() - frameStartNanos);
        if (remainingNanos > 0L) {
            LockSupport.parkNanos(remainingNanos);
        }
    }

}
