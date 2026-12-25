package com.ravlal.ravlal_gameengine.collision.shape;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;

public class BitmapCollisionShape extends CollisionShape {

    private Bitmap mCollisionBitmap;
    private final int mMaskWidth;
    private final int mMaskHeight;
    private final boolean[] mFilledMask;

    public BitmapCollisionShape(Bitmap bitmap, int width, int height) {
        super(width, height);
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        if (bitmap == null || bitmap.isRecycled()) {
            mCollisionBitmap = null;
            mMaskWidth = 0;
            mMaskHeight = 0;
            mFilledMask = new boolean[0];
            return;
        }
        mCollisionBitmap = getBitmap(bitmap, safeW, safeH);
        mMaskWidth = mCollisionBitmap.getWidth();
        mMaskHeight = mCollisionBitmap.getHeight();
        int[] pixels = new int[mMaskWidth * mMaskHeight];
        mCollisionBitmap.getPixels(pixels, 0, mMaskWidth, 0, 0, mMaskWidth, mMaskHeight);
        mFilledMask = new boolean[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            mFilledMask[i] = Color.alpha(pixels[i]) != 0;
        }
    }

    private Bitmap getBitmap(Bitmap sourceBitmap, int width, int height) {
        // Create an empty canvas
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        // Draw a yellow bitmap on canvas
        Paint paint = new Paint();
        paint.setColorFilter(new PorterDuffColorFilter(Color.YELLOW, PorterDuff.Mode.SRC_ATOP));
        canvas.drawBitmap(sourceBitmap, null, new Rect(0, 0, width, height), paint);
        return bitmap;
    }

    @Override
    public Bitmap getCollisionBitmap() {
        return mCollisionBitmap;
    }

    public int getMaskWidth() {
        return mMaskWidth;
    }

    public int getMaskHeight() {
        return mMaskHeight;
    }

    public boolean[] getFilledMask() {
        return mFilledMask;
    }

    @Override
    public void release() {
        if (mCollisionBitmap != null && !mCollisionBitmap.isRecycled()) {
            mCollisionBitmap.recycle();
        }
        mCollisionBitmap = null;
    }

}
