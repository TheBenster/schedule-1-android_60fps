package com.schedule1.recomp;

import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.*;
import android.view.*;
import android.widget.*;

final class TouchPad extends FrameLayout implements SensorEventListener {
    private final SharedPreferences prefs;
    private final SensorManager sensors;
    private int buttons, lt, rt, lx, ly, rx, ry, gx, gy;
    private boolean edit, hidden, gyro;
    private float size, opacity, gain;
    private final Runnable center = () -> { rx = ry = 0; send(); };

    TouchPad(Context context) {
        super(context);
        prefs = context.getSharedPreferences("touch", 0);
        sensors = context.getSystemService(SensorManager.class);
        size = prefs.getFloat("size", 1f);
        opacity = prefs.getFloat("alpha", .55f);
        gain = prefs.getFloat("gain", 1f);
        gyro = prefs.getBoolean("gyro", false);
        setMotionEventSplittingEnabled(true);
    }

    private static int axis(int value) { return Math.max(-32767, Math.min(32767, value)); }
    private void send() {
        if (!hidden && !edit) Schedule1Bridge.nativeUpdateGamepad(buttons, lt, rt, lx, ly, axis(rx+gx), axis(ry+gy));
    }
    void reset() {
        removeCallbacks(center);
        buttons = lt = rt = lx = ly = rx = ry = gx = gy = 0;
        send();
    }
    void physical() {
        if (!hidden) { reset(); hidden = true; rebuild(); }
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) { post(this::rebuild); }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        listen();
        if (!focus) reset();
    }
    private void listen() {
        sensors.unregisterListener(this);
        gx = gy = 0;
        if (gyro && hasWindowFocus() && !hidden && !edit) {
            Sensor s = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            if (s != null) sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME);
        }
    }
    @Override protected void onDetachedFromWindow() {
        sensors.unregisterListener(this);
        removeCallbacks(center);
        super.onDetachedFromWindow();
    }
    @Override public void onAccuracyChanged(Sensor s, int accuracy) {}
    @Override public void onSensorChanged(SensorEvent event) {
        if (lt == 0) return;
        int sign = getDisplay().getRotation() == Surface.ROTATION_270 ? -1 : 1;
        gx = (int)(sign * event.values[0] * 14000 * gain);
        gy = (int)(sign * event.values[1] * 14000 * gain);
        send();
    }
    private void rebuild() {
        removeAllViews();
        listen();
        int unit = Math.max(1, (int)(getHeight()*.125f*size));
        if (!hidden) {
            reset();
            View camera = new View(getContext());
            LayoutParams area = new LayoutParams(getWidth()/2,getHeight(),Gravity.RIGHT);
            addView(camera, area);
            final float[] last = new float[2];
            camera.setOnTouchListener((v,e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    rx = axis((int)((e.getX()-last[0])*gain*170000/unit));
                    ry = axis((int)((last[1]-e.getY())*gain*170000/unit));
                    removeCallbacks(center);
                    postDelayed(center,65);
                    send();
                } else center.run();
                last[0]=e.getX(); last[1]=e.getY();
                return true;
            });
            key("◎", .16f,.69f,unit*2,0);
            key("A",.865f,.83f,unit,4096); key("B",.94f,.68f,unit,8192);
            key("X",.79f,.68f,unit,16384); key("Y",.865f,.53f,unit,32768);
            key("LB",.12f,.15f,unit,256); key("RB",.88f,.15f,unit,512);
            key("LT",.05f,.32f,unit,-1); key("RT",.95f,.32f,unit,-2);
            key("LS",.32f,.85f,unit,64); key("RS",.70f,.85f,unit,128);
            key("☰",.58f,.10f,unit,16); key("▣",.42f,.10f,unit,32);
            key("↑",.30f,.21f,unit,1); key("↓",.30f,.49f,unit,2);
            key("←",.235f,.35f,unit,4); key("→",.365f,.35f,unit,8);
        }
        int small = (int)(getHeight()*.10f);
        option(hidden ? "🎮" : edit ? "✓" : "⚙", .5f, .10f, small, () -> {
            if (hidden) hidden = false;
            else edit = !edit;
        });
        if (edit) {
            option("±",.4f,.94f,small,()-> size = size>=1.2f ? .8f : size+.2f);
            option("◐",.47f,.94f,small,()-> opacity = opacity>=.9f ? .3f : opacity+.2f);
            option("↻×"+gain,.54f,.94f,small,()-> gain = gain>=2 ? .5f : gain+.5f);
            option(gyro?"G✓":"G",.61f,.94f,small,()-> gyro=!gyro);
        }
    }
    private TextView circle(String label,float x,float y,int d) {
        TextView view = new TextView(getContext());
        view.setText(label);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(Color.WHITE);
        view.setTextSize(12);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setStroke(2,Color.WHITE);
        bg.setColor(0xaa122131);
        view.setBackground(bg);
        view.setAlpha(Math.min(1,opacity));
        addView(view,new LayoutParams(d,d));
        view.setX(x*getWidth()-d/2f);
        view.setY(y*getHeight()-d/2f);
        return view;
    }
    private void option(String label,float x,float y,int d,Runnable action) {
        circle(label,x,y,d).setOnClickListener(v -> {
            if (!hidden) reset();
            action.run();
            prefs.edit().putFloat("size",size).putFloat("alpha",opacity)
                .putFloat("gain",gain).putBoolean("gyro",gyro).apply();
            rebuild();
        });
    }
    private void key(String label,float x,float y,int d,int code) {
        String id = "key"+code;
        TextView key = circle(label,prefs.getFloat(id+"x",x),prefs.getFloat(id+"y",y),d);
        key.setOnTouchListener((v,e) -> {
            int a=e.getActionMasked();
            boolean down=a!=MotionEvent.ACTION_UP && a!=MotionEvent.ACTION_CANCEL;
            if (edit) {
                v.setX(Math.max(0,Math.min(getWidth()-d,v.getX()+e.getX()-d/2f)));
                v.setY(Math.max(0,Math.min(getHeight()-d,v.getY()+e.getY()-d/2f)));
                if (!down) prefs.edit().putFloat(id+"x",(v.getX()+d/2f)/getWidth())
                    .putFloat(id+"y",(v.getY()+d/2f)/getHeight()).apply();
                return true;
            }
            v.setAlpha(down?1:opacity);
            if (code==0) {
                lx=down?axis((int)((e.getX()/d-.5f)*80000)):0;
                ly=down?axis((int)((.5f-e.getY()/d)*80000)):0;
            } else if (code==-1) {
                lt=down?255:0;
                if (!down) gx=gy=0;
            } else if (code==-2) rt=down?255:0;
            else if (down) buttons|=code;
            else buttons&=~code;
            send();
            return true;
        });
    }
}
