// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.view.animation.OvershootInterpolator;

final class GlassTabs extends LinearLayout {
    interface Select { void open(int index); }
    static final String[] LABELS = {"번역", "쇼핑", "기록", "설정"};
    final float d;
    final Select listener;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final boolean dark;
    int selected;
    private boolean tracking;
    float position, lift;
    ValueAnimator motion;
    static GradientDrawable glass(Context c, int radius, boolean strong) {
        boolean night = ThemeUtil.isDark(c);
        int[] colors = night ? (strong ? new int[]{0xfa293754,0xfa142039} : new int[]{0xe729354d,0xf3202a40})
                : (strong ? new int[]{0xfaffffff,0xf0e2eaff} : new int[]{0xfaffffff,0xeef9fbff});
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
        g.setCornerRadius(radius*c.getResources().getDisplayMetrics().density);
        g.setStroke(Math.max(1,Math.round(c.getResources().getDisplayMetrics().density)),night?0x35ffffff:0xeaffffff);
        return g;
    }
    GlassTabs(Context c, int index, Select select) {
        super(c);
        d=getResources().getDisplayMetrics().density;
        dark=ThemeUtil.isDark(c);
        listener=select;
        selected=index;
        position=index;
        setOrientation(HORIZONTAL);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBackground(glass(c,44,true));
        setElevation(12*d);
        setWillNotDraw(false);
        for(int i=0;i<4;i++) {
            final int n=i;
            TextView t=new TextView(c) {
                @Override public CharSequence getAccessibilityClassName() {
                    return Button.class.getName();
                }
            };
            t.setFocusable(true);
            t.setOnFocusChangeListener((view, focused) -> invalidate());
            t.setGravity(Gravity.CENTER);
            t.setText(LABELS[i]);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setTextSize(12);
            t.setPadding(0,(int)(26*d),0,0);
            t.setOnClickListener(v->settle(n,true));
            t.setSelected(i==index);
            addView(t,new LayoutParams(0,-1,1));
        }
        update();
    }
    private void update() {
        for(int i=0;i<4;i++){
            TextView child=(TextView)getChildAt(i);
            float near=Math.max(0,1-Math.abs(position-i));
            child.setTextColor(near>.51f?(dark?0xffe1edff:0xff213c78):ThemeUtil.sub(getContext()));
            float ripple=1+near*lift*.09f;
            child.setScaleX(ripple);
            child.setScaleY(ripple);
        }
        invalidate();
    }
    private void settle(int n, boolean commit) {
        tracking=false;
        if(motion!=null)motion.cancel();
        float from=position, size=lift;
        if (commit) {
            selected=n;
            for(int i=0;i<4;i++)getChildAt(i).setSelected(n==i);
        }
        motion=ValueAnimator.ofFloat(0,1);
        motion.setDuration(commit ? 340 : 200);
        motion.setInterpolator(new OvershootInterpolator(.85f));
        motion.addUpdateListener(a->{
            float f=(Float)a.getAnimatedValue();
            position=from+(n-from)*f;
            lift=Math.max(0,size*(1-f));
            update();
        });
        motion.start();
        if (commit) listener.open(n);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if (action==MotionEvent.ACTION_DOWN) {
            if (motion!=null) motion.cancel();
            tracking=true;
        }
        // Once a second finger joins, no later UP may activate a tab.
        if (!tracking) return true;
        if (action==MotionEvent.ACTION_CANCEL || e.getPointerCount()!=1
                || (action==MotionEvent.ACTION_UP && (e.getX()<0 || e.getX()>=getWidth()
                || e.getY()<0 || e.getY()>=getHeight()))) {
            settle(selected,false);
            return true;
        }
        position=Math.max(0,Math.min(3,e.getX()*4/Math.max(1,getWidth())-.5f));
        lift=1;
        update();
        if(action==MotionEvent.ACTION_UP) {
            tracking=false;
            getChildAt(Math.round(position)).performClick();
        }
        return true;
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float step=getWidth()/4f, x=step*(position+.5f), h=getHeight();
        float inset=d*(6-4*lift);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(x-step/2,0,x+step/2,h,
                dark?0xff394f80:0xffc0d6ff,dark?0xff2e416a:0xffe2eaff,Shader.TileMode.CLAMP));
        c.drawRoundRect(x-step/2+inset,inset,x+step/2-inset,h-inset,h,h,paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f*d);
        paint.setColor(0xafffffff);
        c.drawRoundRect(x-step/2+inset,inset,x+step/2-inset,h-inset,h,h,paint);
        // Keyboard focus may move independently from the open page.
        View focused=getFocusedChild();
        if (focused!=null) {
            paint.setStrokeWidth(2*d);
            paint.setColor(dark?0xffa9e8ff:0xff254e91);
            c.drawRoundRect(focused.getLeft()+3*d,3*d,focused.getRight()-3*d,h-3*d,h,h,paint);
        }
        for(int i=0;i<4;i++){
            c.save();
            c.translate(step*(i+.5f),h/2-10*d);
            float scale=d*(1+.12f*lift*Math.max(0,1-Math.abs(position-i)));
            c.scale(scale,scale);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(1.9f);
            paint.setColor(((TextView)getChildAt(i)).getCurrentTextColor());
            if(i==0){
                c.drawRoundRect(-11,-9,11,7,4,4,paint);
                c.drawLine(-5,7,-7,11,paint);c.drawLine(-7,11,0,7,paint);
                c.drawLine(-6,-3,6,-3,paint);c.drawLine(-6,1,2,1,paint);
            }else if(i==1){
                c.drawRoundRect(-9,-5,9,10,3,3,paint);
                c.drawArc(-4,-10,4,1,180,180,false,paint);
            }else if(i==2){
                c.drawCircle(0,0,10,paint);c.drawLine(0,-6,0,0,paint);c.drawLine(0,0,5,3,paint);
            }else{
                for(int j=-1;j<=1;j++){
                    int cx=j==0?4:-4;
                    c.drawLine(-10,j*7,cx-3,j*7,paint);c.drawLine(cx+3,j*7,10,j*7,paint);
                    c.drawCircle(cx,j*7,2.5f,paint);
                }
            }
            c.restore();
        }
    }
}
