package com.ravlal.ravlal_gameengine.collision.algorithm;

import android.graphics.Rect;

import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.CollisionType;
import com.ravlal.ravlal_gameengine.engine.GameEngine;

import java.util.ArrayList;
import java.util.List;

public class QuadTreeNode {

    private static final int MAX_OBJECTS_TO_CHECK = 8;

    private final QuadTree mParent;

    private final Rect mArea = new Rect();

    public final List<Collidable> mCollidables = new ArrayList<>();
    private final List<QuadTreeNode> mChildren = new ArrayList<>(4);
    private boolean mHasActive = true;

    public QuadTreeNode(QuadTree quadTree) {
        mParent = quadTree;
    }

    public void setArea(Rect area) {
        mArea.set(area);
    }

    public void setArea(int left, int top, int right, int bottom) {
        mArea.set(left, top, right, bottom);
    }

    void setHasActive(boolean hasActive) {
        mHasActive = hasActive;
    }

    public void checkCollision(GameEngine gameEngine, List<Collision> detectedCollisions) {
        if (!mHasActive) {
            return;
        }
        int size = mCollidables.size();
        if (size > MAX_OBJECTS_TO_CHECK && mParent.getPoolSize() >= 4
                && mArea.width() > 1 && mArea.height() > 1) {
            // Divide the area into 4 quadrants
            divideAndCheck(gameEngine, detectedCollisions);
        } else {
            for (int i = 0; i < size; i++) {
                Collidable collidableA = mCollidables.get(i);
                CollisionType typeA = collidableA.getCollisionType();
                if (typeA == CollisionType.NONE) {
                    continue;
                }
                for (int j = i + 1; j < size; j++) {
                    Collidable collidableB = mCollidables.get(j);
                    CollisionType typeB = collidableB.getCollisionType();
                    if (typeB == CollisionType.NONE) {
                        continue;
                    }
                    if (typeA == CollisionType.PASSIVE && typeB == CollisionType.PASSIVE) {
                        continue;
                    }
                    if (CollisionHandler.isCollisionsDetected(collidableA, collidableB)) {
                        Collision c = Collision.init(collidableA, collidableB);
                        if (!hasBeenDetected(c, detectedCollisions)) {
                            detectedCollisions.add(c);
                            collidableA.onCollision(collidableB);
                            if (collidableB.getCollisionType() != CollisionType.NONE) {
                                collidableB.onCollision(collidableA);
                            }
                            if (collidableA.getCollisionType() == CollisionType.NONE) {
                                break;
                            }
                        } else {
                            Collision.returnToPool(c);
                        }
                    }
                }
            }
        }
    }

    private void divideAndCheck(GameEngine gameEngine, List<Collision> detectedCollisions) {
        mChildren.clear();
        // Add 4 children
        for (int i = 0; i < 4; i++) {
            mChildren.add(mParent.getNode());
        }
        int startX = mArea.left;
        int startY = mArea.top;
        int midX = startX + mArea.width() / 2;
        int midY = startY + mArea.height() / 2;
        int endX = mArea.right;
        int endY = mArea.bottom;
        // Check children collision
        for (int i = 0; i < 4; i++) {
            QuadTreeNode node = mChildren.get(i);
            switch (i) {
                case 0:
                    node.setArea(startX, startY, midX, midY);
                    break;
                case 1:
                    node.setArea(midX, startY, endX, midY);
                    break;
                case 2:
                    node.setArea(startX, midY, midX, endY);
                    break;
                default:
                    node.setArea(midX, midY, endX, endY);
                    break;
            }
            node.checkObjects(mCollidables);
            node.checkCollision(gameEngine, detectedCollisions);
            // Clear and return to the pool
            node.mCollidables.clear();
            node.mHasActive = true;
            mParent.returnToPool(node);
        }
    }

    private void checkObjects(List<Collidable> collidables) {
        mCollidables.clear();
        mHasActive = false;
        int size = collidables.size();
        for (int i = 0; i < size; i++) {
            Collidable c = collidables.get(i);
            CollisionType type = c.getCollisionType();
            if (type != CollisionType.NONE
                    && Rect.intersects(c.getCollisionShape().getCollisionBounds(), mArea)) {
                mCollidables.add(c);
                if (type == CollisionType.ACTIVE) {
                    mHasActive = true;
                }
            }
        }
    }

    private boolean hasBeenDetected(Collision collision, List<Collision> detectedCollisions) {
        int size = detectedCollisions.size();
        for (int i = 0; i < size; i++) {
            if (detectedCollisions.get(i).equals(collision)) {
                return true;
            }
        }
        return false;
    }

}
