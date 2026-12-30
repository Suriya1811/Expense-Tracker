package com.suriya.expensetracker;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.widget.FrameLayout;

/** Keeps a picture of what it holds, so that {@link Glass} lying over it can show it blurred. */
final class Backdrop extends FrameLayout {
    /** A RenderNode; null where the system cannot blur one. */
    final Object picture=Build.VERSION.SDK_INT>=31?new RenderNode("page"):null;
    Backdrop(Context context){super(context);}
    @Override protected void dispatchDraw(Canvas canvas){
        if(Build.VERSION.SDK_INT<31||!canvas.isHardwareAccelerated()){super.dispatchDraw(canvas);return;}
        RenderNode node=(RenderNode)picture;node.setPosition(0,0,getWidth(),getHeight());RecordingCanvas on=node.beginRecording();
        /* The background goes in too: without it, text lying straight on it would show sharp through the glass. */
        try{if(getBackground()!=null)getBackground().draw(on);super.dispatchDraw(on);}finally{node.endRecording();}
        canvas.drawRenderNode(node);
    }
}
