package com.htc.android.teeter;

import android.graphics.Point;

public class Vector extends Point {
    public Vector() {
        super(0, 0);
    }

    public Vector(int x, int y) {
        super(x, y);
    }

    public Vector(Vector v) {
        ((Point) this).x = ((Point) v).x;
        ((Point) this).y = ((Point) v).y;
    }

    public void setVector(int px, int py) {
        ((Point) this).x = px;
        ((Point) this).y = py;
    }

    public int length() {
        return (int) Math.sqrt((((Point) this).x * ((Point) this).x) + (((Point) this).y * ((Point) this).y));
    }

    public int dot(Vector ballPos) {
        return (((Point) this).x * ((Point) ballPos).x) + (((Point) this).y * ((Point) ballPos).y);
    }

    public Vector mul(float target) {
        return new Vector((int) (((Point) this).x * target), (int) (((Point) this).y * target));
    }

    public Vector add(Vector target) {
        return new Vector(((Point) this).x + ((Point) target).x, ((Point) this).y + ((Point) target).y);
    }

    @Override // android.graphics.Point
    public String toString() {
        return "Vector(" + ((Point) this).x + "," + ((Point) this).y + ")";
    }

    public void decrease(int friction) {
        int length = length();
        ((Point) this).x -= (((Point) this).x * friction) / length;
        ((Point) this).y -= (((Point) this).y * friction) / length;
    }

    public boolean equals(Vector compare) {
        return ((Point) this).x == ((Point) compare).x && ((Point) this).y == ((Point) compare).y;
    }
}
