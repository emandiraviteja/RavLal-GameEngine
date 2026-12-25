package com.ravlal.ravlal_gameengine.entity.sprite;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;

import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.entity.Drawable;
import com.ravlal.ravlal_gameengine.entity.GameObject;

public abstract class Sprite extends GameObject implements Drawable {

    protected final float mPixelFactor;

    public Bitmap mBitmap;
    public int mWidth;
    public int mHeight;
    public float mX;
    public float mY;
    public int mLayer;
    public float mRotation;
    public float mScale = 1;
    public float mAlpha = 255;
    public boolean mIsVisible = true;

    private final Matrix mMatrix = new Matrix();
    private final Paint mPaint = new Paint();
    private final RectF mDrawRect = new RectF();
    private float mBitmapScaleX;
    private float mBitmapScaleY;

    protected Sprite(Game game, int drawableId) {
        super(game);
        mPixelFactor = game.getPixelFactor();
        setSpriteBitmap(drawableId);
    }

    protected Sprite(Game game, int drawableId, int maxDimensionPx) {
        super(game);
        mPixelFactor = game.getPixelFactor();
        setSpriteBitmapSampled(drawableId, maxDimensionPx);
    }

    protected Bitmap getBitmapFromId(int drawableId) {
        return mGame.getBitmap(drawableId);
    }

    public void setSpriteBitmap(int drawableId) {
        mBitmap = getBitmapFromId(drawableId);
        mWidth = (int) (mBitmap.getWidth() * mPixelFactor);
        mHeight = (int) (mBitmap.getHeight() * mPixelFactor);
        mBitmapScaleX = mPixelFactor;
        mBitmapScaleY = mPixelFactor;
    }

    /**
     * Loads a subsampled bitmap without density upscaling while preserving the sprite's
     * logical size (raw drawable dimensions * mPixelFactor).
     */
    public void setSpriteBitmapSampled(int drawableId, int maxDimensionPx) {
        mBitmap = mGame.getBitmap(drawableId, maxDimensionPx);
        int[] rawSize = mGame.getRawDrawableSize(drawableId);
        int rawW = rawSize[0] > 0 ? rawSize[0] : mBitmap.getWidth();
        int rawH = rawSize[1] > 0 ? rawSize[1] : mBitmap.getHeight();
        mWidth = (int) (rawW * mPixelFactor);
        mHeight = (int) (rawH * mPixelFactor);
        mBitmapScaleX = mBitmap.getWidth() > 0 ? (mWidth / (float) mBitmap.getWidth()) : mPixelFactor;
        mBitmapScaleY = mBitmap.getHeight() > 0 ? (mHeight / (float) mBitmap.getHeight()) : mPixelFactor;
    }

    @Override
    public void draw(Canvas canvas) {
        Bitmap bitmap = mBitmap;
        float alphaVal = mAlpha;
        float scaleVal = mScale;
        float x = mX;
        float y = mY;
        float rotation = mRotation;
        int w = mWidth;
        int h = mHeight;
        if (bitmap == null || bitmap.isRecycled()
                || !Float.isFinite(alphaVal) || !Float.isFinite(scaleVal)
                || !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(rotation)
                || alphaVal <= 0f || scaleVal <= 0f || w <= 0 || h <= 0) {
            return;
        }

        int alpha = Math.min(255, Math.max(0, (int) alphaVal));
        if (rotation == 0f && scaleVal == 1f) {
            if (x > canvas.getWidth()
                    || y > canvas.getHeight()
                    || x < -w
                    || y < -h) {
                return;
            }
            mDrawRect.set(x, y, x + w, y + h);
            if (alpha < 255) {
                if (mPaint.getAlpha() != alpha) {
                    mPaint.setAlpha(alpha);
                }
                canvas.drawBitmap(bitmap, null, mDrawRect, mPaint);
            } else {
                canvas.drawBitmap(bitmap, null, mDrawRect, null);
            }
            return;
        }

        float halfW = w * 0.5f;
        float halfH = h * 0.5f;
        float drawHalfW = halfW * scaleVal;
        float drawHalfH = halfH * scaleVal;
        float bound = (rotation == 0f)
                ? Math.max(drawHalfW, drawHalfH)
                : Math.max(drawHalfW, drawHalfH) * 1.42f;
        float cx = x + halfW;
        float cy = y + halfH;
        if (cx - bound > canvas.getWidth()
                || cy - bound > canvas.getHeight()
                || cx + bound < 0f
                || cy + bound < 0f) {
            return;
        }

        float scaleFactorX = mBitmapScaleX * scaleVal;
        float scaleFactorY = mBitmapScaleY * scaleVal;
        float translateFactor = (1 - scaleVal) / 2;
        mMatrix.reset();
        mMatrix.postScale(scaleFactorX, scaleFactorY);
        mMatrix.postTranslate(x + translateFactor * w, y + translateFactor * h);
        mMatrix.postRotate(rotation, cx, cy);
        if (mPaint.getAlpha() != alpha) {
            mPaint.setAlpha(alpha);
        }
        canvas.drawBitmap(bitmap, mMatrix, mPaint);
    }

    @Override
    public void addToGame() {
        mIsVisible = true;
        super.addToGame();
    }

    @Override
    public void removeFromGame() {
        mIsVisible = false;
        super.removeFromGame();
    }

    @Override
    public int getLayer() {
        return mLayer;
    }

    @Override
    public boolean isVisible() {
        return mIsVisible;
    }

}
