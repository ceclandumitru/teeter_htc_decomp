package com.htc.android.teeter;

import android.app.Activity;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Vibrator;

public class CBall implements SensorEventListener {
    private static Rect[] walls;
    private Vector currentDiamond;
    private int mFriction;
    private Activity mParent;
    private SensorManager mSensorManager;
    private Vibrator mVibrator;
    private int nextZone;
    private Rect wall;
    private static final int top = CU.BALL_RADIUS_BIG;
    private static final int left = CU.BALL_RADIUS_BIG;
    private static final int right = CU.S2B(CU.SCREEN_WIDTH - CU.BALL_RADIUS);
    private static final int bottom = CU.S2B(CU.SCREEN_HEIGHT - CU.BALL_RADIUS);
    private boolean firsttime = true;
    private boolean timerLock = false;
    private int ballZone = -1;
    private long idleTimer = 0;
    private long idleStemp = 0;
    private boolean keep_awake = true;
    private final int POWER_IDLE = 0;
    private final int POWER_AWAKE = 1;
    private int mPowerState = 1;
    float[] sensorValue = new float[3];
    private Point ballPos = translateCL(CL.begin);
    private Point nextPos = new Point(this.ballPos);
    private Vector mVelocity = new Vector(0, 0);
    private Vector mAccleration = new Vector(0, 0);
    private Vector mTempVector = new Vector(0, 0);
    private int mState = 0;
    private float[] mSensorValue = {0.0f, 0.0f, 0.0f};
    private float[] mSensorValue_old = {0.0f, 0.0f, 0.0f};

    public CBall(Activity parent) {
        this.mParent = parent;
        this.mVibrator = (Vibrator) parent.getSystemService("vibrator");
        this.mSensorManager = (SensorManager) this.mParent.getSystemService("sensor");
    }

    public void fnStart(Point begin, Vector v, Vector a) {
        if (!this.timerLock) {
            this.timerLock = true;
            fnReset(begin, v, a);
            if (this.firsttime) {
                this.firsttime = false;
                this.mSensorManager.registerListener(this, this.mSensorManager.getDefaultSensor(1), 1);
            }
            this.mPowerState = 1;
        }
    }

    public void fnStop() {
        this.mState = 3;
        this.timerLock = false;
    }

    public void stopSensor() {
        this.firsttime = true;
        this.mSensorManager.unregisterListener(this);
    }

    public void fnReset(Point begin, Vector v, Vector a) {
        if (begin != null) {
            this.ballPos = translateCL(begin);
            this.nextPos = new Point(this.ballPos);
        }
        if (v != null) {
            this.mVelocity.set(((Point) v).x, ((Point) v).y);
        }
        if (a != null) {
            this.mAccleration.set(((Point) a).x, ((Point) a).y);
        }
        this.mState = 0;
    }

    public void updateAttribute(int elapseMinisec) {
        this.mState = updateState();
        if (this.mState == 0) {
            updatemAccleration();
            updatemVelocity(elapseMinisec);
            this.nextPos.x += ((Point) this.mVelocity).x;
            this.nextPos.y += ((Point) this.mVelocity).y;
            wallContactFix();
            screenContactFix();
            wallContactControl();
            screenContactControl();
            int V = this.mVelocity.length();
            if (V > CU.MAX_SPEED) {
                float ratio = CU.MAX_SPEED / V;
                ((Point) this.mVelocity).x = (int) (((Point) r2).x * ratio);
                ((Point) this.mVelocity).y = (int) (((Point) r2).y * ratio);
            }
            if (this.mVelocity.length() > this.mFriction) {
                this.mVelocity.decrease(this.mFriction);
            } else {
                this.mVelocity.set(0, 0);
            }
            this.ballPos.x = this.nextPos.x;
            this.ballPos.y = this.nextPos.y;
        }
    }

