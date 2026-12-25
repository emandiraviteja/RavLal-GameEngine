package com.ravlal.ravlal_gameengine.collision.shape;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

public class CircleCollisionShape extends CollisionShape {

    private final int mWidth;
    private final int mHeight;
    private Bitmap mCollisionBitmap;

    public CircleCollisionShape(int width, int height) {
        super(width, height);
        mWidth = width;
        mHeight = height;
    }

    private Bitmap getBitmap(int width, int height) {
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        // Create an empty canvas
        Bitmap bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        // Draw a yellow circle on canvas
        Paint paint = new Paint();
        paint.setColor(Color.YELLOW);
        canvas.drawCircle(safeW / 2f, safeH / 2f, Math.min(safeW, safeH) / 2f, paint);
        return bitmap;
    }

    @Override
    public Bitmap getCollisionBitmap() {
        if (mCollisionBitmap == null || mCollisionBitmap.isRecycled()) {
            mCollisionBitmap = getBitmap(mWidth, mHeight);
        }
        return mCollisionBitmap;
    }

    @Override
    public void release() {
        if (mCollisionBitmap != null && !mCollisionBitmap.isRecycled()) {
            mCollisionBitmap.recycle();
        }
        mCollisionBitmap = null;
    }

}
