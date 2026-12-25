package com.ravlal.ravlal_gameengine;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.Display;
import android.view.View;

import com.ravlal.ravlal_gameengine.entity.Drawable;

import java.util.List;

public class GameView extends View {

    private static final long DEFAULT_FRAME_BUDGET_NANOS = 16_666_667L;

    public interface OnFrameListener {
        void onFrame();
    }

    public interface OnSizeChangedListener {
        void onSizeChanged(int width, int height);
    }

    public interface OnAttachStateListener {
        void onAttached();
        void onDetached();
    }

    private List<Drawable> mDrawables;
    private volatile boolean mAutoInvalidate = false;
    private volatile OnFrameListener mFrameListener;
    private volatile OnSizeChangedListener mSizeChangedListener;
    private volatile OnAttachStateListener mAttachStateListener;
    private volatile long mFrameBudgetNanos = DEFAULT_FRAME_BUDGET_NANOS;

    public GameView(Context context) {
        super(context);
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public GameView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setDrawables(List<Drawable> drawables) {
        mDrawables = drawables;
    }

    public void setOnFrameListener(OnFrameListener listener) {
        mFrameListener = listener;
    }

    public void setOnSizeChangedListener(OnSizeChangedListener listener) {
        mSizeChangedListener = listener;
    }

    public void setOnAttachStateListener(OnAttachStateListener listener) {
        mAttachStateListener = listener;
    }

    public long getFrameBudgetNanos() {
        return mFrameBudgetNanos;
    }

    private void updateFrameBudget() {
        Display display = getDisplay();
        if (display != null) {
            float refreshRate = display.getRefreshRate();
            if (refreshRate >= 30f && refreshRate <= 144f) {
                mFrameBudgetNanos = (long) (1_000_000_000.0 / refreshRate);
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateFrameBudget();
        OnAttachStateListener listener = mAttachStateListener;
        if (listener != null) {
            listener.onAttached();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateFrameBudget();
        OnSizeChangedListener listener = mSizeChangedListener;
        if (listener != null) {
            listener.onSizeChanged(w, h);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            updateFrameBudget();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        mAutoInvalidate = false;
        OnAttachStateListener listener = mAttachStateListener;
        if (listener != null) {
            listener.onDetached();
        }
        super.onDetachedFromWindow();
    }

    public void setAutoInvalidate(boolean autoInvalidate) {
        mAutoInvalidate = autoInvalidate;
        if (autoInvalidate) {
            postInvalidateOnAnimation();
        }
    }

    public void draw() {
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        List<Drawable> drawables = mDrawables;
        if (drawables != null) {
            synchronized (drawables) {
                int size = drawables.size();
                if (size > 0) {
                    sortDrawablesByLayer(drawables, size);
                    for (int i = 0; i < size; i++) {
                        Drawable d = drawables.get(i);
                        if (d.isVisible()) {
                            d.draw(canvas);
                        }
                    }
                }
            }
        }
        OnFrameListener listener = mFrameListener;
        if (listener != null) {
            listener.onFrame();
        }
        if (mAutoInvalidate) {
            postInvalidateOnAnimation();
        }
    }

    // Stable insertion sort: O(N) with zero allocations when already sorted by layer.
    private static void sortDrawablesByLayer(List<Drawable> drawables, int size) {
        for (int i = 1; i < size; i++) {
            Drawable key = drawables.get(i);
            int keyLayer = key.getLayer();
            int j = i - 1;
            if (drawables.get(j).getLayer() <= keyLayer) {
                continue;
            }
            while (j >= 0 && drawables.get(j).getLayer() > keyLayer) {
                drawables.set(j + 1, drawables.get(j));
                j--;
            }
            drawables.set(j + 1, key);
        }
    }

}
