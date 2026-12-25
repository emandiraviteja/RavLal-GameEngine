package com.ravlal.ravlal_gameengine.entity;

import android.graphics.Canvas;

import com.ravlal.ravlal_gameengine.Game;

import java.util.concurrent.atomic.AtomicBoolean;

public abstract class UIGameObject extends GameObject implements Drawable {

    private final AtomicBoolean mUIHaveChanged = new AtomicBoolean(false);

    private final Runnable mRunnable = new Runnable() {
        @Override
        public void run() {
            onDrawUI();
        }
    };

    protected UIGameObject(Game game) {
        super(game);
    }

    protected abstract void onDrawUI();

    @Override
    public void draw(Canvas canvas) {
        if (mUIHaveChanged.getAndSet(false)) {
            com.ravlal.ravlal_gameengine.ui.GameActivity activity = mGame.getGameActivity();
            if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
                android.view.View decor = activity.getWindow().getDecorView();
                decor.post(mRunnable);
            }
        }
    }

    @Override
    public int getLayer() {
        return 0;
    }

    @Override
    public boolean isVisible() {
        return mUIHaveChanged.get();
    }

    protected void drawUI() {
        mUIHaveChanged.set(true);
    }

}
