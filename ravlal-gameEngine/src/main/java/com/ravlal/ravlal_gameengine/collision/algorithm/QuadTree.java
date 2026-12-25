package com.ravlal.ravlal_gameengine.collision.algorithm;

import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.CollisionType;
import com.ravlal.ravlal_gameengine.engine.GameEngine;

import java.util.ArrayList;
import java.util.List;

public class QuadTree {

    private static final int MAX_TREE_NODE = 12;
    private static final int DIRECT_ACTIVE_THRESHOLD = 32;

    private final QuadTreeNode mRoot;

    private final List<QuadTreeNode> mTreeNodePool = new ArrayList<>();
    private final List<Collision> mDetectedCollisions = new ArrayList<>();
    private final List<Collidable> mActiveScratch = new ArrayList<>();
    private final List<Collidable> mPassiveScratch = new ArrayList<>();

    public QuadTree() {
        mRoot = new QuadTreeNode(this);
        // We add them to the pool now
        mTreeNodePool.clear();
        for (int i = 0; i < MAX_TREE_NODE; i++) {
            mTreeNodePool.add(new QuadTreeNode(this));
        }
    }

    public void init(int width, int height) {
        mRoot.setArea(0, 0, width, height);
    }

    public void clear() {
        while (!mDetectedCollisions.isEmpty()) {
            Collision.returnToPool(mDetectedCollisions.remove(mDetectedCollisions.size() - 1));
        }
        mRoot.mCollidables.clear();
        mActiveScratch.clear();
        mPassiveScratch.clear();
        Collision.clearPool();
    }

    public void checkCollision(GameEngine gameEngine) {
        // Clear the collisions from the previous cycle
        while (!mDetectedCollisions.isEmpty()) {
            Collision.returnToPool(mDetectedCollisions.remove(mDetectedCollisions.size() - 1));
        }

        List<Collidable> all = mRoot.mCollidables;
        int totalSize = all.size();
        if (totalSize < 2) {
            return;
        }

        mActiveScratch.clear();
        mPassiveScratch.clear();
        for (int i = 0; i < totalSize; i++) {
            Collidable c = all.get(i);
            CollisionType type = c.getCollisionType();
            if (type == CollisionType.ACTIVE) {
                mActiveScratch.add(c);
            } else if (type == CollisionType.PASSIVE) {
                mPassiveScratch.add(c);
            }
        }

        int activeSize = mActiveScratch.size();
        if (activeSize == 0) {
            return;
        }

        // For typical games with few active objects and many passive ones (e.g., bubble shooters),
        // direct active-vs-(active+passive) avoids quadtree splitting, Rect churn, and duplicate checks.
        if (activeSize <= DIRECT_ACTIVE_THRESHOLD) {
            for (int i = 0; i < activeSize; i++) {
                Collidable activeA = mActiveScratch.get(i);
                if (activeA.getCollisionType() == CollisionType.NONE) {
                    continue;
                }
                for (int j = i + 1; j < activeSize; j++) {
                    Collidable activeB = mActiveScratch.get(j);
                    if (activeB.getCollisionType() == CollisionType.NONE) {
                        continue;
                    }
                    if (CollisionHandler.isCollisionsDetected(activeA, activeB)) {
                        activeA.onCollision(activeB);
                        if (activeB.getCollisionType() != CollisionType.NONE) {
                            activeB.onCollision(activeA);
                        }
                        if (activeA.getCollisionType() == CollisionType.NONE) {
                            break;
                        }
                    }
                }
            }
            int passiveSize = mPassiveScratch.size();
            for (int i = 0; i < activeSize; i++) {
                Collidable active = mActiveScratch.get(i);
                if (active.getCollisionType() == CollisionType.NONE) {
                    continue;
                }
                for (int j = 0; j < passiveSize; j++) {
                    Collidable passive = mPassiveScratch.get(j);
                    if (passive.getCollisionType() == CollisionType.NONE) {
                        continue;
                    }
                    if (CollisionHandler.isCollisionsDetected(active, passive)) {
                        active.onCollision(passive);
                        if (passive.getCollisionType() != CollisionType.NONE) {
                            passive.onCollision(active);
                        }
                        if (active.getCollisionType() == CollisionType.NONE) {
                            break;
                        }
                    }
                }
            }
            return;
        }

        mRoot.setHasActive(true);
        mRoot.checkCollision(gameEngine, mDetectedCollisions);
    }

    public void addCollidableObject(Collidable objectToAdd) {
        if (objectToAdd != null && !mRoot.mCollidables.contains(objectToAdd)) {
            mRoot.mCollidables.add(objectToAdd);
        }
    }

    public void removeCollidableObject(Collidable objectToRemove) {
        List<Collidable> list = mRoot.mCollidables;
        int idx = list.indexOf(objectToRemove);
        if (idx >= 0) {
            int last = list.size() - 1;
            if (idx < last) {
                list.set(idx, list.get(last));
            }
            list.remove(last);
        }
    }

    public int getPoolSize() {
        return mTreeNodePool.size();
    }

    public QuadTreeNode getNode() {
        if (mTreeNodePool.isEmpty()) {
            return new QuadTreeNode(this);
        }
        return mTreeNodePool.remove(mTreeNodePool.size() - 1);
    }

    public void returnToPool(QuadTreeNode treeNode) {
        if (mTreeNodePool.size() < MAX_TREE_NODE) {
            mTreeNodePool.add(treeNode);
        }
    }

}
