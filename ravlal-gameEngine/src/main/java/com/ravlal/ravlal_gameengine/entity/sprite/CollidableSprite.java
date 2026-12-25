package com.ravlal.ravlal_gameengine.entity.sprite;

import android.graphics.Canvas;

import com.ravlal.ravlal_gameengine.Game;
import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.CollisionType;
import com.ravlal.ravlal_gameengine.collision.shape.ShapeCollidable;

public abstract class CollidableSprite extends Sprite implements Collidable {

    private CollisionType mCollisionType = CollisionType.ACTIVE;
    private ShapeCollidable mCollisionShape;

    protected CollidableSprite(Game game, int drawableId) {
        super(game, drawableId);
    }

    protected CollidableSprite(Game game, int drawableId, int maxDimensionPx) {
        super(game, drawableId, maxDimensionPx);
    }

    @Override
    public CollisionType getCollisionType() {
        return mCollisionType;
    }

    @Override
    public void setCollisionType(CollisionType type) {
        mCollisionType = type;
    }

    @Override
    public ShapeCollidable getCollisionShape() {
        return mCollisionShape;
    }

    @Override
    public void setCollisionShape(ShapeCollidable shapeCollidable) {
        mCollisionShape = shapeCollidable;
    }

    @Override
    public void onCollision(Collidable otherObject) {
    }

    @Override
    public void onPostUpdate(long elapsedMillis) {
        if (mCollisionShape == null) {
            return;
        }
        float centerX = mX + mWidth * 0.5f;
        float centerY = mY + mHeight * 0.5f;
        if (!Float.isFinite(centerX) || !Float.isFinite(centerY)) {
            return;
        }
        // We align the collision shape to center of sprite
        mCollisionShape.setCollisionBoundsPosition((int) centerX, (int) centerY);
    }

    @Override
    public void draw(Canvas canvas) {
        if (Game.getDebugMode()) {
            if (getCollisionType() != CollisionType.NONE && mCollisionShape != null) {
                android.graphics.Bitmap cb = mCollisionShape.getCollisionBitmap();
                if (cb != null && !cb.isRecycled()) {
                    // Draw collision shape on screen
                    canvas.drawBitmap(cb, null, mCollisionShape.getCollisionBounds(), null);
                }
            }
        }
        super.draw(canvas);
    }

}
