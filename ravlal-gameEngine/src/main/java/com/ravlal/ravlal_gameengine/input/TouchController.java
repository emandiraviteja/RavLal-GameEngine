package com.ravlal.ravlal_gameengine.input;

import android.view.MotionEvent;
import android.view.View;

public class TouchController implements View.OnTouchListener {

    private static final int INVALID_POINTER_ID = -1;

    public volatile float mXDown, mYDown;   // Player press/drag position

    public volatile float mXUp, mYUp;   // Player release position

    public volatile boolean mTouching;

    private volatile boolean mTapPending;

    private int mActivePointerId = INVALID_POINTER_ID;

    protected void onActionDown() {
        mTouching = true;
    }

    protected void onActionMove() {
        mTouching = true;
    }

    protected void onActionUp() {
        mTouching = false;
    }

    /** Returns true once for each completed ACTION_DOWN, even if released before the next tick. */
    public boolean consumeTap() {
        if (mTapPending) {
            mTapPending = false;
            return true;
        }
        return false;
    }

    public void reset() {
        mActivePointerId = INVALID_POINTER_ID;
        mTouching = false;
        mTapPending = false;
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                mActivePointerId = event.getPointerId(0);
                mXDown = clampCoord(event.getX(0), view.getWidth());
                mYDown = clampCoord(event.getY(0), view.getHeight());
                mTapPending = true;
                onActionDown();
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                int index = findActivePointerIndex(event);
                if (index >= 0) {
                    mXDown = clampCoord(event.getX(index), view.getWidth());
                    mYDown = clampCoord(event.getY(index), view.getHeight());
                    onActionMove();
                }
                break;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int pointerIndex = event.getActionIndex();
                int pointerId = event.getPointerId(pointerIndex);
                if (pointerId == mActivePointerId) {
                    int newIndex = (pointerIndex == 0) ? 1 : 0;
                    if (newIndex < event.getPointerCount()) {
                        mActivePointerId = event.getPointerId(newIndex);
                        mXDown = clampCoord(event.getX(newIndex), view.getWidth());
                        mYDown = clampCoord(event.getY(newIndex), view.getHeight());
                    } else {
                        mActivePointerId = INVALID_POINTER_ID;
                        onActionUp();
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                int found = findActivePointerIndex(event);
                int index = Math.max(0, found);
                mXUp = clampCoord(event.getX(index), view.getWidth());
                mYUp = clampCoord(event.getY(index), view.getHeight());
                mActivePointerId = INVALID_POINTER_ID;
                onActionUp();
                break;
            }
        }

        return true;
    }

    private int findActivePointerIndex(MotionEvent event) {
        if (mActivePointerId == INVALID_POINTER_ID) {
            return -1;
        }
        return event.findPointerIndex(mActivePointerId);
    }

    private static float clampCoord(float value, int max) {
        if (!Float.isFinite(value)) {
            return 0f;
        }
        if (max <= 0) {
            return value;
        }
        return Math.max(0f, Math.min(value, max));
    }

}
