package com.ravlal.ravlal_gameengine.collision.shape;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

public class RectCollisionShape extends CollisionShape {

    private final int mWidth;
    private final int mHeight;
    private Bitmap mCollisionBitmap;

    public RectCollisionShape(int width, int height) {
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
        // Draw a yellow rectangle on canvas
        Paint paint = new Paint();
        paint.setColor(Color.YELLOW);
        canvas.drawRect(0, 0, safeW, safeH, paint);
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
