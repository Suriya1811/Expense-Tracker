package com.suriya.expensetracker;

/** Colours in the style of iOS system colours. */
final class Tones {
    static final int WHITE=0xffffffff, ON_ACCENT=0xfffffffe, INCOME=0xff30d158, EXPENSE=0xffff453a, SELECTED=0xff0a84ff, ORANGE=0xffff9f0a;
    static final int[] CATEGORY={0xff0a84ff,0xffff9f0a,0xff30d158,0xffbf5af2,0xffff375f,0xff64d2ff,0xffffd60a,0xff5e5ce6,0xff66d4cf,0xffff453a,0xffac8e68,0xff8e8e93};
    static int accent(boolean light){return light?0xff007aff:SELECTED;}
    static int muted(boolean light){return light?0xff6c6c70:0xff8e8e93;}
    static int ink(boolean light){return light?0xff000000:WHITE;}
    static int surface(boolean light){return light?0xffffffff:0xff1c1c1e;}
    static int raised(boolean light){return light?0xffe9e9eb:0xff2c2c2e;}
    static int line(boolean light){return light?0xffd1d1d6:0xff38383a;}
}
