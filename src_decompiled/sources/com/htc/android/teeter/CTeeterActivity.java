package com.htc.android.teeter;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.BitmapFactory;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.PowerManager;
import android.os.Process;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.Toast;
import com.htc.android.teeter.utils.TTConstants;
import com.htc.widget.HtcAlertDialog;
import java.io.IOException;
import org.xmlpull.v1.XmlPullParserException;

public class CTeeterActivity extends Activity {
    static final /* synthetic */ boolean $assertionsDisabled;
    private static final int MSG_OFF = 1;
    private static final int MSG_ON = 0;
    private boolean htcDevice;
    private AudioManager mAudioManager;
    private CGameModel mGame;
    private LightHandler mHandler;
    private PowerManager mPowerManager;
    private PowerManager.WakeLock wlON;
    private final String TAG = TTConstants.TEETER;
    private final int DIALOG_PAUSE_DEFAULT_OPTION = 291;
    private final int DIALOG_RESTART_DEFAULT_OPTION = 1110;
    private final int DIALOG_RESTART_OPTION = 1929;
    private Handler mDialogHandler = new Handler() { // from class: com.htc.android.teeter.CTeeterActivity.7
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 291:
                    CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 3);
                    Log.e(TTConstants.TEETER, "DIALOG_PAUSE_DEFAULT_OPTION");
                    break;
                case 1110:
                    CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 3);
                    Log.e(TTConstants.TEETER, "DIALOG_RESTART_DEFAULT_OPTION");
                    break;
                case 1929:
                    CU.LEVEL = 1;
                    CU.GAME_OVER = false;
                    CU.TIMER_GO = true;
                    CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 2);
                    break;
            }
        }
    };

    static {
        $assertionsDisabled = !CTeeterActivity.class.desiredAssertionStatus();
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle savedInstanceState) throws Resources.NotFoundException {
        super.onCreate(savedInstanceState);
        setVolumeControlStream(3);
        System.gc();
        Log.d(TTConstants.TEETER, "onCreate");
        CU.GAME_OVER = PreferenceManager.getDefaultSharedPreferences(this).getBoolean("GAME_OVER", false);
        this.htcDevice = true;
        CU.SCREEN_WIDTH = getImageWidth(R.drawable.maze);
        CU.SCREEN_HEIGHT = getImageHeight(R.drawable.maze);
        int shadowBottomId = getResources().getIdentifier("shadow_top", "drawable", getPackageName());
        int shadowRightId = getResources().getIdentifier("shadow_right", "drawable", getPackageName());
        if (shadowBottomId != 0) {
            CU.SHADOW_WIDTH = getImageWidth(shadowBottomId);
        }
        if (shadowRightId != 0) {
            CU.SHADOW_HEIGHT = getImageHeight(shadowRightId);
        }
        CU.WALL_PADDING_TOP = getResources().getDimensionPixelSize(R.dimen.wall_padding_top);
        CU.WALL_PADDING_LEFT = getResources().getDimensionPixelSize(R.dimen.wall_padding_left);
        CU.WALL_PADDING_BOTTOM = getResources().getDimensionPixelSize(R.dimen.wall_padding_bottom);
        CU.WALL_PADDING_RIGHT = getResources().getDimensionPixelSize(R.dimen.wall_padding_right);
        try {
            fnLoadConfig();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (XmlPullParserException e2) {
            e2.printStackTrace();
        }
        this.mGame = new CGameModel(this);
        if (!$assertionsDisabled && CU.LEVEL_COUNT == 0) {
            throw new AssertionError();
        }
        this.mAudioManager = (AudioManager) getSystemService("audio");
        if (this.htcDevice) {
            this.mGame.fnInitialize();
        }
        this.mHandler = new LightHandler();
        this.mPowerManager = (PowerManager) getSystemService("power");
        this.wlON = this.mPowerManager.newWakeLock(10, TTConstants.TEETER);
    }

    private int getImageHeight(int id) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        opts.inScaled = false;
        BitmapFactory.decodeResource(getResources(), id, opts);
        return opts.outHeight;
    }

    private int getImageWidth(int id) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        opts.inScaled = false;
        BitmapFactory.decodeResource(getResources(), id, opts);
        return opts.outWidth;
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        finish();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        SharedPreferences.Editor edit = PreferenceManager.getDefaultSharedPreferences(this).edit();
        edit.putBoolean("GAME_OVER", CU.GAME_OVER);
        edit.commit();
        this.mGame.clearMemory();
        this.mGame = null;
        this.mAudioManager = null;
        this.mPowerManager = null;
        if (this.wlON.isHeld()) {
            this.wlON.release();
        }
        this.wlON = null;
        if (this.mHandler != null) {
            this.mHandler.removeMessages(1);
            this.mHandler.removeMessages(0);
        }
        this.mHandler = null;
        if (CU.BG_BMP != null) {
            CU.BG_BMP.recycle();
        }
        CU.BG_BMP = null;
        CBGLoadingThread.clearMemory();
        super.onDestroy();
        new Thread() { // from class: com.htc.android.teeter.CTeeterActivity.1
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                Process.killProcess(Process.myPid());
            }
        }.start();
        Log.d(TTConstants.TEETER, "onDestroy");
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.htcDevice) {
            this.mGame.unlockTimer("Activity-onResume");
            Log.d(TTConstants.TEETER, "onresume state=" + this.mGame.fnGetGameState());
            getWindow().addFlags(128);
            if (this.mGame.fnGetGameState() == 2) {
                this.mGame.fnStart(CU.LEVEL, 1);
            } else if (this.mGame.fnGetGameState() == 6) {
                this.mGame.fnStart(CU.LEVEL, 4);
            } else if (this.mGame.fnGetGameState() == 4 || this.mGame.fnGetGameState() == 3 || this.mGame.fnGetGameState() != 8) {
                showDialog(3);
            } else if (!$assertionsDisabled) {
                throw new AssertionError();
            }
        }
        Log.d(TTConstants.TEETER, "onResume");
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        this.mGame.lockTimer("Activity-onPause");
        this.mGame.stopSensor();
        this.mGame.fnStop();
        Log.d(TTConstants.TEETER, "onPause");
    }

    @Override // android.app.Activity
    protected void onStop() {
        super.onStop();
    }

    @Override // android.app.Activity
    protected Dialog onCreateDialog(int id) {
        Message defaultOption = new Message();
        switch (id) {
            case 1:
                HtcAlertDialog.Builder aBuilder = new HtcAlertDialog.Builder(this);
                aBuilder.setTitle(R.string.htc_private_app);
                aBuilder.setMessage(R.string.str_msg_quit);
                aBuilder.setPositiveButton(33817074, new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CTeeterActivity.2
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialog, int whichButton) {
                        CTeeterActivity.this.finish();
                    }
                });
                if (CU.DEBUG) {
                    aBuilder.setNeutralButton("JUMP", new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CTeeterActivity.3
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialog, int whichButton) {
                            CU.TIMER_GO = true;
                            CGameModel cGameModel = CTeeterActivity.this.mGame;
                            int i = CU.LEVEL + 1;
                            CU.LEVEL = i;
                            cGameModel.fnStart(i, 2);
                        }
                    });
                }
                aBuilder.setNegativeButton(33817075, new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CTeeterActivity.4
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialog, int whichButton) {
                        CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 3);
                    }
                });
                HtcAlertDialog htcAlertDialogCreate = aBuilder.create();
                defaultOption.what = 291;
                defaultOption.setTarget(this.mDialogHandler);
                htcAlertDialogCreate.setCancelMessage(defaultOption);
                return htcAlertDialogCreate;
            case 2:
            default:
                return null;
            case 3:
                HtcAlertDialog.Builder aBuilder2 = new HtcAlertDialog.Builder(this);
                aBuilder2.setTitle(R.string.htc_private_app);
                aBuilder2.setMessage(R.string.str_msg_continue);
                if (!CU.GAME_OVER) {
                    aBuilder2.setPositiveButton(R.string.str_btn_resume, new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CTeeterActivity.5
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialog, int whichButton) {
                            CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 3);
                        }
                    });
                }
                aBuilder2.setNegativeButton(33817458, new DialogInterface.OnClickListener() { // from class: com.htc.android.teeter.CTeeterActivity.6
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialog, int whichButton) {
                        CU.LEVEL = 1;
                        CU.GAME_OVER = false;
                        CU.TIMER_GO = true;
                        CTeeterActivity.this.mGame.fnStart(CU.LEVEL, 2);
                    }
                });
                HtcAlertDialog htcAlertDialogCreate2 = aBuilder2.create();
                if (CU.GAME_OVER) {
                    defaultOption.what = 1929;
                } else {
                    defaultOption.what = 1110;
                }
                defaultOption.setTarget(this.mDialogHandler);
                htcAlertDialogCreate2.setCancelMessage(defaultOption);
                return htcAlertDialogCreate2;
        }
    }

    @Override // android.app.Activity
    public boolean onTouchEvent(MotionEvent event) {
        if (CU.TOUCHABLE) {
            switch (event.getAction()) {
                case 0:
                    if (CU.DEBUG && event.getX() < 100.0f && event.getY() > 220.0f) {
                        CU.HOLE_ON = CU.HOLE_ON ? false : true;
                        if (CU.HOLE_ON) {
                            Toast.makeText(this, "Hole ON", 0).show();
                            break;
                        } else {
                            Toast.makeText(this, "Hole OFF", 0).show();
                            break;
                        }
                    } else if (CU.DEBUG && event.getX() > 380.0f && event.getY() > 220.0f) {
                        CU.END_ON = CU.END_ON ? false : true;
                        if (CU.END_ON) {
                            Toast.makeText(this, "End ON", 0).show();
                            break;
                        } else {
                            Toast.makeText(this, "End OFF", 0).show();
                            break;
                        }
                    } else {
                        this.mGame.fnStop();
                        this.mGame.lockTimer("Activity-onTouchEvent");
                        this.mGame.gamePause();
                        showDialog(1);
                        break;
                    }
                    break;
            }
        }
        return CU.TOUCHABLE;
    }

    private class LightHandler extends Handler {
        private LightHandler() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    CTeeterActivity.this.getWindow().addFlags(128);
                    break;
                case 1:
                    CTeeterActivity.this.getWindow().clearFlags(128);
                    break;
            }
        }
    }

    public void turnLight(boolean on) {
        Message msg = Message.obtain(this.mHandler);
        if (on) {
            msg.what = 0;
        } else {
            msg.what = 1;
        }
        msg.sendToTarget();
    }

    public void fnExternalGameFlow(int nCase) {
        switch (nCase) {
            case 2:
                CU.LEVEL = 1;
                CU.GAME_OVER = false;
                CU.TIMER_GO = true;
                this.mGame.fnStart(CU.LEVEL, 2);
                return;
            case 3:
                CU.LEVEL = 1;
                CU.GAME_OVER = false;
                this.mGame.gameFinish();
                CS.sfnReset();
                finish();
                return;
            case 4:
                this.mGame.fnStart(CU.LEVEL, 4);
                return;
            default:
                if (!$assertionsDisabled) {
                    throw new AssertionError();
                }
                return;
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public void onWindowFocusChanged(boolean hasFocus) {
        if (hasFocus) {
            if (this.mGame.fnGetGameState() == 3 || this.mGame.fnGetGameState() == 4) {
                showDialog(3);
            } else if (this.mGame.fnGetGameState() == 8) {
                showDialog(1);
            }
        }
        super.onWindowFocusChanged(hasFocus);
    }

    private void fnLoadConfig() throws XmlPullParserException, Resources.NotFoundException, IOException {
        int config;
        if (CU.SCREEN_WIDTH >= 1920 && CU.SCREEN_HEIGHT >= 1080) {
            config = R.xml.config_fullhd;
        } else if (CU.SCREEN_WIDTH >= 1280 && CU.SCREEN_HEIGHT >= 800) {
            config = R.xml.config_puccini_wwe;
        } else if (CU.SCREEN_WIDTH >= 1280 && CU.SCREEN_HEIGHT >= 720) {
            config = R.xml.config_hd;
        } else if (CU.SCREEN_WIDTH >= 1024 && CU.SCREEN_HEIGHT >= 600) {
            config = R.xml.config_flyer_wwe;
        } else if (CU.SCREEN_WIDTH >= 960 && CU.SCREEN_HEIGHT >= 540) {
            config = R.xml.config_qhd;
        } else if (CU.SCREEN_WIDTH >= 800 && CU.SCREEN_HEIGHT >= 480) {
            config = R.xml.config_wvga;
        } else if (CU.SCREEN_WIDTH >= 480 && CU.SCREEN_HEIGHT >= 320) {
            config = R.xml.config_sapphire_wwe;
        } else if (CU.SCREEN_WIDTH >= 320 && CU.SCREEN_HEIGHT >= 240) {
            config = R.xml.config_click_wwe;
        } else {
            config = R.xml.config_wvga;
        }
        XmlResourceParser xrp = getResources().getXml(config);
        while (xrp.next() != 2) {
        }
        xrp.next();
        while (xrp.getEventType() != 3) {
            while (xrp.getEventType() != 2) {
                if (xrp.getEventType() != 1) {
                    xrp.next();
                } else {
                    return;
                }
            }
            if (xrp.getName().equals("level")) {
                CU.LEVEL_COUNT = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("ball")) {
                CU.BALL_RADIUS = xrp.getAttributeIntValue(0, 0);
                CU.BALL_RADIUS_BIG = CU.S2B(CU.BALL_RADIUS);
            } else if (xrp.getName().equals("hole")) {
                CU.HOLE_RADIUS = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("ending")) {
                CU.END_RADIUS = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("gravity")) {
                CU.GRAVITY_FACTOR = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("friction")) {
                CU.FRICTION_FACTOR = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("bounce_rate")) {
                CU.BOUNCE_RATE = xrp.getAttributeFloatValue(0, 0.0f);
            } else if (xrp.getName().equals("speed_limie")) {
                CU.MAX_SPEED = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("vibrate_speed")) {
                CU.VIBRATION_ACTIVE_SPEED = xrp.getAttributeIntValue(0, 0);
                CU.VIBRATION_ACTIVE_SPEED_GROUND = CU.VIBRATION_ACTIVE_SPEED / 2;
            } else if (xrp.getName().equals("v_hit")) {
                CU.VIBRATION_DURATION = xrp.getAttributeIntValue(0, 0);
            } else if (xrp.getName().equals("v_hole")) {
                int count = xrp.getAttributeIntValue(0, 0);
                CU.VIBRATION_HOLE = new long[count];
                xrp.next();
                for (int i = 0; i < count; i++) {
                    if (xrp.getName().equals("pattern")) {
                        CU.VIBRATION_HOLE[i] = xrp.getAttributeIntValue(0, 0);
                        xrp.next();
                        xrp.next();
                    }
                }
            } else if (xrp.getName().equals("v_ending")) {
                int count2 = xrp.getAttributeIntValue(0, 0);
                CU.VIBRATION_END = new long[count2];
                xrp.next();
                for (int i2 = 0; i2 < count2; i2++) {
                    if (xrp.getName().equals("pattern")) {
                        CU.VIBRATION_END[i2] = xrp.getAttributeIntValue(0, 0);
                        xrp.next();
                        xrp.next();
                    }
                }
            } else if (xrp.getName().equals("end_ratio")) {
                CU.END_RATIO = xrp.getAttributeFloatValue(0, 1.3f);
            } else if (xrp.getName().equals("hole_ratio")) {
                CU.HOLE_RATIO = xrp.getAttributeFloatValue(0, 1.1f);
            } else if (xrp.getName().equals("ball_ratio")) {
                CU.BALL_RATIO = xrp.getAttributeFloatValue(0, 1.53f);
            } else if (xrp.getName().equals("end_anim_ratio")) {
                CU.END_ANIM_RATIO = xrp.getAttributeFloatValue(0, 2.13f);
            } else if (xrp.getName().equals("hole_anim_ratio")) {
                CU.HOLE_ANIM_RATIO = xrp.getAttributeFloatValue(0, 1.333f);
            }
            while (xrp.getEventType() != 3) {
                xrp.next();
            }
            xrp.next();
        }
        xrp.close();
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean onSearchRequested() {
        return false;
    }
}
