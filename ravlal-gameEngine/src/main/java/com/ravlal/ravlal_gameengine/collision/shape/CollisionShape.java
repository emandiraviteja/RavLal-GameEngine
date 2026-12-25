package com.ravlal.ravlal_gameengine.collision.shape;

import android.graphics.Rect;

public abstract class CollisionShape implements ShapeCollidable {

    private static final int SAFE_COORD_LIMIT = Integer.MAX_VALUE / 4;

    private final int mCollisionShapeWidth;
    private final int mCollisionShapeHeight;

    private final Rect mBounds = new Rect(-1, -1, -1, -1);

    protected CollisionShape(int collisionShapeWidth, int collisionShapeHeight) {
        mCollisionShapeWidth = Math.max(0, collisionShapeWidth);
        mCollisionShapeHeight = Math.max(0, collisionShapeHeight);
    }

    @Override
    public Rect getCollisionBounds() {
        return mBounds;
    }

    @Override
    public void setCollisionBoundsPosition(int x, int y) {
        int clampedX = Math.max(-SAFE_COORD_LIMIT, Math.min(SAFE_COORD_LIMIT, x));
        int clampedY = Math.max(-SAFE_COORD_LIMIT, Math.min(SAFE_COORD_LIMIT, y));
        int halfW = mCollisionShapeWidth / 2;
        int halfH = mCollisionShapeHeight / 2;
        mBounds.set(clampedX - halfW, clampedY - halfH, clampedX + halfW, clampedY + halfH);
    }

    public void release() {
    }

}
