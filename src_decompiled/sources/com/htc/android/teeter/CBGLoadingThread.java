package com.htc.android.teeter;

import android.app.Activity;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.NinePatchDrawable;
import android.util.Log;
import com.htc.android.teeter.utils.TTConstants;
import java.io.IOException;
import java.util.ArrayList;
import org.xmlpull.v1.XmlPullParserException;

public class CBGLoadingThread extends Thread {
    private static Bitmap mBmpEnd;
    private static Bitmap mBmpHole;
    private static Bitmap mBmpShadowB;
    private static Bitmap mBmpShadowL;
    private static Bitmap mBmpShadowR;
    private static Bitmap mBmpShadowT;
    private static NinePatchDrawable mNinePatchShadowDrawable;
    private Activity mActivity;
    private int mLevel;

    CBGLoadingThread(Activity aActivity, int nLevel) {
        this.mActivity = aActivity;
        this.mLevel = nLevel;
        System.gc();
        BitmapFactory.Options option = new BitmapFactory.Options();
        option.inScaled = false;
        int newShadowId = this.mActivity.getResources().getIdentifier("teeter_bar_shadow", "drawable", this.mActivity.getPackageName());
        if (mBmpEnd == null) {
            mBmpEnd = BitmapFactory.decodeResource(aActivity.getResources(), R.drawable.end, option);
        }
        if (mBmpHole == null) {
            mBmpHole = BitmapFactory.decodeResource(aActivity.getResources(), R.drawable.hole, option);
        }
        if (newShadowId != 0) {
            if (mNinePatchShadowDrawable == null) {
                mNinePatchShadowDrawable = (NinePatchDrawable) this.mActivity.getResources().getDrawable(newShadowId);
            }
        } else {
            int shadowTopId = this.mActivity.getResources().getIdentifier("shadow_top", "drawable", this.mActivity.getPackageName());
            int shadowBottomId = this.mActivity.getResources().getIdentifier("shadow_bottom", "drawable", this.mActivity.getPackageName());
            int shadowRightId = this.mActivity.getResources().getIdentifier("shadow_right", "drawable", this.mActivity.getPackageName());
            int shadowLeftId = this.mActivity.getResources().getIdentifier("shadow_left", "drawable", this.mActivity.getPackageName());
            if (mBmpShadowT == null) {
                mBmpShadowT = BitmapFactory.decodeResource(aActivity.getResources(), shadowTopId, option);
            }
            if (mBmpShadowB == null) {
                mBmpShadowB = BitmapFactory.decodeResource(aActivity.getResources(), shadowBottomId, option);
            }
            if (mBmpShadowR == null) {
                mBmpShadowR = BitmapFactory.decodeResource(aActivity.getResources(), shadowRightId, option);
            }
            if (mBmpShadowL == null) {
                mBmpShadowL = BitmapFactory.decodeResource(aActivity.getResources(), shadowLeftId, option);
            }
        }
        if (mBmpEnd.isRecycled()) {
            mBmpEnd = BitmapFactory.decodeResource(aActivity.getResources(), R.drawable.end, option);
            Log.w(TTConstants.TEETER, "BmpEnd is recycled.");
        }
        if (mBmpHole.isRecycled()) {
            mBmpHole = BitmapFactory.decodeResource(aActivity.getResources(), R.drawable.hole, option);
            Log.w(TTConstants.TEETER, "BmpHole is recycled.");
        }
    }

    public static void clearMemory() {
        if (mBmpHole != null) {
            mBmpHole.recycle();
        }
        mBmpHole = null;
        if (mBmpEnd != null) {
            mBmpEnd.recycle();
        }
        mBmpEnd = null;
        if (mBmpShadowB != null) {
            mBmpShadowB.recycle();
        }
        mBmpShadowB = null;
        if (mBmpShadowT != null) {
            mBmpShadowT.recycle();
        }
        mBmpShadowT = null;
        if (mBmpShadowR != null) {
            mBmpShadowR.recycle();
        }
        mBmpShadowR = null;
        if (mBmpShadowL != null) {
            mBmpShadowL.recycle();
        }
        mBmpShadowL = null;
    }

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() throws Resources.NotFoundException {
        fnResetLevel();
        try {
            fnParseLevelFile(this.mLevel);
        } catch (IOException e) {
        } catch (XmlPullParserException e2) {
        }
        Bitmap oldBitmap = CU.BG_BMP;
        CU.BG_BMP = fnCreateBG();
        if (oldBitmap != null) {
            oldBitmap.recycle();
        }
        this.mActivity = null;
    }

