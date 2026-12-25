package com.ravlal.ravlal_gameengine.ui;

import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;

import com.ravlal.ravlal_gameengine.level.LevelManager;
import com.ravlal.ravlal_gameengine.sound.SoundManager;

import java.util.Stack;

public class GameActivity extends AppCompatActivity {

    private static final String TAG_FRAGMENT = "content";

    private final Stack<GameDialog> mDialogStack = new Stack<>();

    private LevelManager mLevelManager;
    private SoundManager mSoundManager;

    private int mContainerId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
    }

    protected void setContainerId(int containerId) {
        mContainerId = containerId;
    }

    protected void setLevelManager(LevelManager levelManager) {
        mLevelManager = levelManager;
    }

    protected void setSoundManager(SoundManager soundManager) {
        mSoundManager = soundManager;
    }

    public LevelManager getLevelManager() {
        return mLevelManager;
    }

    public SoundManager getSoundManager() {
        return mSoundManager;
    }

    public void navigateToFragment(GameFragment gameFragment) {
        navigateToFragment(gameFragment, android.R.anim.fade_in, android.R.anim.fade_out);
    }

    public void navigateToFragment(GameFragment gameFragment, int enterAnimationId, int exitAnimationId) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(enterAnimationId, exitAnimationId, enterAnimationId, exitAnimationId)
                .replace(mContainerId, gameFragment, TAG_FRAGMENT)
                .addToBackStack(null)
                .commit();
    }

    public void navigateBack() {
        // Back to previous fragment
        getSupportFragmentManager().popBackStack();
    }

    public void showDialog(GameDialog newDialog) {
        // Push new dialog into stack
        mDialogStack.push(newDialog);
        newDialog.show();
    }

    public void dismissDialog() {
        if (!mDialogStack.empty()) {
            mDialogStack.pop();
        }
    }

    public void dismissDialog(GameDialog dialog) {
        mDialogStack.remove(dialog);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mSoundManager != null) {
            mSoundManager.pauseMusic();
            mSoundManager.pauseAllSounds();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mSoundManager != null) {
            mSoundManager.resumeMusic();
            mSoundManager.resumeAllSounds();
        }
    }

    @Override
    protected void onDestroy() {
        mDialogStack.clear();
        super.onDestroy();
        if (mSoundManager != null) {
            mSoundManager.unloadMusic();
            mSoundManager.unloadSound();
        }
    }

    @Override
    public void onBackPressed() {
        if (!mDialogStack.empty()) {
            // Dismiss the last dialog in stack
            mDialogStack.peek().dismiss();
            return;
        }
        final GameFragment fragment = (GameFragment) getSupportFragmentManager().findFragmentByTag(TAG_FRAGMENT);
        if (fragment == null || !fragment.onBackPressed()) {
            super.onBackPressed();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        applyImmersiveMode();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveMode();
        }
    }

    @SuppressWarnings("deprecation")
    private void applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

}
