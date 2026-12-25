# RavLal-GameEngine

Lightweight Java 2D game engine library for Android (VSYNC-driven loop, sprite/particle rendering, collision detection, touch input, audio, and UI helpers).

## Installation (JitPack)

Add JitPack to `settings.gradle`:

```gradle
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

Add the dependency to your app module's `build.gradle`:

```gradle
dependencies {
    implementation 'com.github.emandiraviteja:RavLal-GameEngine:1.1.1'
}
```

## Major Changes in 1.1.1

### Game Loop & Lifecycle
- Fixed lost-wakeup deadlock in `Loop` pause/resume/stop synchronization (`mIsRunning` and `mIsPause` guarded inside `mLock` with `notifyAll()`).
- Added idempotent `startLoop()` guard and lower bound clamp (`elapsedNanos >= 0L`) in addition to the 50 ms frame delta cap.
- `UpdateLoop` now computes its fallback sleep deadline from `frameStartNanos` before `update()` instead of adding a full frame budget after work completes.
- `GameEngine` lifecycle methods (`startGame`, `stopGame`, `pauseGame`, `resumeGame`) are synchronized, join the stopped loop thread cleanly before clearing pools, and only clear scratch buffers if the thread has exited.
- `GameView` notifies `GameEngine` on size changes (`QuadTree` bounds update) and attach/detach transitions (auto-pause on detach, auto-resume on reattach).
- Added `GameEngine.clear()` and full cleanup of waiting pools, caches, and touch listener on `Game.stop()`.
- Marked unused legacy `DrawLoop` as `@Deprecated`.

### Thread Safety & Entity Management
- Snapshot-based `GameEventListener` dispatch in `GameEngine.onGameEvent()` prevents lock-order deadlocks and concurrent modification.
- Prevented duplicate entity insertion and same-frame add-then-remove zombie entities in `flushWaitingPools()`.
- Made `Collision` pool synchronized and bounded (`256`) with `clearPool()`.
- Synchronized `ParticleSystem` pool and state/timer updates, guarded against double `removeFromGame()` aliasing, and reset particle fields cleanly on reuse.
- `UIGameObject` uses `AtomicBoolean` and posts `onDrawUI()` out of `GameView.onDraw()`.

### Collision & Math Safety
- Fixed `QuadTree` / `QuadTreeNode` to re-check `CollisionType.NONE` around callbacks, avoid subdividing degenerate areas, prevent duplicates, and safely handle pool exhaustion.
- Lowered bitmap mask `PIXEL_STEP` from `10` to `4`, scaled local mask coordinates to bounds, and added guards for null, empty, recycled, and `HARDWARE` bitmaps.
- Added safe coordinate/dimension clamping and `release()` support in `CollisionShape`, `RectCollisionShape`, `CircleCollisionShape`, and `BitmapCollisionShape`.
- Added null, finite, and recycled guards in `Sprite`, `CollidableSprite`, `Particle`, `AlphaInitializer`, and `ScaleInitializer` to eliminate `NaN`/`Infinity` and `NullPointerException` edge cases.
- Preserved excess elapsed time in `AnimatedSprite` and `ParticleSystem` loops, and always applied `DurationInitialize` before other particle initializers.

### Touch Input & Display
- Updated `TouchController` to use `getActionMasked()`, track active pointer ID across `ACTION_POINTER_UP`, handle `ACTION_CANCEL` (preventing stuck touches), keep `float` precision clamped to view bounds, make fields `volatile`, and add `reset()` and `consumeTap()` for rapid single-frame taps.
- Updated `GameActivity` to use `WindowInsetsController` (API 30+) and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` (API 28+) with legacy fallback for API 24–29.
- Updated `Game` to track live `GameView` dimensions on resize, key sampled bitmap cache by `(drawableId, maxDimensionPx)`, validate `basePixel`, and safely rasterize non-`BitmapDrawable` resources.

### Audio & Dialogs
- `SoundManager` now holds application `Context`, uses `ConcurrentHashMap` and `volatile` flags, guards `MediaPlayer` with `mMusicLock`, preserves `mMusicPaused` across `loadMusic()`, adds `OnErrorListener` and `IllegalStateException` guards, adds `SoundPool.OnLoadCompleteListener` with pending-play queueing, and exposes `pauseAllSounds()`, `resumeAllSounds()`, and `reinitSoundPool()`.
- `Sound` uses monotonic `SystemClock.elapsedRealtime()` with `AtomicLong` to prevent backward clock jumps from muting effects.
- `GameDialog` / `GameActivity` / `GameFragment` now remove the specific dialog instance, guard against empty stack / finishing / destroyed states, clear animations on hide, and guard fragment detach.

### Tests
- Added JVM stability unit tests (`EngineStabilityTest`) covering `Loop` pause/resume/stop stress & delta clamping, zero-span particle initializer safety, and `Collision` pool reuse/clearing.

## Previous Releases
- **1.1.0**: Additional engine classes added.
- **1.1**: Updated engine files.
- **1.0**: Initial release.
