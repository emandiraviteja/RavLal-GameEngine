package com.ravlal.ravlal_gameengine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.ravlal.ravlal_gameengine.collision.Collidable;
import com.ravlal.ravlal_gameengine.collision.CollisionType;
import com.ravlal.ravlal_gameengine.collision.algorithm.Collision;
import com.ravlal.ravlal_gameengine.collision.shape.ShapeCollidable;
import com.ravlal.ravlal_gameengine.engine.Loop;
import com.ravlal.ravlal_gameengine.entity.particles.Particle;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.AlphaInitializer;
import com.ravlal.ravlal_gameengine.entity.particles.initializer.ScaleInitializer;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class EngineStabilityTest {

    @Test
    public void loopPauseResumeStopRepeatedlyNeverDeadlocks() throws InterruptedException {
        for (int iter = 0; iter < 50; iter++) {
            AtomicInteger ticks = new AtomicInteger();
            Loop loop = new Loop(null) {
                @Override
                public void onLoopUpdate(long elapsedMillis) {
                    assertTrue("elapsedMillis must be >= 0", elapsedMillis >= 0L);
                    assertTrue("elapsedMillis must be clamped <= 50", elapsedMillis <= 50L);
                    ticks.incrementAndGet();
                    Thread.yield();
                }
            };
            loop.startLoop();
            loop.startLoop(); // idempotent double start must not throw
            loop.pauseLoop();
            loop.resumeLoop();
            loop.pauseLoop();
            loop.stopLoop();
            loop.join(1000L);
            assertFalse("Loop thread must exit cleanly after stopLoop()", loop.isAlive());
        }
    }

    @Test
    public void loopReportsClampedDeltaAndUnblocksFromPause() throws InterruptedException {
        CountDownLatch resumedLatch = new CountDownLatch(1);
        AtomicInteger phase = new AtomicInteger(0);
        Loop loop = new Loop(null) {
            @Override
            public void onLoopUpdate(long elapsedMillis) {
                assertTrue(elapsedMillis >= 0L && elapsedMillis <= 50L);
                if (phase.get() == 1) {
                    resumedLatch.countDown();
                }
                try {
                    Thread.sleep(5L);
                } catch (InterruptedException ignored) {
                }
            }
        };
        loop.startLoop();
        loop.pauseLoop();
        Thread.sleep(30L);
        phase.set(1);
        loop.resumeLoop();
        assertTrue("Loop must resume promptly", resumedLatch.await(1L, TimeUnit.SECONDS));
        loop.stopLoop();
        loop.join(1000L);
        assertFalse(loop.isAlive());
    }

    @Test
    public void alphaAndScaleInitializersAvoidNaNWhenSpanIsZero() throws Exception {
        Particle particle = allocateParticleWithoutConstructor();
        Random random = new Random(0L);

        particle.mDuration = 0L;
        new AlphaInitializer(255f, 0f, 0L).initParticle(particle, random);
        assertTrue(Float.isFinite(particle.mAlphaSpeed));
        assertEquals(0f, particle.mAlphaSpeed, 0f);

        new ScaleInitializer(1f, 0f, 0L).initParticle(particle, random);
        assertTrue(Float.isFinite(particle.mScaleSpeed));
        assertEquals(0f, particle.mScaleSpeed, 0f);

        particle.mDuration = 100L;
        new AlphaInitializer(200f, 0f, 150L).initParticle(particle, random);
        assertEquals(0f, particle.mAlphaSpeed, 0f);
        new ScaleInitializer(1f, 2f, 100L).initParticle(particle, random);
        assertEquals(0f, particle.mScaleSpeed, 0f);

        particle.mDuration = 200L;
        new AlphaInitializer(200f, 0f, 100L).initParticle(particle, random);
        assertEquals(-2f, particle.mAlphaSpeed, 0.0001f);
        new ScaleInitializer(1f, 2f, 100L).initParticle(particle, random);
        assertEquals(0.01f, particle.mScaleSpeed, 0.0001f);
    }

    @Test
    public void collisionPoolIsReusableAndClearsReferences() {
        Collidable a = new DummyCollidable();
        Collidable b = new DummyCollidable();
        Collision c = Collision.init(a, b);
        assertNotNull(c);
        assertTrue(c.equals(new Collision(b, a)));
        Collision.returnToPool(c);
        assertEquals(null, c.mObjectA);
        assertEquals(null, c.mObjectB);
        Collision.clearPool();
    }

    private static Particle allocateParticleWithoutConstructor() throws Exception {
        Field theUnsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        Object unsafe = theUnsafe.get(null);
        return (Particle) unsafe.getClass()
                .getMethod("allocateInstance", Class.class)
                .invoke(unsafe, Particle.class);
    }

    private static final class DummyCollidable implements Collidable {
        @Override
        public CollisionType getCollisionType() {
            return CollisionType.ACTIVE;
        }

        @Override
        public void setCollisionType(CollisionType collisionType) {
        }

        @Override
        public ShapeCollidable getCollisionShape() {
            return null;
        }

        @Override
        public void setCollisionShape(ShapeCollidable shapeCollidable) {
        }

        @Override
        public void onCollision(Collidable otherObject) {
        }
    }

}
