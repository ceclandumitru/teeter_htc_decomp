package com.htc.android.teeter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.widget.FrameLayout;

public class GameView extends FrameLayout {
    private Bitmap mBallBitmap;
    private Point mBallPoint;
    private Context mContext;
    private long mFadeInStart;
    private Paint mPaint;
    private boolean mShowBall;

    public GameView(Context context) {
        super(context);
        this.mBallPoint = new Point();
        this.mPaint = new Paint();
        this.mContext = context;
    }

    public void showBall(boolean show) {
        this.mShowBall = show;
        if (this.mShowBall) {
            this.mFadeInStart = System.currentTimeMillis();
        }
    }

    public void setBallSize(int newWidth, int newHeight) {
        Bitmap source = BitmapFactory.decodeResource(this.mContext.getResources(), R.drawable.ball);
        int width = source.getWidth();
        int height = source.getHeight();
        float scaleWidth = newWidth / width;
        float scaleHeight = newHeight / height;
        Matrix matrix = new Matrix();
        matrix.postScale(scaleWidth, scaleHeight);
        this.mBallBitmap = Bitmap.createBitmap(source, 0, 0, width, height, matrix, false);
    }

    public void setBallPos(int l, int t) {
        if (this.mBallPoint.x != l || this.mBallPoint.y != t) {
            this.mBallPoint.x = l;
            this.mBallPoint.y = t;
            invalidate(this.mBallPoint.x, this.mBallPoint.y, this.mBallPoint.x + this.mBallBitmap.getWidth(), this.mBallPoint.y + this.mBallBitmap.getHeight());
        }
    }

    @Override // android.view.View
    public void onDraw(Canvas canvas) {
        if (this.mShowBall) {
            long timeElapse = System.currentTimeMillis() - this.mFadeInStart;
            if (timeElapse < 500) {
                this.mPaint.setAlpha((int) (timeElapse / 2));
                canvas.drawBitmap(this.mBallBitmap, this.mBallPoint.x, this.mBallPoint.y, this.mPaint);
                invalidate(this.mBallPoint.x, this.mBallPoint.y, this.mBallPoint.x + this.mBallBitmap.getWidth(), this.mBallPoint.y + this.mBallBitmap.getHeight());
                return;
            }
            canvas.drawBitmap(this.mBallBitmap, this.mBallPoint.x, this.mBallPoint.y, (Paint) null);
        }
    }
}
