package com.ravlal.ravlal_gameengine.collision.algorithm;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;

import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.CollisionType;
import com.ravlal.ravlal_gameengine.collision.shape.BitmapCollisionShape;
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape;
import com.ravlal.ravlal_gameengine.collision.shape.RectCollisionShape;
import com.ravlal.ravlal_gameengine.collision.shape.ShapeCollidable;

import java.util.Map;
import java.util.WeakHashMap;

public class CollisionHandler {

    private static final int PIXEL_STEP = 4;
    private static final Map<Bitmap, CollisionMask> MASK_CACHE = new WeakHashMap<>();

    private CollisionHandler() {
    }

    public static boolean isCollisionsDetected(Collidable collidableA, Collidable collidableB) {
        CollisionType typeA = collidableA.getCollisionType();
        CollisionType typeB = collidableB.getCollisionType();
        if (typeA == CollisionType.NONE || typeB == CollisionType.NONE) {
            return false;
        }
        // Passive objects do not initiate collision checks against other passive objects.
        if (typeA == CollisionType.PASSIVE && typeB == CollisionType.PASSIVE) {
            return false;
        }

        ShapeCollidable shapeA = collidableA.getCollisionShape();
        ShapeCollidable shapeB = collidableB.getCollisionShape();
        if (shapeA == null || shapeB == null) {
            return false;
        }

        Rect boundsA = shapeA.getCollisionBounds();
        Rect boundsB = shapeB.getCollisionBounds();
        if (!Rect.intersects(boundsA, boundsB)) {
            return false;
        }

        // Fast analytic paths avoid bitmap allocations and pixel scanning entirely.
        boolean aIsRect = shapeA instanceof RectCollisionShape;
        boolean bIsRect = shapeB instanceof RectCollisionShape;
        if (aIsRect && bIsRect) {
            return true;
        }
        boolean aIsCircle = shapeA instanceof CircleCollisionShape;
        boolean bIsCircle = shapeB instanceof CircleCollisionShape;
        if (aIsCircle && bIsCircle) {
            return circlesIntersect(boundsA, boundsB);
        }
        if (aIsCircle && bIsRect) {
            return circleIntersectsRect(boundsA, boundsB);
        }
        if (aIsRect && bIsCircle) {
            return circleIntersectsRect(boundsB, boundsA);
        }

        return bitmapsIntersect(shapeA, boundsA, shapeB, boundsB);
    }

    private static boolean circlesIntersect(Rect boundsA, Rect boundsB) {
        float rA = Math.min(boundsA.width(), boundsA.height()) * 0.5f;
        float rB = Math.min(boundsB.width(), boundsB.height()) * 0.5f;
        float dx = boundsA.exactCenterX() - boundsB.exactCenterX();
        float dy = boundsA.exactCenterY() - boundsB.exactCenterY();
        float radiusSum = rA + rB;
        float distSq = dx * dx + dy * dy;
        float sumSq = radiusSum * radiusSum;
        return Float.isFinite(distSq) && Float.isFinite(sumSq) && distSq <= sumSq;
    }

    private static boolean circleIntersectsRect(Rect circleBounds, Rect rectBounds) {
        float cx = circleBounds.exactCenterX();
        float cy = circleBounds.exactCenterY();
        float radius = Math.min(circleBounds.width(), circleBounds.height()) * 0.5f;
        float closestX = Math.max(rectBounds.left, Math.min(cx, rectBounds.right));
        float closestY = Math.max(rectBounds.top, Math.min(cy, rectBounds.bottom));
        float dx = cx - closestX;
        float dy = cy - closestY;
        float distSq = dx * dx + dy * dy;
        float rSq = radius * radius;
        return Float.isFinite(distSq) && Float.isFinite(rSq) && distSq <= rSq;
    }

