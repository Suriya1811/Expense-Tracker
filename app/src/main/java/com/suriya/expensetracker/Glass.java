package com.suriya.expensetracker;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;

/** Frosted glass over a {@link Backdrop}; nearly solid where the system cannot blur. */
final class Glass extends View {
    private final Object blurred=Build.VERSION.SDK_INT>=31?new RenderNode("glass"):null;private final Backdrop behind;private final boolean light;
    Glass(Context context,Backdrop page,boolean lightTheme){
        super(context);behind=page;light=lightTheme;if(Build.VERSION.SDK_INT<31)return;
        ColorMatrix vivid=new ColorMatrix();vivid.setSaturation(1.5f);float soft=Look.dp(context,18);
        ((RenderNode)blurred).setRenderEffect(RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(vivid),RenderEffect.createBlurEffect(soft,soft,Shader.TileMode.CLAMP)));
    }
    @Override protected void onDraw(Canvas canvas){
        if(Build.VERSION.SDK_INT>=31&&canvas.isHardwareAccelerated()&&((RenderNode)behind.picture).hasDisplayList()){
            int[] here=new int[2],there=new int[2];getLocationInWindow(here);behind.getLocationInWindow(there);
            RenderNode node=(RenderNode)blurred;node.setPosition(0,0,getWidth(),getHeight());RecordingCanvas on=node.beginRecording();on.translate(there[0]-here[0],there[1]-here[1]);on.drawRenderNode((RenderNode)behind.picture);node.endRecording();
            canvas.drawRenderNode(node);canvas.drawColor(light?0xb8ffffff:0xb81c1c1e);
        }else canvas.drawColor(light?0xf7ffffff:0xf71c1c1e);
    }
}
