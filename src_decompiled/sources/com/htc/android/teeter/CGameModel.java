package com.htc.android.teeter;

import android.app.Activity;
import android.graphics.Point;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import com.htc.android.teeter.utils.TTConstants;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

public class CGameModel {
    static final /* synthetic */ boolean $assertionsDisabled;
    public static final int BALL_INFO_CLEAR = 0;
    public static final int BALL_INFO_RELOAD = 1;
    public static final int START_CONTINUE = 3;
    public static final int START_NEWGAME = 1;
    public static final int START_NEWGAME_NEED_INIT = 2;
    public static final int START_NEXTLEVEL = 4;
    public static final int STATE_FINISH_GAME = 7;
    public static final int STATE_FINISH_LEVEL = 6;
    public static final int STATE_INITIALIZED = 2;
    public static final int STATE_NORMAL = 5;
    public static final int STATE_NOT_INITIALIZED = 1;
    public static final int STATE_PAUSED = 8;
    public static final int STATE_STOPPED = 4;
    public static final int STATE_UNDIFINED = 0;
    public static final int STATE_UNINITIALIZED = 3;
    private static final String STORAGE_FILENAME = "current.state";
    private static final String STORAGE_FILENAME_BAK = "current.statebak";
    private CTeeterActivity mActivity;
    private CBall mBall;
    private CDispMgr mDispMgr;
    private CLoadingHandler mLHandler;
    private CBGLoadingThread mThread;
    private int locker = 3;
    private int mGameState = 1;
    private boolean mIsFileSaved = false;
    private Point mBallPos = new Point(0, 0);
    private Vector mVelocity = new Vector(0, 0);
    private Vector mAccelerate = new Vector(0, 0);
    private CGameHandler mHandler = new CGameHandler();

    static {
        $assertionsDisabled = !CGameModel.class.desiredAssertionStatus();
    }

    public class CGameHandler extends Handler {
        private long mLastTime;

        public CGameHandler() {
        }