    private void fnResetLevel() {
        if (CL.begin != null) {
            CL.begin.set(0, 0);
        } else {
            CL.begin = new Point(0, 0);
        }
        CL.end = null;
        CL.holes = new Point[0];
        CL.walls = new Rect[0];
        CL.walls_big = new Rect[0];
        CL.mIsFacet = false;
    }

    private void fnParseLevelFile(int nLevel) throws XmlPullParserException, Resources.NotFoundException, IOException {
        XmlResourceParser xrp = this.mActivity.getResources().getXml((R.xml.level001 + nLevel) - 1);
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
            if (xrp.getName().equals("begin")) {
                CL.begin.set(xrp.getAttributeIntValue(0, -1), xrp.getAttributeIntValue(1, -1));
            } else if (xrp.getName().equals("end")) {
                CL.end = new Point(xrp.getAttributeIntValue(0, -1), xrp.getAttributeIntValue(1, -1));
            } else if (xrp.getName().equals("walls")) {
                int count = xrp.getAttributeIntValue(0, 0);
                CL.walls = new Rect[count];
                CL.walls_big = new Rect[count];
                xrp.next();
                for (int i = 0; i < count; i++) {
                    if (xrp.getName().equals("wall")) {
                        CL.walls[i] = new Rect(xrp.getAttributeIntValue(0, -1), xrp.getAttributeIntValue(1, -1), xrp.getAttributeIntValue(2, -1), xrp.getAttributeIntValue(3, -1));
                        CL.walls_big[i] = CL.modifyRect(CL.walls[i]);
                        xrp.next();
                        xrp.next();
                    }
                }
            } else if (xrp.getName().equals("holes")) {
                int count2 = xrp.getAttributeIntValue(0, 0);
                CL.holes = new Point[count2];
                xrp.next();
                for (int i2 = 0; i2 < count2; i2++) {
                    if (xrp.getName().equals("hole")) {
                        CL.holes[i2] = new Point(xrp.getAttributeIntValue(0, -1), xrp.getAttributeIntValue(1, -1));
                        xrp.next();
                        xrp.next();
                    }
                }
            } else if (xrp.getName().equals("background")) {
                CL.mIsFacet = xrp.getAttributeIntValue(0, -1) == 0;
            }
            while (xrp.getEventType() != 3) {
                xrp.next();
            }
            xrp.next();
        }
        xrp.close();
        CBall.updateWallInfo();
    }

    private Bitmap fnCreateBG() throws Resources.NotFoundException {
        Bitmap viewBmp;
        System.gc();
        BitmapFactory.Options option = new BitmapFactory.Options();
        option.inScaled = false;
        option.inMutable = true;
        option.inPurgeable = true;
        ArrayList<Bitmap> wallArray = new ArrayList<>();
        if (CL.mIsFacet) {
            viewBmp = BitmapFactory.decodeResource(this.mActivity.getResources(), R.drawable.facet, option);
        } else {
            viewBmp = BitmapFactory.decodeResource(this.mActivity.getResources(), R.drawable.maze, option);
        }
        Canvas canvas = new Canvas(viewBmp);
        if (CL.mIsFacet && CL.isDiamondNull()) {
            CL.initAccleration(this.mActivity.getResources());
        }
        fnDrawHoleOnBG(canvas, CL.end, CU.END_RATIO * CU.END_RADIUS * 2.0f, mBmpEnd);
        int w = mBmpHole.getWidth();
        int h = mBmpHole.getHeight();
        Matrix matrix = new Matrix();
        float targetWidth = CU.HOLE_RATIO * CU.HOLE_RADIUS * 2.0f;
        matrix.setScale(targetWidth / w, targetWidth / h);
        Bitmap scaledBmp = Bitmap.createBitmap(mBmpHole, 0, 0, w, h, matrix, true);
        for (int i = 0; i < CL.holes.length; i++) {
            canvas.drawBitmap(scaledBmp, CL.holes[i].x - (targetWidth / 2.0f), CL.holes[i].y - (targetWidth / 2.0f), (Paint) null);
        }
        for (int i2 = 0; i2 < CL.walls.length; i2++) {
            wallArray.add(i2, Bitmap.createBitmap(viewBmp, CL.walls[i2].left, CL.walls[i2].top, CL.walls[i2].width(), CL.walls[i2].height()));
        }
        Rect rSrc = new Rect();
        Rect rDst = new Rect();
        int safeCounter = 0;
        if (mNinePatchShadowDrawable != null) {
            Rect[] walls = new Rect[CL.walls.length];
            for (int k = 0; k < CL.walls.length; k++) {
                walls[k] = new Rect(CL.walls[k]);
                int width = walls[k].width() + CU.WALL_PADDING_LEFT + CU.WALL_PADDING_RIGHT;
                int height = walls[k].height() + CU.WALL_PADDING_TOP + CU.WALL_PADDING_BOTTOM;
                mNinePatchShadowDrawable.setBounds(new Rect(0, 0, width, height));
                Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                mNinePatchShadowDrawable.draw(c);
                c.drawBitmap(b, 0.0f, 0.0f, (Paint) null);
                canvas.drawBitmap(b, walls[k].left - CU.WALL_PADDING_LEFT, walls[k].top - CU.WALL_PADDING_TOP, (Paint) null);
                b.recycle();
            }
        } else {
            int i3 = 0;
            while (safeCounter < 3 && i3 < CL.walls.length) {
                try {
                    fnGetLeftSRects(CL.walls[i3], rSrc, rDst);
                    Bitmap divBmp = Bitmap.createBitmap(mBmpShadowL, rSrc.left, rSrc.top, rSrc.width(), rSrc.height());
                    canvas.drawBitmap(divBmp, rDst.left, rDst.top, (Paint) null);
                    divBmp.recycle();
                    fnGetTopSRects(CL.walls[i3], rSrc, rDst);
                    Bitmap divBmp2 = Bitmap.createBitmap(mBmpShadowT, rSrc.left, rSrc.top, rSrc.width(), rSrc.height());
                    canvas.drawBitmap(divBmp2, rDst.left, rDst.top, (Paint) null);
                    divBmp2.recycle();
                    fnGetRightSRects(CL.walls[i3], rSrc, rDst);
                    int left = rSrc.left - (mBmpShadowT.getWidth() - mBmpShadowR.getWidth());
                    Bitmap divBmp3 = Bitmap.createBitmap(mBmpShadowR, left, rSrc.top, rSrc.width(), rSrc.height());
                    canvas.drawBitmap(divBmp3, rDst.left, rDst.top, (Paint) null);
                    divBmp3.recycle();
                    fnGetBottomSRects(CL.walls[i3], rSrc, rDst);
                    int top = rSrc.top - (mBmpShadowL.getHeight() - mBmpShadowB.getHeight());
                    Bitmap divBmp4 = Bitmap.createBitmap(mBmpShadowB, rSrc.left, top, rSrc.width(), rSrc.height());
                    canvas.drawBitmap(divBmp4, rDst.left, rDst.top, (Paint) null);
                    divBmp4.recycle();
                } catch (IllegalArgumentException e) {
                    safeCounter++;
                    i3--;
                }
                i3++;
            }
        }
        for (int k2 = 0; k2 < CL.walls.length; k2++) {
            Bitmap wallDivBmp = wallArray.get(k2);
            canvas.drawBitmap(wallDivBmp, CL.walls[k2].left, CL.walls[k2].top, (Paint) null);
            wallDivBmp.recycle();
        }
        wallArray.clear();
        if (CU.DEBUG) {
            Paint p = new Paint();
            p.setColor(Color.argb(70, 0, 255, 0));
            canvas.drawRect(new Rect(0, 220, 100, 320), p);
            p.setColor(Color.argb(130, 255, 0, 0));
            canvas.drawRect(new Rect(380, 220, 480, 320), p);
            p.setColor(Color.argb(70, 0, 0, 255));
            p.setTextSize(40.0f);
            canvas.drawText("HOLE", 0.0f, 290.0f, p);
            canvas.drawText("END", 395.0f, 290.0f, p);
            p.setColor(Color.argb(255, 0, 0, 255));
            canvas.drawText("Lv:" + CU.LEVEL, 375.0f, 50.0f, p);
        }
        return viewBmp;
    }

    private void fnGetLeftSRects(Rect rOrg, Rect rSrc, Rect rDst) {
        int sw = ((CU.SHADOW_WIDTH - CU.SCREEN_WIDTH) / 2) - 3;
        int sh = ((CU.SHADOW_HEIGHT - CU.SCREEN_HEIGHT) / 2) - 3;
        Rect r = new Rect(rOrg);
        if (r.left > 0) {
            rDst.left = r.left - sw;
            rDst.right = r.left;
            rDst.top = r.top - sh;
            rDst.bottom = r.bottom;
            if (rDst.left < 0) {
                rDst.left = 0;
            }
            if (rDst.top < 0) {
                rDst.top = 0;
            }
            rSrc.right = sw;
            rSrc.left = rSrc.right - (rDst.right - rDst.left);
            rSrc.bottom = (r.bottom - r.top) + sh;
            rSrc.top = rSrc.bottom - (rDst.bottom - rDst.top);
        }
    }

    private void fnGetTopSRects(Rect rOrg, Rect rSrc, Rect rDst) {
        int sw = ((CU.SHADOW_WIDTH - CU.SCREEN_WIDTH) / 2) - 3;
        int sh = ((CU.SHADOW_HEIGHT - CU.SCREEN_HEIGHT) / 2) - 3;
        Rect r = new Rect(rOrg);
        if (r.top > 0) {
            rDst.top = r.top - sh;
            rDst.bottom = r.top;
            rDst.right = r.right + sh;
            rDst.left = r.left;
            if (rDst.top < 0) {
                rDst.top = 0;
            }
            if (rDst.right > CU.SCREEN_WIDTH) {
                rDst.right = CU.SCREEN_WIDTH;
            }
            rSrc.bottom = sh;
            rSrc.top = rSrc.bottom - (rDst.bottom - rDst.top);
            rSrc.left = (CU.SHADOW_WIDTH - sw) - (r.right - r.left);
            rSrc.right = rSrc.left + (rDst.right - rDst.left);
        }
    }

    private void fnGetRightSRects(Rect rOrg, Rect rSrc, Rect rDst) {
        int sw = ((CU.SHADOW_WIDTH - CU.SCREEN_WIDTH) / 2) - 3;
        int sh = ((CU.SHADOW_HEIGHT - CU.SCREEN_HEIGHT) / 2) - 3;
        Rect r = new Rect(rOrg);
        if (r.right < CU.SCREEN_WIDTH) {
            rDst.right = r.right + sw;
            rDst.left = r.right;
            rDst.bottom = r.bottom + sh;
            rDst.top = r.top;
            if (rDst.right > CU.SCREEN_WIDTH) {
                rDst.right = CU.SCREEN_WIDTH;
            }
            if (rDst.bottom > CU.SCREEN_HEIGHT) {
                rDst.bottom = CU.SCREEN_HEIGHT;
            }
            rSrc.left = CU.SHADOW_WIDTH - sw;
            rSrc.right = rSrc.left + (rDst.right - rDst.left);
            rSrc.top = (CU.SHADOW_HEIGHT - sh) - (r.bottom - r.top);
            rSrc.bottom = rSrc.top + (rDst.bottom - rDst.top);
        }
    }

    private void fnGetBottomSRects(Rect rOrg, Rect rSrc, Rect rDst) {
        int sw = ((CU.SHADOW_WIDTH - CU.SCREEN_WIDTH) / 2) - 3;
        int sh = ((CU.SHADOW_HEIGHT - CU.SCREEN_HEIGHT) / 2) - 3;
        Rect r = new Rect(rOrg);
        if (r.bottom < CU.SCREEN_HEIGHT) {
            rDst.bottom = r.bottom + sh;
            rDst.top = r.bottom;
            rDst.left = r.left - sw;
            rDst.right = r.right;
            if (r.bottom > CU.SCREEN_HEIGHT) {
                r.bottom = CU.SCREEN_HEIGHT;
            }
            if (r.left < 0) {
                r.left = 0;
            }
            rSrc.top = CU.SHADOW_HEIGHT - sh;
            rSrc.bottom = rSrc.top + (rDst.bottom - rDst.top);
            rSrc.right = (r.right - r.left) + sw;
            rSrc.left = rSrc.right - (rDst.right - rDst.left);
        }
    }

    public static void fnDrawHoleOnBG(Canvas canvas, Point dstP, float dstD, Bitmap srcBmp) {
        int w = srcBmp.getWidth();
        int h = srcBmp.getHeight();
        Matrix matrix = new Matrix();
        matrix.setScale(dstD / w, dstD / h);
        Bitmap scaledBmp = Bitmap.createBitmap(srcBmp, 0, 0, w, h, matrix, true);
        canvas.drawBitmap(scaledBmp, dstP.x - (dstD / 2.0f), dstP.y - (dstD / 2.0f), (Paint) null);
        if (scaledBmp != srcBmp) {
            scaledBmp.recycle();
        }
    }
}