    private static boolean bitmapsIntersect(
            ShapeCollidable shapeA, Rect boundsA,
            ShapeCollidable shapeB, Rect boundsB) {
        int overlapLeft = Math.max(boundsA.left, boundsB.left);
        int overlapTop = Math.max(boundsA.top, boundsB.top);
        int overlapRight = Math.min(boundsA.right, boundsB.right);
        int overlapBottom = Math.min(boundsA.bottom, boundsB.bottom);
        if (overlapLeft >= overlapRight || overlapTop >= overlapBottom) {
            return false;
        }

        int widthA, heightA, widthB, heightB;
        boolean[] filledA, filledB;

        if (shapeA instanceof BitmapCollisionShape) {
            BitmapCollisionShape bcs = (BitmapCollisionShape) shapeA;
            widthA = bcs.getMaskWidth();
            heightA = bcs.getMaskHeight();
            filledA = bcs.getFilledMask();
        } else {
            CollisionMask maskA = getMask(shapeA.getCollisionBitmap());
            if (maskA == null) {
                return false;
            }
            widthA = maskA.width;
            heightA = maskA.height;
            filledA = maskA.filled;
        }

        if (shapeB instanceof BitmapCollisionShape) {
            BitmapCollisionShape bcs = (BitmapCollisionShape) shapeB;
            widthB = bcs.getMaskWidth();
            heightB = bcs.getMaskHeight();
            filledB = bcs.getFilledMask();
        } else {
            CollisionMask maskB = getMask(shapeB.getCollisionBitmap());
            if (maskB == null) {
                return false;
            }
            widthB = maskB.width;
            heightB = maskB.height;
            filledB = maskB.filled;
        }

        if (widthA <= 0 || heightA <= 0 || widthB <= 0 || heightB <= 0
                || filledA.length < widthA * heightA || filledB.length < widthB * heightB) {
            return false;
        }

        int boundsWA = Math.max(1, boundsA.width());
        int boundsHA = Math.max(1, boundsA.height());
        int boundsWB = Math.max(1, boundsB.width());
        int boundsHB = Math.max(1, boundsB.height());

        for (int y = overlapTop; y < overlapBottom; y += PIXEL_STEP) {
            int localAY = clamp(((y - boundsA.top) * heightA) / boundsHA, heightA);
            int localBY = clamp(((y - boundsB.top) * heightB) / boundsHB, heightB);
            int rowA = localAY * widthA;
            int rowB = localBY * widthB;
            for (int x = overlapLeft; x < overlapRight; x += PIXEL_STEP) {
                int localAX = clamp(((x - boundsA.left) * widthA) / boundsWA, widthA);
                int localBX = clamp(((x - boundsB.left) * widthB) / boundsWB, widthB);
                if (filledA[rowA + localAX] && filledB[rowB + localBX]) {
                    return true;
                }
            }
        }
        return false;
    }

    private static CollisionMask getMask(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return null;
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                && bitmap.getConfig() == Bitmap.Config.HARDWARE) {
            return null;
        }
        synchronized (MASK_CACHE) {
            CollisionMask mask = MASK_CACHE.get(bitmap);
            if (mask == null) {
                int width = bitmap.getWidth();
                int height = bitmap.getHeight();
                if (width <= 0 || height <= 0) {
                    return null;
                }
                int[] pixels = new int[width * height];
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
                boolean[] filled = new boolean[pixels.length];
                for (int i = 0; i < pixels.length; i++) {
                    filled[i] = Color.alpha(pixels[i]) != 0;
                }
                mask = new CollisionMask(width, height, filled);
                MASK_CACHE.put(bitmap, mask);
            }
            return mask;
        }
    }

    private static int clamp(int value, int size) {
        if (size <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(value, size - 1));
    }

    private static final class CollisionMask {
        final int width;
        final int height;
        final boolean[] filled;

        CollisionMask(int width, int height, boolean[] filled) {
            this.width = width;
            this.height = height;
            this.filled = filled;
        }
    }

}
