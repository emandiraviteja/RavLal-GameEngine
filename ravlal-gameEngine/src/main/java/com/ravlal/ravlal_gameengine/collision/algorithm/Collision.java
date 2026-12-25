package com.ravlal.ravlal_gameengine.collision.algorithm;

import com.ravlal.ravlal_gameengine.collision.Collidable;

import java.util.ArrayList;
import java.util.List;

public class Collision {

    public Collidable mObjectA;
    public Collidable mObjectB;

    private static final int MAX_POOL_SIZE = 256;
    private static final List<Collision> sCollisionPool = new ArrayList<>();

    public static synchronized Collision init(Collidable objectA, Collidable objectB) {
        if (sCollisionPool.isEmpty()) {
            return new Collision(objectA, objectB);
        }
        Collision c = sCollisionPool.remove(sCollisionPool.size() - 1);
        c.mObjectA = objectA;
        c.mObjectB = objectB;
        return c;
    }

    public static synchronized void returnToPool(Collision c) {
        if (c == null) {
            return;
        }
        c.mObjectA = null;
        c.mObjectB = null;
        if (sCollisionPool.size() < MAX_POOL_SIZE) {
            sCollisionPool.add(c);
        }
    }

    public static synchronized void clearPool() {
        sCollisionPool.clear();
    }

    public Collision(Collidable objectA, Collidable objectB) {
        mObjectA = objectA;
        mObjectB = objectB;
    }

    public boolean equals(Collision c) {
        return (mObjectA == c.mObjectA && mObjectB == c.mObjectB)
                || (mObjectA == c.mObjectB && mObjectB == c.mObjectA);
    }

}