        public void resetTimeElapse() {
            this.mLastTime = 0L;
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    if (CGameModel.this.mBall != null) {
                        int state = CGameModel.this.mBall.fnCheckStatus();
                        switch (state) {
                            case 0:
                                long currentTime = System.currentTimeMillis();
                                if (this.mLastTime == 0) {
                                    CGameModel.this.mBall.updateAttribute(20);
                                } else {
                                    CGameModel.this.mBall.updateAttribute((int) (currentTime - this.mLastTime));
                                }
                                CGameModel.this.mDispMgr.fnInvalidate();
                                this.mLastTime = currentTime;
                                Message redrawMsg = Message.obtain(this, 1);
                                sendMessageDelayed(redrawMsg, 20L);
                                break;
                            case 1:
                                CGameModel.this.lockTimer("CGameModel-STATE_AT_HOLE");
                                CGameModel.this.fnStop();
                                Message holeAnimEndMsg = Message.obtain(this, 4);
                                CGameModel.this.mDispMgr.fnPlayHoleEffect(holeAnimEndMsg);
                                CS.sfnFallInHole();
                                this.mLastTime = 0L;
                                break;
                            case 2:
                                CU.TOUCHABLE = false;
                                CGameModel.this.mGameState = 6;
                                CGameModel.this.lockTimer("CGameModel-STATE_AT_END");
                                CGameModel.this.fnStop();
                                Message playEndMsg = Message.obtain(this, 2);
                                CGameModel.this.mDispMgr.fnPlayEndingEffect(playEndMsg);
                                this.mLastTime = 0L;
                                break;
                        }
                    }
                    break;
                case 2:
                    if (CGameModel.this.mBall != null) {
                        CGameModel.this.mBall.fnReset(CL.begin, new Vector(0, 0), new Vector(0, 0));
                        CGameModel.this.mDispMgr.fnShowScorePage();
                    }
                    this.mLastTime = 0L;
                    break;
                case 4:
                    CGameModel.this.fnResetBallInfo(1);
                    CGameModel.this.fnStart(CU.LEVEL, 3);
                    this.mLastTime = 0L;
                    break;
            }
        }
    }

    public CGameModel(Activity activity) {
        this.mActivity = (CTeeterActivity) activity;
        this.mDispMgr = new CDispMgr(this.mActivity);
    }

    public boolean fnInitialize() {
        this.mGameState = 2;
        boolean isFileExisted = fnExtractSavedFile(STORAGE_FILENAME);
        if (isFileExisted) {
            lockTimer("CGameModel-fnInitialize()-fnIsSavedFileExisted");
            new Thread() { // from class: com.htc.android.teeter.CGameModel.1
                @Override // java.lang.Thread, java.lang.Runnable
                public void run() throws Throwable {
                    CGameModel.this.fnSaveGameState(CGameModel.STORAGE_FILENAME_BAK);
                }
            }.start();
            this.mIsFileSaved = false;
        } else {
            isFileExisted = fnExtractSavedFile(STORAGE_FILENAME_BAK);
            if (isFileExisted) {
                lockTimer("CGameModel-fnInitialize()-fnIsSavedFileExisted");
                new Thread() { // from class: com.htc.android.teeter.CGameModel.2
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() throws Throwable {
                        CGameModel.this.fnSaveGameState(CGameModel.STORAGE_FILENAME);
                    }
                }.start();
                this.mIsFileSaved = false;
            }
        }
        this.mThread = new CBGLoadingThread(this.mActivity, CU.LEVEL);
        this.mThread.start();
        this.mLHandler = new CLoadingHandler(this.mThread, true);
        unlockTimer("CGameModel-fnInitialize()");
        CU.TIMER_GO = true;
        Message msg = Message.obtain(this.mLHandler, 0);
        this.mLHandler.sendMessageAtFrontOfQueue(msg);
        try {
            this.mLHandler.mThread.join();
        } catch (InterruptedException e) {
        }
        return isFileExisted;
    }

    public void clearMemory() {
        if (this.mGameState == 7) {
            fnResetBallInfo(0);
            boolean exists = fnIsSavedFileExisted();
            if (exists) {
                this.mActivity.deleteFile(STORAGE_FILENAME);
            }
        } else {
            this.mGameState = 3;
            if (!this.mIsFileSaved) {
                this.mIsFileSaved = true;
                fnSaveGameState(STORAGE_FILENAME);
            }
        }
        if (this.mHandler != null) {
            this.mHandler.removeMessages(1);
            this.mHandler.resetTimeElapse();
        }
        if (this.mLHandler != null) {
            this.mLHandler.removeMessages(0);
        }
        if (this.mBall != null) {
            this.mBall.clearMemory();
        }
        this.mBall = null;
        if (this.mDispMgr != null) {
            this.mDispMgr.clearMemory();
        }
        this.mDispMgr = null;
        this.mActivity = null;
        this.mBallPos = null;
        this.mVelocity = null;
        this.mAccelerate = null;
        this.mHandler = null;
        this.mThread = null;
    }

    public boolean fnStart(int level, int nStartCode) {
        switch (nStartCode) {
            case 1:
                fnResetBallInfo(1);
                CS.sfnReset();
                break;
            case 2:
                CS.sfnReset();
                this.mDispMgr.fnClearGamePage();
                this.mThread = new CBGLoadingThread(this.mActivity, CU.LEVEL);
                this.mThread.start();
                this.mLHandler = new CLoadingHandler(this.mThread, false);
                Message msg = Message.obtain(this.mLHandler, 0);
                this.mLHandler.sendMessageAtFrontOfQueue(msg);
                break;
            case 3:
                unlockTimer("CGameModel-START_CONTINUE()");
                fnStartInternal();
                break;
            case 4:
                this.mDispMgr.fnClearGamePage();
                fnResetBallInfo(1);
                this.mDispMgr.fnShowGamePage();
                unlockTimer("CGameModel-START_NEXTLEVEL()");
                fnStartInternal();
                break;
            default:
                if (!$assertionsDisabled) {
                    throw new AssertionError();
                }
                break;
        }
        CU.TOUCHABLE = true;
        return true;
    }

    public void lockTimer(String name) {
        this.locker++;
        Log.i(TTConstants.TEETER, "Locker = " + this.locker + " lock by " + name);
    }

    public void unlockTimer(String name) {
        this.locker--;
        Log.i(TTConstants.TEETER, "Locker = " + this.locker + " unlock by " + name);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean fnStartInternal() {
        if (this.locker <= 0) {
            this.locker = 0;
            this.mGameState = 5;
            this.mHandler.removeMessages(1);
            Message msg = Message.obtain(this.mHandler, 1, Integer.valueOf(CU.RESTART_DELAY));
            this.mHandler.sendMessageDelayed(msg, 1000L);
            this.mBall.fnStart(this.mBallPos, this.mVelocity, this.mAccelerate);
            this.mDispMgr.fnAttachBall(this.mBall);
            CS.sfnBeginLevel();
        }
        return true;
    }

    public void fnStop() {
        if (this.mHandler != null) {
            this.mHandler.removeMessages(1);
            this.mHandler.resetTimeElapse();
        }
        if (this.mLHandler != null) {
            this.mLHandler.removeMessages(0);
        }
        if (this.mBall != null && this.mGameState != 3) {
            this.mBall.fnGetCenter(this.mBallPos);
            this.mBall.fnGetVelocity(this.mVelocity);
            this.mBall.fnGetAccelerate(this.mAccelerate);
            this.mBall.fnStop();
        }
        if (this.mGameState != 7 && this.mGameState != 6 && this.mGameState != 8) {
            this.mGameState = 4;
        }
        if (this.mGameState != 7 && this.mGameState != 6) {
            CS.sfnPauseRecord();
        } else {
            CS.sfnEndLevel();
        }
    }

    public void stopSensor() {
        if (this.mBall != null) {
            this.mBall.stopSensor();
        }
    }

    public int fnGetGameState() {
        return this.mGameState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fnResetBallInfo(int mode) {
        if (this.mBallPos == null) {
            this.mBallPos = new Point();
        }
        if (mode == 0) {
            this.mBallPos.set(0, 0);
        } else if (mode == 1) {
            this.mBallPos.set(CL.begin.x, CL.begin.y);
        }
        if (this.mVelocity == null) {
            this.mVelocity = new Vector();
        }
        this.mVelocity.set(0, 0);
        if (this.mAccelerate == null) {
            this.mAccelerate = new Vector();
        }
        this.mAccelerate.set(0, 0);
    }

    public void fnSaveGameState(String name) throws Throwable {
        DataOutputStream dos;
        FileOutputStream fos = null;
        DataOutputStream dos2 = null;
        try {
            try {
                fos = this.mActivity.openFileOutput(name, 2);
                dos = new DataOutputStream(fos);
            } catch (Exception e) {
                e = e;
            }
        } catch (Throwable th) {
            th = th;
        }
        try {
            dos.writeInt(CU.LEVEL);
            dos.writeBoolean(CS.sfnGetPausedState());
            dos.writeLong(CS.sfnGetLevelTime());
            dos.writeLong(CS.sfnGetTotalTime());
            dos.writeInt(CS.sfnGetLevelAttempt());
            dos.writeInt(CS.sfnGetTotalAttempt());
            dos.writeInt(this.mBallPos.x);
            dos.writeInt(this.mBallPos.y);
            dos.writeInt(((Point) this.mVelocity).x);
            dos.writeInt(((Point) this.mVelocity).y);
            dos.writeInt(((Point) this.mAccelerate).x);
            dos.writeInt(((Point) this.mAccelerate).y);
            dos.writeInt(this.mGameState);
            dos.flush();
            if (dos != null) {
                try {
                    dos.close();
                } catch (IOException e2) {
                    e2.printStackTrace();
                }
            }
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e3) {
                    e3.printStackTrace();
                }
            }
        } catch (Exception e4) {
            e = e4;
            dos2 = dos;
            e.printStackTrace();
            if (dos2 != null) {
                try {
                    dos2.close();
                } catch (IOException e5) {
                    e5.printStackTrace();
                }
            }
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e6) {
                    e6.printStackTrace();
                }
            }
        } catch (Throwable th2) {
            th = th2;
            dos2 = dos;
            if (dos2 != null) {
                try {
                    dos2.close();
                } catch (IOException e7) {
                    e7.printStackTrace();
                }
            }
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e8) {
                    e8.printStackTrace();
                }
            }
            throw th;
        }
    }

    public boolean fnExtractSavedFile(String name) throws Throwable {
        boolean z;
        DataInputStream dis;
        FileInputStream fis = null;
        DataInputStream dis2 = null;
        try {
            try {
                fis = this.mActivity.openFileInput(name);
                dis = new DataInputStream(fis);
            } catch (Throwable th) {
                th = th;
            }
        } catch (Exception e) {
            e = e;
        }
        try {
            CU.LEVEL = dis.readInt();
            CS.sfnSetPausedState(dis.readBoolean());
            CS.sfnSetLevelTime(dis.readLong());
            CS.sfnSetTotalTime(dis.readLong());
            CS.sfnSetLevelAttempt(dis.readInt());
            CS.sfnSetTotalAttempt(dis.readInt());
            this.mBallPos.set(dis.readInt(), dis.readInt());
            this.mVelocity.set(dis.readInt(), dis.readInt());
            this.mAccelerate.set(dis.readInt(), dis.readInt());
            this.mGameState = dis.readInt();
            if (dis != null) {
                try {
                    dis.close();
                } catch (IOException e2) {
                    e2.printStackTrace();
                }
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e3) {
                    e3.printStackTrace();
                }
            }
            z = true;
            dis2 = dis;
        } catch (Exception e4) {
            e = e4;
            dis2 = dis;
            e.printStackTrace();
            z = false;
            if (dis2 != null) {
                try {
                    dis2.close();
                } catch (IOException e5) {
                    e5.printStackTrace();
                }
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e6) {
                    e6.printStackTrace();
                }
            }
            return z;
        } catch (Throwable th2) {
            th = th2;
            dis2 = dis;
            if (dis2 != null) {
                try {
                    dis2.close();
                } catch (IOException e7) {
                    e7.printStackTrace();
                }
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e8) {
                    e8.printStackTrace();
                }
            }
            throw th;
        }
        return z;
    }

    public boolean fnIsSavedFileExisted() throws IOException {
        try {
            FileInputStream fis = this.mActivity.openFileInput(STORAGE_FILENAME);
            fis.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            return false;
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        return true;
    }

    private class CLoadingHandler extends Handler {
        private Thread mThread;
        private boolean newBall;

        public CLoadingHandler(Thread thread, boolean newBall) {
            this.mThread = thread;
            this.newBall = newBall;
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws InterruptedException {
            if (this.mThread != null) {
                try {
                    this.mThread.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                CGameModel.this.mDispMgr.fnShowGamePage();
                if (this.newBall && CGameModel.this.mBall == null) {
                    CGameModel.this.mBall = new CBall(CGameModel.this.mActivity);
                }
                if (!this.newBall) {
                    CGameModel.this.fnResetBallInfo(1);
                }
                CGameModel.this.unlockTimer("CGameModel-CLoadingHandler");
                if (CU.TIMER_GO) {
                    CU.TIMER_GO = false;
                    CGameModel.this.fnStartInternal();
                }
            }
        }
    }

    public void gameFinish() {
        this.mGameState = 7;
    }

    public void gamePause() {
        this.mGameState = 8;
    }
}
