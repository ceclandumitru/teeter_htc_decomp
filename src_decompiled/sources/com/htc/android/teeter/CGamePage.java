package com.htc.android.teeter;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

public final class CGamePage {
    static final /* synthetic */ boolean $assertionsDisabled;
    private Point ballPos;
    private Activity mActivity;
    private CBall mBall;
    private GameView mGameView;
    private ImageView mHoleAnimView;
    private final int half = (int) (CU.BALL_RATIO * CU.BALL_RADIUS);
    private CAnimDrawable mEndAnimDr = new CAnimDrawable();
    private CAnimDrawable mHoleAnimDr = new CAnimDrawable();

    static {
        $assertionsDisabled = !CGamePage.class.desiredAssertionStatus();
    }

    public CGamePage(Activity activity) {
        this.mActivity = activity;
        this.mGameView = new GameView(this.mActivity);
        BitmapFactory.Options option = new BitmapFactory.Options();
        option.inScaled = false;
        Bitmap endAnimBmp = BitmapFactory.decodeResource(this.mActivity.getResources(), R.drawable.end_anim, option);
        int squareCount = endAnimBmp.getWidth() / endAnimBmp.getHeight();
        int height = endAnimBmp.getHeight();
        System.gc();
        for (int i = 0; i < squareCount; i++) {
            Bitmap aBmp = Bitmap.createBitmap(endAnimBmp, i * height, 0, height, height);
            BitmapDrawable dr = new BitmapDrawable(this.mActivity.getResources(), aBmp);
            this.mEndAnimDr.addFrame(dr, 50);
        }
        endAnimBmp.recycle();
        for (int i2 = 0; i2 < 20; i2++) {
            Bitmap aBmp2 = BitmapFactory.decodeResource(this.mActivity.getResources(), R.drawable.hole_anim_001 + i2, option);
            this.mHoleAnimDr.addFrame(new BitmapDrawable(this.mActivity.getResources(), aBmp2), 45 - (i2 * 2));
        }
        this.ballPos = new Point();
    }

    public View fnCreateView() {
        if (!$assertionsDisabled && CU.BG_BMP == null) {
            throw new AssertionError();
        }
        BitmapDrawable dr = new BitmapDrawable(this.mActivity.getResources(), CU.BG_BMP);
        this.mGameView.setBackgroundDrawable(dr);
        this.mGameView.setBallSize(this.half * 2, this.half * 2);
        this.mHoleAnimView = new ImageView(this.mActivity);
        int diameter = ((int) (CU.HOLE_ANIM_RATIO * CU.BALL_RADIUS)) * 2;
        FrameLayout.LayoutParams holeParam = new FrameLayout.LayoutParams(diameter, diameter);
        holeParam.gravity = 51;
        this.mGameView.addView(this.mHoleAnimView, holeParam);
        return this.mGameView;
    }

    public void fnClearGameView() {
        this.mGameView.removeAllViews();
        this.mBall = null;
        this.mGameView.setBackgroundDrawable(null);
    }

    public void fnAttachBall(CBall ball) {
        this.mBall = ball;
        this.mGameView.showBall(true);
        fnInvalidate();
        this.mHoleAnimView.setBackgroundDrawable(null);
    }

    public void fnInvalidate() {
        this.mBall.fnGetCenter(this.ballPos);
        this.mGameView.setBallPos(this.ballPos.x - this.half, this.ballPos.y - this.half);
    }

    public void fnPlayEndingAnimation(Message playEndMsg) {
        this.mGameView.showBall(false);
        ImageView aImageView = new ImageView(this.mActivity);
        aImageView.setBackgroundDrawable(this.mEndAnimDr);
        int radius = (int) (CU.END_ANIM_RATIO * CU.BALL_RADIUS);
        FrameLayout.LayoutParams endParam = new FrameLayout.LayoutParams(radius * 2, radius * 2);
        endParam.gravity = 51;
        ((ViewGroup.MarginLayoutParams) endParam).leftMargin = CL.end.x - radius;
        ((ViewGroup.MarginLayoutParams) endParam).topMargin = CL.end.y - radius;
        this.mGameView.addView(aImageView, endParam);
        this.mGameView.showBall(false);
        this.mEndAnimDr.fnSetPlayEndMsg(playEndMsg);
        this.mEndAnimDr.start();
    }

    public void fnPlayHoleAnimation(Point holePos, Message playEndMsg) {
        this.mGameView.showBall(false);
        if (holePos != null) {
            this.mHoleAnimDr.fnSetPlayEndMsg(playEndMsg);
            int radius = (int) (CU.HOLE_ANIM_RATIO * CU.BALL_RADIUS);
            FrameLayout.LayoutParams param = new FrameLayout.LayoutParams(radius * 2, radius * 2);
            ((ViewGroup.MarginLayoutParams) param).leftMargin = holePos.x - radius;
            ((ViewGroup.MarginLayoutParams) param).topMargin = holePos.y - radius;
            param.gravity = 51;
            this.mHoleAnimView.setBackgroundDrawable(this.mHoleAnimDr);
            this.mGameView.updateViewLayout(this.mHoleAnimView, param);
            this.mHoleAnimView.setPivotX(this.mHoleAnimView.getWidth() / 2);
            this.mHoleAnimView.setPivotY(this.mHoleAnimView.getWidth() / 2);
            this.mHoleAnimView.setRotation(this.mBall.getInHoleDegree());
            this.mHoleAnimDr.start();
        }
    }

    public final class CAnimDrawable extends AnimationDrawable {
        private Message mPlayEndMsg;
        private int mPlayingCount = 0;

        public CAnimDrawable() {
        }

        public void fnSetPlayEndMsg(Message msg) {
            this.mPlayEndMsg = msg;
        }

        @Override // android.graphics.drawable.AnimationDrawable, java.lang.Runnable
        public void run() {
            super.run();
            if (this.mPlayingCount >= getNumberOfFrames() - 1) {
                this.mPlayingCount = 0;
                this.mPlayEndMsg.sendToTarget();
                stop();
                return;
            }
            this.mPlayingCount++;
        }
    }

    public void clearMemory() {
        this.ballPos = null;
        this.mActivity = null;
        if (this.mBall != null) {
            this.mBall.clearMemory();
        }
        this.mBall = null;
        this.mEndAnimDr = null;
        this.mGameView = null;
        this.mHoleAnimDr = null;
        this.mHoleAnimView = null;
    }
}
