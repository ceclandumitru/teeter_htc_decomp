package com.htc.android.teeter;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import com.htc.android.teeter.utils.LogUtils;
import com.htc.android.teeter.utils.TTConstants;
import com.htc.widget.HtcAlertDialog;

public class CCoverActivity extends Activity {
    private static final String TAG = "CCoverActivity";
    private boolean hasSensor;
    private ImageView ivBall;
    Thread mDataLoaderThread;
    private MediaPlayer mEndPlayer;
    private CAnimDra mHoleDrw;
    private FrameLayout mMainView;
    private boolean onPause;
    private SensorManager sm;
    private boolean startGame;
    private final int NO_SENSOR = 1;
    private final int GAME_START = 1;
    private final int GAME_EXIT = 2;
    private final int GAME_ENTER = 3;
    private Handler mHandler = new Handler() { // from class: com.htc.android.teeter.CCoverActivity.2
        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Resources.NotFoundException {
            switch (msg.what) {
                case 1:
                    if (CCoverActivity.this.mMainView != null) {
                        int w = CCoverActivity.this.getResources().getDimensionPixelSize(R.dimen.loading_width);
                        int h = CCoverActivity.this.getResources().getDimensionPixelSize(R.dimen.loading_height);
                        int x = CCoverActivity.this.getResources().getDimensionPixelSize(R.dimen.loading_position_x);
                        int y = CCoverActivity.this.getResources().getDimensionPixelSize(R.dimen.loading_position_y);
                        FrameLayout.LayoutParams param = new FrameLayout.LayoutParams(w, h);
                        param.gravity = 51;
                        ((ViewGroup.MarginLayoutParams) param).leftMargin = x;
                        ((ViewGroup.MarginLayoutParams) param).topMargin = y;
                        CCoverActivity.this.mMainView.addView(CCoverActivity.this.ivBall, param);
                    } else {
                        Log.d(CCoverActivity.TAG, "layout is null");
                    }
                    if (CCoverActivity.this.mHoleDrw != null) {
                        CCoverActivity.this.mHoleDrw.start();
                        break;
                    } else {
                        Log.d(CCoverActivity.TAG, "mHoleDrw is null");
                        break;
                    }
                case 2:
                    CCoverActivity.this.finish();
                    break;
                case 3:
                    CCoverActivity.this.gameStart();
                    break;
            }
        }
    };
    private SensorEventListener sl = new SensorEventListener() { // from class: com.htc.android.teeter.CCoverActivity.5
        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent values) {
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(128);
        this.mMainView = new FrameLayout(this);
        setContentView(this.mMainView);
        System.gc();
        this.hasSensor = checkHasSensor();
        if (!this.hasSensor) {
            setRequestedOrientation(1);
            this.mHandler.sendEmptyMessageDelayed(2, 5000L);
            showDialog(1);
        } else {
            this.mDataLoaderThread = new Thread(new Runnable() { // from class: com.htc.android.teeter.CCoverActivity.1
                @Override // java.lang.Runnable
                public void run() {
                    CCoverActivity.this.prepareAnimationData();
                    if (CCoverActivity.this.hasSensor && CCoverActivity.this.isHtcDevice()) {
                        CCoverActivity.this.mHandler.sendEmptyMessageDelayed(1, 500L);
                    }
                }
            });
            this.mDataLoaderThread.start();
            this.onPause = false;
            this.startGame = false;
            LogUtils.toQualityBoard(TAG, true, "onCreate");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void prepareAnimationData() {
        Resources res = getResources();
        System.gc();
        this.mHoleDrw = new CAnimDra();
        BitmapFactory.Options option = new BitmapFactory.Options();
        option.inScaled = false;
        for (int i = 0; i < 60; i++) {
            Bitmap aBmp = BitmapFactory.decodeResource(getResources(), R.drawable.splash_0001 + i, option);
            if (i <= 29) {
                this.mHoleDrw.addFrame(new BitmapDrawable(res, aBmp), 25);
            } else {
                this.mHoleDrw.addFrame(new BitmapDrawable(res, aBmp), 50);
            }
        }
        this.ivBall = new ImageView(this);
        this.ivBall.setBackgroundDrawable(this.mHoleDrw);
        this.mEndPlayer = MediaPlayer.create(this, R.raw.level_complete);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isHtcDevice() {
        return true;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.mMainView.setBackgroundResource(R.drawable.splash_bg);
        this.onPause = false;
        LogUtils.toQualityBoard(TAG, true, "onResume");
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public void onWindowFocusChanged(boolean focus) {
        if (focus && this.startGame) {
            this.startGame = false;
            this.mHandler.sendEmptyMessageDelayed(3, 200L);
        } else if (!focus) {
            this.mHandler.removeMessages(3);
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        this.onPause = true;
    }

    @Override // android.app.Activity
    protected void onStop() {
        super.onStop();
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Override // android.app.Activity
    protected void onDestroy() {
        this.sm.unregisterListener(this.sl);
        this.sm = null;
        this.sl = null;
        try {
            if (this.mDataLoaderThread != null) {
                this.mDataLoaderThread.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            this.mMainView.removeAllViews();
            this.mMainView = null;
            this.mDataLoaderThread = null;
            this.ivBall = null;
            this.mHoleDrw = null;
            this.mEndPlayer = null;
            super.onDestroy();
        }
        LogUtils.toQualityBoard(TAG, true, "onDestroy");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void gameStart() {
        Intent next = new Intent();
        next.setClass(this, CTeeterActivity.class);
        startActivity(next);
        this.mMainView.setBackgroundDrawable(null);
        this.ivBall.setBackgroundDrawable(null);
        for (int i = 0; i < this.mHoleDrw.getNumberOfFrames(); i++) {
            Drawable frame = this.mHoleDrw.getFrame(i);
            if (frame instanceof BitmapDrawable) {
                ((BitmapDrawable) frame).getBitmap().recycle();
            }
        }
        finish();
    }

    public final class CAnimDra extends AnimationDrawable {
        private int mPlayingCount = 0;

        public CAnimDra() {
        }

        @Override // android.graphics.drawable.AnimationDrawable, java.lang.Runnable
        public void run() throws IllegalStateException, Resources.NotFoundException {
            super.run();
            if (this.mPlayingCount == 30 && CCoverActivity.this.mEndPlayer != null) {
                CCoverActivity.this.mEndPlayer.start();
            }
            if (this.mPlayingCount == 59) {
                CCoverActivity.this.fadeout();
            }
            this.mPlayingCount++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fadeout() throws Resources.NotFoundException {
        Animation an2 = AnimationUtils.loadAnimation(this, android.R.anim.fade_out);
        an2.setDuration(1000L);
        an2.setStartOffset(500L);
        an2.setFillAfter(true);
        an2.setAnimationListener(new Animation.AnimationListener() { // from class: com.htc.android.teeter.CCoverActivity.3
            @Override // android.view.animation.Animation.AnimationListener
            public void onAnimationEnd(Animation animation) {
                if (!CCoverActivity.this.onPause) {
                    CCoverActivity.this.gameStart();
                } else {
                    CCoverActivity.this.startGame = true;
                }
            }

            @Override // android.view.animation.Animation.AnimationListener
            public void onAnimationRepeat(Animation animation) {
            }

            @Override // android.view.animation.Animation.AnimationListener
            public void onAnimationStart(Animation animation) {
            }
        });
        if (this.mMainView != null) {
            this.mMainView.startAnimation(an2);
        }
    }

    private boolean checkHasSensor() {
        this.sm = (SensorManager) getSystemService("sensor");
        boolean sensorEnable = this.sm.registerListener(this.sl, this.sm.getDefaultSensor(1), 1);
        Log.e(TTConstants.TEETER, "registerListener return = " + sensorEnable);
        return sensorEnable;
    }

    @Override // android.app.Activity
    protected Dialog onCreateDialog(int id) {
        if (id != 1) {
            return null;
        }
        HtcAlertDialog.Builder aBuilder = new HtcAlertDialog.Builder(this);
        aBuilder.setTitle(R.string.htc_private_app);
        aBuilder.setCancelable(false);
        aBuilder.setMessage(R.string.str_no_sensor);
        aBuilder.setPositiveButton(R.string.str_btn_quit, new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CCoverActivity.4
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int whichButton) {
                CCoverActivity.this.finish();
            }
        });
        return aBuilder.create();
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == 4) {
            return super.dispatchKeyEvent(event);
        }
        return true;
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchTouchEvent(MotionEvent ev) {
        return true;
    }
}
