package com.ravlal.ravlal_gameengine.engine;

import com.ravlal.ravlal_gameengine.GameView;
import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.algorithm.QuadTree;
import com.ravlal.ravlal_gameengine.entity.Drawable;
import com.ravlal.ravlal_gameengine.entity.Updatable;
import com.ravlal.ravlal_gameengine.event.GameEvent;
import com.ravlal.ravlal_gameengine.event.GameEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class GameEngine {

    private final GameView mGameView;
    private final QuadTree mQuadTree = new QuadTree();

    private final List<Updatable> mUpdatables = new ArrayList<>();
    private final List<Drawable> mDrawables = new ArrayList<>();
    private final List<GameEventListener> mEventListeners = new ArrayList<>();
    private final Object mPoolLock = new Object();
    private final Object mEventLock = new Object();
    private final Object mLifecycleLock = new Object();
    private final Object mQuadTreeLock = new Object();
    private final List<Updatable> mAddWaitingPool = new ArrayList<>();
    private final List<Updatable> mRemoveWaitingPool = new ArrayList<>();
    private final List<Updatable> mRemoveScratch = new ArrayList<>();
    private final List<Updatable> mAddScratch = new ArrayList<>();
    private final Set<Object> mRemoveSet = Collections.newSetFromMap(new IdentityHashMap<>());

    private volatile UpdateLoop mUpdateLoop;
    private boolean mPausedByDetach = false;

    public GameEngine(GameView gameView) {
        mGameView = gameView;
        mGameView.setDrawables(mDrawables);
        mGameView.setOnFrameListener(() -> {
            UpdateLoop loop = mUpdateLoop;
            if (loop != null) {
                loop.onVsync();
            }
        });
        mGameView.setOnSizeChangedListener(this::onSurfaceSizeChanged);
        mGameView.setOnAttachStateListener(new GameView.OnAttachStateListener() {
            @Override
            public void onAttached() {
                synchronized (mLifecycleLock) {
                    if (mPausedByDetach) {
                        mPausedByDetach = false;
                        resumeGame();
                    }
                }
            }

            @Override
            public void onDetached() {
                synchronized (mLifecycleLock) {
                    UpdateLoop loop = mUpdateLoop;
                    if (loop != null && loop.isRunning() && !loop.isPaused()) {
                        mPausedByDetach = true;
                        loop.pauseLoop();
                    }
                }
            }
        });
        // Init the collision area of quadtree
        mQuadTree.init(gameView.getWidth(), gameView.getHeight());
    }

    public void onSurfaceSizeChanged(int width, int height) {
        synchronized (mQuadTreeLock) {
            mQuadTree.init(width, height);
        }
    }

    public long getFrameBudgetNanos() {
        return mGameView.getFrameBudgetNanos();
    }

    //--------------------------------------------------------
    // Methods to change state of engine
    // start, stop, pause, resume
    //--------------------------------------------------------
    public void startGame() {
        synchronized (mLifecycleLock) {
            // Stop a game if it is running
            stopGame();
            mPausedByDetach = false;

            // Start the update loop
            UpdateLoop loop = new UpdateLoop(this);
            mUpdateLoop = loop;
            loop.startLoop();

            // Drive rendering via Choreographer VSYNC instead of a competing thread.
            mGameView.setAutoInvalidate(true);
        }
    }

    public void stopGame() {
        UpdateLoop loopToJoin;
        synchronized (mLifecycleLock) {
            mPausedByDetach = false;
            mGameView.setAutoInvalidate(false);
            loopToJoin = mUpdateLoop;
            mUpdateLoop = null;
            if (loopToJoin != null) {
                loopToJoin.stopLoop();
            }
        }
        boolean loopStopped = true;
        if (loopToJoin != null && loopToJoin != Thread.currentThread()) {
            boolean interrupted = false;
            try {
                loopToJoin.join(500L);
            } catch (InterruptedException e) {
                interrupted = true;
            } finally {
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            loopStopped = !loopToJoin.isAlive();
        }
        synchronized (mPoolLock) {
            mAddWaitingPool.clear();
            mRemoveWaitingPool.clear();
            if (loopStopped) {
                mRemoveScratch.clear();
                mAddScratch.clear();
                mRemoveSet.clear();
            }
        }
    }

    public void clear() {
        stopGame();
        synchronized (mDrawables) {
            mUpdatables.clear();
            mDrawables.clear();
            synchronized (mEventLock) {
                mEventListeners.clear();
            }
            synchronized (mQuadTreeLock) {
                mQuadTree.clear();
            }
        }
    }

    public void pauseGame() {
        synchronized (mLifecycleLock) {
            mPausedByDetach = false;
            mGameView.setAutoInvalidate(false);
            UpdateLoop loop = mUpdateLoop;
            if (loop != null) {
                loop.pauseLoop();
            }
        }
    }

    public void resumeGame() {
        synchronized (mLifecycleLock) {
            mPausedByDetach = false;
            UpdateLoop loop = mUpdateLoop;
            if (loop != null) {
                loop.resumeLoop();
            }
            mGameView.setAutoInvalidate(true);
        }
    }

    public boolean isRunning() {
        UpdateLoop loop = mUpdateLoop;
        return loop != null && loop.isRunning();
    }

    public boolean isPaused() {
        UpdateLoop loop = mUpdateLoop;
        return loop != null && loop.isPaused();
    }
    //========================================================

    public void update(long elapsedMillis) {
        int size = mUpdatables.size();
        for (int i = 0; i < size; i++) {
            Updatable u = mUpdatables.get(i);
            if (u.isActive()) {
                u.update(elapsedMillis);
            }
        }
        checkCollision();
        flushWaitingPools();
    }

    private void flushWaitingPools() {
        synchronized (mPoolLock) {
            if (mRemoveWaitingPool.isEmpty() && mAddWaitingPool.isEmpty()) {
                return;
            }
            mRemoveScratch.addAll(mRemoveWaitingPool);
            mRemoveWaitingPool.clear();
            mAddScratch.addAll(mAddWaitingPool);
            mAddWaitingPool.clear();
        }

        int removeCount = mRemoveScratch.size();
        int addCount = mAddScratch.size();

        if (removeCount == 1) {
            Updatable toRemove = mRemoveScratch.get(0);
            synchronized (mDrawables) {
                removeSingleFromEngine(toRemove);
            }
            mRemoveSet.add(toRemove);
        } else if (removeCount > 1) {
            mRemoveSet.clear();
            for (int i = 0; i < removeCount; i++) {
                mRemoveSet.add(mRemoveScratch.get(i));
            }
            synchronized (mDrawables) {
                compactRemoving(mUpdatables, mRemoveSet);
                compactRemoving(mDrawables, mRemoveSet);
                synchronized (mEventLock) {
                    compactRemoving(mEventListeners, mRemoveSet);
                }
                synchronized (mQuadTreeLock) {
                    for (int i = 0; i < removeCount; i++) {
                        Updatable u = mRemoveScratch.get(i);
                        if (u instanceof Collidable) {
                            mQuadTree.removeCollidableObject((Collidable) u);
                        }
                    }
                }
            }
        }

        if (addCount > 0) {
            synchronized (mDrawables) {
                for (int i = 0; i < addCount; i++) {
                    Updatable u = mAddScratch.get(i);
                    // Skip zombies added and removed in the same frame; allow re-activated pooled entities.
                    if (mRemoveSet.contains(u) && !u.isActive()) {
                        continue;
                    }
                    addToEngine(u);
                }
            }
            mAddScratch.clear();
        }
        mRemoveSet.clear();
        mRemoveScratch.clear();
    }

    private static <T> void compactRemoving(List<T> list, Set<Object> removeSet) {
        int size = list.size();
        int writeIdx = 0;
        for (int readIdx = 0; readIdx < size; readIdx++) {
            T item = list.get(readIdx);
            if (!removeSet.contains(item)) {
                if (writeIdx != readIdx) {
                    list.set(writeIdx, item);
                }
                writeIdx++;
            }
        }
        while (list.size() > writeIdx) {
            list.remove(list.size() - 1);
        }
    }

    private static boolean containsIdentity(List<Updatable> list, Updatable target) {
        int size = list.size();
        for (int i = 0; i < size; i++) {
            if (list.get(i) == target) {
                return true;
            }
        }
        return false;
    }

    public void draw() {
        mGameView.draw();
    }

    private void checkCollision() {
        synchronized (mQuadTreeLock) {
            mQuadTree.checkCollision(this);
        }
    }

    private void addToEngine(Updatable updatable) {
        if (containsIdentity(mUpdatables, updatable)) {
            return;
        }
        mUpdatables.add(updatable);
        if (updatable instanceof Drawable) {
            mDrawables.add((Drawable) updatable);
        }
        if (updatable instanceof GameEventListener) {
            synchronized (mEventLock) {
                mEventListeners.add((GameEventListener) updatable);
            }
        }
        if (updatable instanceof Collidable) {
            synchronized (mQuadTreeLock) {
                mQuadTree.addCollidableObject((Collidable) updatable);
            }
        }
    }

    private void removeSingleFromEngine(Updatable updatable) {
        if (mUpdatables.remove(updatable)) {
            if (updatable instanceof Drawable) {
                mDrawables.remove((Drawable) updatable);
            }
            if (updatable instanceof GameEventListener) {
                synchronized (mEventLock) {
                    mEventListeners.remove((GameEventListener) updatable);
                }
            }
            if (updatable instanceof Collidable) {
                synchronized (mQuadTreeLock) {
                    mQuadTree.removeCollidableObject((Collidable) updatable);
                }
            }
        }
    }

    public void addUpdatable(final Updatable updatable) {
        if (updatable == null) {
            return;
        }
        synchronized (mLifecycleLock) {
            if (mUpdateLoop != null) {
                synchronized (mPoolLock) {
                    mAddWaitingPool.add(updatable);
                }
                return;
            }
        }
        synchronized (mDrawables) {
            addToEngine(updatable);
        }
    }

    public void removeUpdatable(final Updatable updatable) {
        if (updatable == null) {
            return;
        }
        synchronized (mPoolLock) {
            mRemoveWaitingPool.add(updatable);
        }
    }

    public void onGameEvent(GameEvent gameEvent) {
        // Snapshot listeners under mEventLock, then invoke outside all locks to avoid deadlocks.
        final GameEventListener[] snapshot;
        synchronized (mEventLock) {
            int size = mEventListeners.size();
            if (size == 0) {
                return;
            }
            snapshot = mEventListeners.toArray(new GameEventListener[size]);
        }
        for (int i = 0; i < snapshot.length; i++) {
            snapshot[i].onGameEvent(gameEvent);
        }
    }

}