    private void screenContactFix() {
        if (this.nextPos.x < left) {
            if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                hits();
            }
            ((Point) this.mVelocity).x = (int) (((Point) r0).x * (-CU.BOUNCE_RATE));
            this.nextPos.x += left - this.nextPos.x;
        }
        if (this.nextPos.x > right) {
            if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                hits();
            }
            ((Point) this.mVelocity).x = (int) (((Point) r0).x * (-CU.BOUNCE_RATE));
            this.nextPos.x -= this.nextPos.x - right;
        }
        if (this.nextPos.y < top) {
            if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                hits();
            }
            ((Point) this.mVelocity).y = (int) (((Point) r0).y * (-CU.BOUNCE_RATE));
            this.nextPos.y += top - this.nextPos.y;
        }
        if (this.nextPos.y > bottom) {
            if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                hits();
            }
            ((Point) this.mVelocity).y = (int) (((Point) r0).y * (-CU.BOUNCE_RATE));
            this.nextPos.y -= this.nextPos.y - bottom;
        }
    }

    private void wallContactFix() {
        int baseline;
        int baseline2;
        int baseline3;
        int baseline4;
        for (int i = 0; i < walls.length; i++) {
            this.wall = walls[i];
            if (this.nextPos.y >= this.wall.top && this.nextPos.y <= this.wall.bottom) {
                int baseline5 = this.wall.left - CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline5 - this.nextPos.x) < CU.BALL_RADIUS_BIG && this.nextPos.x > baseline5) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += baseline5 - this.nextPos.x;
                }
                if (this.ballPos.x < baseline5 && this.nextPos.x > baseline5) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += baseline5 - this.nextPos.x;
                }
                int baseline6 = this.wall.right + CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline6 - this.nextPos.x) < CU.BALL_RADIUS_BIG && this.nextPos.x < baseline6) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += baseline6 - this.nextPos.x;
                }
                if (this.ballPos.x > baseline6 && this.nextPos.x < baseline6) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += baseline6 - this.nextPos.x;
                }
            }
            if (this.nextPos.x >= this.wall.left && this.nextPos.x <= this.wall.right) {
                int baseline7 = this.wall.top - CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline7 - this.nextPos.y) < CU.BALL_RADIUS_BIG && this.nextPos.y > baseline7) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += baseline7 - this.nextPos.y;
                }
                if (this.ballPos.y < baseline7 && this.nextPos.y > baseline7) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += baseline7 - this.nextPos.y;
                }
                int baseline8 = this.wall.bottom + CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline8 - this.nextPos.y) < CU.BALL_RADIUS_BIG && this.nextPos.y < baseline8) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += baseline8 - this.nextPos.y;
                }
                if (this.ballPos.y > baseline8 && this.nextPos.y < baseline8) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += baseline8 - this.nextPos.y;
                }
            }
            if (this.nextPos.x <= this.wall.left && this.nextPos.x >= this.wall.left - CU.BALL_RADIUS_BIG && this.nextPos.y <= this.wall.top && this.nextPos.y >= this.wall.top - CU.BALL_RADIUS_BIG && (baseline4 = (int) CL.destToPoint(this.wall.left, this.wall.top, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.left - this.nextPos.x, this.wall.top - this.nextPos.y);
                float dot = this.mTempVector.dot(this.mVelocity);
                if (dot > 0.0f) {
                    Vector force = this.mTempVector.mul(dot / this.mTempVector.dot(this.mTempVector));
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x - (((Point) force).x * (CU.BOUNCE_RATE + 1.0f)));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y - (((Point) force).y * (CU.BOUNCE_RATE + 1.0f)));
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline4) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                    if (Math.abs(force.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                }
            }
            if (this.ballPos.x <= this.wall.left && this.ballPos.y <= this.wall.top && this.nextPos.x >= this.wall.left && this.nextPos.y >= this.wall.top) {
                int cosV = (((Point) this.mVelocity).x * CU.RESTART_DELAY) / this.mVelocity.length();
                this.mTempVector.setVector(this.wall.left - this.ballPos.x, this.wall.top - this.ballPos.y);
                int cosCenter = (((Point) this.mTempVector).x * CU.RESTART_DELAY) / this.mTempVector.length();
                if (cosV > cosCenter) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += (this.wall.top - CU.BALL_RADIUS_BIG) - this.nextPos.y;
                } else if (cosV < cosCenter) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.left - CU.BALL_RADIUS_BIG) - this.nextPos.x;
                } else {
                    if (Math.abs(this.mVelocity.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.left - CU.BALL_RADIUS_BIG) - this.nextPos.x;
                    this.nextPos.y += (this.wall.top - CU.BALL_RADIUS_BIG) - this.nextPos.y;
                }
            }
            if (this.nextPos.x <= this.wall.left && this.nextPos.x >= this.wall.left - CU.BALL_RADIUS_BIG && this.nextPos.y >= this.wall.bottom && this.nextPos.y <= this.wall.bottom + CU.BALL_RADIUS_BIG && (baseline3 = (int) CL.destToPoint(this.wall.left, this.wall.bottom, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.left - this.nextPos.x, this.wall.bottom - this.nextPos.y);
                float dot2 = this.mTempVector.dot(this.mVelocity);
                if (dot2 > 0.0f) {
                    Vector force2 = this.mTempVector.mul(dot2 / this.mTempVector.dot(this.mTempVector));
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x - (((Point) force2).x * (CU.BOUNCE_RATE + 1.0f)));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y - (((Point) force2).y * (CU.BOUNCE_RATE + 1.0f)));
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline3) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                    if (Math.abs(force2.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                }
            }
            if (this.ballPos.x <= this.wall.left && this.ballPos.y >= this.wall.bottom && this.nextPos.x >= this.wall.left && this.nextPos.y <= this.wall.bottom) {
                int cosV2 = (((Point) this.mVelocity).x * CU.RESTART_DELAY) / this.mVelocity.length();
                this.mTempVector.setVector(this.wall.left - this.ballPos.x, this.wall.bottom - this.ballPos.y);
                int cosCenter2 = (((Point) this.mTempVector).x * CU.RESTART_DELAY) / this.mTempVector.length();
                if (cosV2 > cosCenter2) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += (this.wall.bottom + CU.BALL_RADIUS_BIG) - this.nextPos.y;
                } else if (cosV2 < cosCenter2) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.left - CU.BALL_RADIUS_BIG) - this.nextPos.x;
                } else {
                    if (Math.abs(this.mVelocity.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.left - CU.BALL_RADIUS_BIG) - this.nextPos.x;
                    this.nextPos.y += (this.wall.bottom + CU.BALL_RADIUS_BIG) - this.nextPos.y;
                }
            }
            if (this.nextPos.x >= this.wall.right && this.nextPos.x <= this.wall.right + CU.BALL_RADIUS_BIG && this.nextPos.y <= this.wall.top && this.nextPos.y >= this.wall.top - CU.BALL_RADIUS_BIG && (baseline2 = (int) CL.destToPoint(this.wall.right, this.wall.top, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.right - this.nextPos.x, this.wall.top - this.nextPos.y);
                float dot3 = this.mTempVector.dot(this.mVelocity);
                if (dot3 > 0.0f) {
                    Vector force3 = this.mTempVector.mul(dot3 / this.mTempVector.dot(this.mTempVector));
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x - (((Point) force3).x * (CU.BOUNCE_RATE + 1.0f)));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y - (((Point) force3).y * (CU.BOUNCE_RATE + 1.0f)));
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline2) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                    if (Math.abs(force3.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                }
            }
            if (this.ballPos.x >= this.wall.right && this.ballPos.y <= this.wall.top && this.nextPos.x <= this.wall.right && this.nextPos.y >= this.wall.top) {
                int cosV3 = ((-((Point) this.mVelocity).x) * CU.RESTART_DELAY) / this.mVelocity.length();
                this.mTempVector.setVector(this.wall.right - this.ballPos.x, this.wall.top - this.ballPos.y);
                int cosCenter3 = ((-((Point) this.mTempVector).x) * CU.RESTART_DELAY) / this.mTempVector.length();
                if (cosV3 > cosCenter3) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += (this.wall.top - CU.BALL_RADIUS_BIG) - this.nextPos.y;
                } else if (cosV3 < cosCenter3) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.right + CU.BALL_RADIUS_BIG) - this.nextPos.x;
                } else {
                    if (Math.abs(this.mVelocity.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.right + CU.BALL_RADIUS_BIG) - this.nextPos.x;
                    this.nextPos.y += (this.wall.top - CU.BALL_RADIUS_BIG) - this.nextPos.y;
                }
            }
            if (this.nextPos.x >= this.wall.right && this.nextPos.x <= this.wall.right + CU.BALL_RADIUS_BIG && this.nextPos.y >= this.wall.bottom && this.nextPos.y <= this.wall.bottom + CU.BALL_RADIUS_BIG && (baseline = (int) CL.destToPoint(this.wall.right, this.wall.bottom, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.right - this.nextPos.x, this.wall.bottom - this.nextPos.y);
                float dot4 = this.mTempVector.dot(this.mVelocity);
                if (dot4 > 0.0f) {
                    Vector force4 = this.mTempVector.mul(dot4 / this.mTempVector.dot(this.mTempVector));
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x - (((Point) force4).x * (CU.BOUNCE_RATE + 1.0f)));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y - (((Point) force4).y * (CU.BOUNCE_RATE + 1.0f)));
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                    if (Math.abs(force4.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                }
            }
            if (this.ballPos.x >= this.wall.right && this.ballPos.y >= this.wall.bottom && this.nextPos.x <= this.wall.right && this.nextPos.y <= this.wall.bottom) {
                int cosV4 = ((-((Point) this.mVelocity).x) * CU.RESTART_DELAY) / this.mVelocity.length();
                this.mTempVector.setVector(this.wall.right - this.ballPos.x, this.wall.bottom - this.ballPos.y);
                int cosCenter4 = ((-((Point) this.mTempVector).x) * CU.RESTART_DELAY) / this.mTempVector.length();
                if (cosV4 > cosCenter4) {
                    if (Math.abs(((Point) this.mVelocity).y) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.y += (this.wall.bottom + CU.BALL_RADIUS_BIG) - this.nextPos.y;
                } else if (cosV4 < cosCenter4) {
                    if (Math.abs(((Point) this.mVelocity).x) > CU.VIBRATION_ACTIVE_SPEED) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.right + CU.BALL_RADIUS_BIG) - this.nextPos.x;
                } else {
                    if (Math.abs(this.mVelocity.length()) > CU.VIBRATION_ACTIVE_SPEED / 3) {
                        hits();
                    }
                    ((Point) this.mVelocity).x = (int) (((Point) r6).x * (-CU.BOUNCE_RATE));
                    ((Point) this.mVelocity).y = (int) (((Point) r6).y * (-CU.BOUNCE_RATE));
                    this.nextPos.x += (this.wall.right + CU.BALL_RADIUS_BIG) - this.nextPos.x;
                    this.nextPos.y += (this.wall.bottom + CU.BALL_RADIUS_BIG) - this.nextPos.y;
                }
            }
        }
    }

    private void screenContactControl() {
        if (this.nextPos.x < left) {
            ((Point) this.mVelocity).x *= 0;
            this.nextPos.x += left - this.nextPos.x;
        }
        if (this.nextPos.x > right) {
            ((Point) this.mVelocity).x *= 0;
            this.nextPos.x -= this.nextPos.x - right;
        }
        if (this.nextPos.y < top) {
            ((Point) this.mVelocity).y *= 0;
            this.nextPos.y += top - this.nextPos.y;
        }
        if (this.nextPos.y > bottom) {
            ((Point) this.mVelocity).y *= 0;
            this.nextPos.y -= this.nextPos.y - bottom;
        }
    }

    private void wallContactControl() {
        int baseline;
        int baseline2;
        int baseline3;
        int baseline4;
        for (int i = 0; i < walls.length; i++) {
            this.wall = walls[i];
            if (this.nextPos.y >= this.wall.top && this.nextPos.y <= this.wall.bottom) {
                int baseline5 = this.wall.left - CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline5 - this.nextPos.x) < CU.BALL_RADIUS_BIG && this.nextPos.x > baseline5) {
                    ((Point) this.mVelocity).x *= 0;
                    this.nextPos.x += baseline5 - this.nextPos.x;
                }
                if (this.ballPos.x < baseline5 && this.nextPos.x > baseline5) {
                    ((Point) this.mVelocity).x *= 0;
                    this.nextPos.x += baseline5 - this.nextPos.x;
                }
                int baseline6 = this.wall.right + CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline6 - this.nextPos.x) < CU.BALL_RADIUS_BIG && this.nextPos.x < baseline6) {
                    ((Point) this.mVelocity).x *= 0;
                    this.nextPos.x += baseline6 - this.nextPos.x;
                }
                if (this.ballPos.x > baseline6 && this.nextPos.x < baseline6) {
                    ((Point) this.mVelocity).x *= 0;
                    this.nextPos.x += baseline6 - this.nextPos.x;
                }
            }
            if (this.nextPos.x >= this.wall.left && this.nextPos.x <= this.wall.right) {
                int baseline7 = this.wall.top - CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline7 - this.nextPos.y) < CU.BALL_RADIUS_BIG && this.nextPos.y > baseline7) {
                    ((Point) this.mVelocity).y *= 0;
                    this.nextPos.y += baseline7 - this.nextPos.y;
                }
                if (this.ballPos.y < baseline7 && this.nextPos.y > baseline7) {
                    ((Point) this.mVelocity).y *= 0;
                    this.nextPos.y += baseline7 - this.nextPos.y;
                }
                int baseline8 = this.wall.bottom + CU.BALL_RADIUS_BIG;
                if (Math.abs(baseline8 - this.nextPos.y) < CU.BALL_RADIUS_BIG && this.nextPos.y < baseline8) {
                    ((Point) this.mVelocity).y *= 0;
                    this.nextPos.y += baseline8 - this.nextPos.y;
                }
                if (this.ballPos.y > baseline8 && this.nextPos.y < baseline8) {
                    ((Point) this.mVelocity).y *= 0;
                    this.nextPos.y += baseline8 - this.nextPos.y;
                }
            }
            if (this.nextPos.x <= this.wall.left && this.nextPos.x >= this.wall.left - CU.BALL_RADIUS_BIG && this.nextPos.y <= this.wall.top && this.nextPos.y >= this.wall.top - CU.BALL_RADIUS_BIG && (baseline4 = (int) CL.destToPoint(this.wall.left, this.wall.top, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.left - this.nextPos.x, this.wall.top - this.nextPos.y);
                float dot = this.mTempVector.dot(this.mVelocity);
                if (dot > 0.0f) {
                    ((Point) this.mVelocity).x = 0;
                    ((Point) this.mVelocity).y = 0;
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline4) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                }
            }
            if (this.nextPos.x <= this.wall.left && this.nextPos.x >= this.wall.left - CU.BALL_RADIUS_BIG && this.nextPos.y >= this.wall.bottom && this.nextPos.y <= this.wall.bottom + CU.BALL_RADIUS_BIG && (baseline3 = (int) CL.destToPoint(this.wall.left, this.wall.bottom, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.left - this.nextPos.x, this.wall.bottom - this.nextPos.y);
                float dot2 = this.mTempVector.dot(this.mVelocity);
                if (dot2 > 0.0f) {
                    ((Point) this.mVelocity).x = 0;
                    ((Point) this.mVelocity).y = 0;
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline3) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                }
            }
            if (this.nextPos.x >= this.wall.right && this.nextPos.x <= this.wall.right + CU.BALL_RADIUS_BIG && this.nextPos.y <= this.wall.top && this.nextPos.y >= this.wall.top - CU.BALL_RADIUS_BIG && (baseline2 = (int) CL.destToPoint(this.wall.right, this.wall.top, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.right - this.nextPos.x, this.wall.top - this.nextPos.y);
                float dot3 = this.mTempVector.dot(this.mVelocity);
                if (dot3 > 0.0f) {
                    ((Point) this.mVelocity).x = 0;
                    ((Point) this.mVelocity).y = 0;
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline2) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                }
            }
            if (this.nextPos.x >= this.wall.right && this.nextPos.x <= this.wall.right + CU.BALL_RADIUS_BIG && this.nextPos.y >= this.wall.bottom && this.nextPos.y <= this.wall.bottom + CU.BALL_RADIUS_BIG && (baseline = (int) CL.destToPoint(this.wall.right, this.wall.bottom, this.nextPos.x, this.nextPos.y)) < CU.BALL_RADIUS_BIG) {
                this.mTempVector.setVector(this.wall.right - this.nextPos.x, this.wall.bottom - this.nextPos.y);
                float dot4 = this.mTempVector.dot(this.mVelocity);
                if (dot4 > 0.0f) {
                    ((Point) this.mVelocity).x = 0;
                    ((Point) this.mVelocity).y = 0;
                    this.mTempVector = this.mTempVector.mul((CU.BALL_RADIUS_BIG / baseline) - 1.0f);
                    this.nextPos.x -= ((Point) this.mTempVector).x;
                    this.nextPos.y -= ((Point) this.mTempVector).y;
                }
            }
        }
    }

    private void updatemAccleration() {
        ((Point) this.mAccleration).x = (int) (this.mSensorValue[1] * CU.GRAVITY_FACTOR);
        ((Point) this.mAccleration).y = (int) (this.mSensorValue[0] * CU.GRAVITY_FACTOR);
        if (CL.mIsFacet) {
            this.nextZone = CL.atZone(CU.B2S(this.nextPos.x), CU.B2S(this.nextPos.y), ((Point) this.mVelocity).x, ((Point) this.mVelocity).y);
            if (this.nextZone != this.ballZone) {
                if (this.currentDiamond == null) {
                    this.currentDiamond = CL.getDiamondAccleration(this.nextZone);
                }
                int speed = this.mVelocity.dot(this.currentDiamond) / this.currentDiamond.length();
                if (speed >= CU.VIBRATION_ACTIVE_SPEED_GROUND || (-speed) >= CU.VIBRATION_ACTIVE_SPEED) {
                    across();
                }
                this.currentDiamond = CL.getDiamondAccleration(this.nextZone);
            }
            this.ballZone = this.nextZone;
            ((Point) this.mAccleration).x += ((Point) this.currentDiamond).x;
            ((Point) this.mAccleration).y += ((Point) this.currentDiamond).y;
        }
        this.mFriction = (int) Math.abs(this.mSensorValue[2] * CU.FRICTION_FACTOR);
    }

    private void updatemVelocity(int elapseMinisec) {
        ((Point) this.mVelocity).x = (int) (((Point) r0).x + (((Point) this.mAccleration).x * elapseMinisec * 0.066d));
        ((Point) this.mVelocity).y = (int) (((Point) r0).y + (((Point) this.mAccleration).y * elapseMinisec * 0.066d));
    }

    private void hits() {
        System.currentTimeMillis();
        this.mVibrator.vibrate(CU.VIBRATION_DURATION);
    }

    private void across() {
        System.currentTimeMillis();
        this.mVibrator.vibrate(CU.VIBRATION_DURATION);
    }

    public int updateState() {
        long now = System.currentTimeMillis();
        if (Math.abs(this.mSensorValue[0] - this.mSensorValue_old[0]) > 0.05f || Math.abs(this.mSensorValue[1] - this.mSensorValue_old[1]) > 0.05f) {
            this.idleTimer = 0L;
            this.idleStemp = now;
            this.keep_awake = true;
        } else {
            this.idleTimer = now - this.idleStemp;
        }
        if (this.idleTimer > 3000) {
            this.keep_awake = false;
        }
        if (this.mPowerState == 0 && this.keep_awake) {
            this.mPowerState = 1;
            ((CTeeterActivity) this.mParent).turnLight(true);
        }
        if (this.mPowerState == 1 && !this.keep_awake) {
            this.mPowerState = 0;
            ((CTeeterActivity) this.mParent).turnLight(false);
        }
        this.mSensorValue_old[0] = this.mSensorValue[0];
        this.mSensorValue_old[1] = this.mSensorValue[1];
        if (this.mState == 3) {
            return 3;
        }
        if (CU.END_ON && CL.isAtEnd(this.ballPos)) {
            return 2;
        }
        return (CU.HOLE_ON && CL.isAtHole(this.ballPos)) ? 1 : 0;
    }

    public int getInHoleDegree() {
        int degree = (int) Math.toDegrees(Math.acos(((Point) this.mAccleration).y / this.mAccleration.length()));
        if (((Point) this.mAccleration).x > 0) {
            degree = 360 - degree;
        }
        return degree + 30;
    }

    public void clearMemory() {
        this.mVelocity = null;
        this.mAccleration = null;
        this.ballPos = null;
        this.nextPos = null;
        this.mParent = null;
        if (this.mSensorManager != null) {
            this.mSensorManager.unregisterListener(this);
        }
        this.mSensorManager = null;
        this.mVibrator = null;
        this.mSensorValue = null;
        this.mSensorValue_old = null;
        this.currentDiamond = null;
        this.wall = null;
        walls = null;
    }

    public int fnCheckStatus() {
        return this.mState;
    }

    public static void updateWallInfo() {
        walls = CL.walls_big;
    }

    public void fnGetCenter(Point V) {
        V.x = CU.B2S(this.ballPos.x);
        V.y = CU.B2S(this.ballPos.y);
    }

    public void fnGetVelocity(Vector V) {
        ((Point) V).x = ((Point) this.mVelocity).x;
        ((Point) V).y = ((Point) this.mVelocity).y;
    }

    public void fnGetAccelerate(Vector V) {
        ((Point) V).x = ((Point) this.mAccleration).x;
        ((Point) V).y = ((Point) this.mAccleration).y;
    }

    private Point translateCL(Point begin) {
        return new Point(CU.S2B(begin.x), CU.S2B(begin.y));
    }

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == 1) {
            System.arraycopy(event.values, 0, this.sensorValue, 0, 3);
            if (Math.abs(this.sensorValue[0]) <= 0.2f && Math.abs(this.sensorValue[1]) <= 0.2f) {
                float[] fArr = this.mSensorValue;
                this.mSensorValue[1] = 0.0f;
                fArr[0] = 0.0f;
                this.mSensorValue[2] = this.sensorValue[2];
                return;
            }
            this.mSensorValue = this.sensorValue;
        }
    }
}
