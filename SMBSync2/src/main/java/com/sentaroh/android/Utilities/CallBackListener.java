package com.sentaroh.android.Utilities;

import java.util.EventListener;

/**
 * Clean-room port of the Utilities-1.0.19 aar's CallBackListener
 * (bytecode-recovered semantics, phase17 Stage A' leaf). Same FQCN, same
 * descriptor: the surviving aar bytecode and EditSyncTaskList's adapter
 * callbacks resolve against this class after the strip.
 */
public interface CallBackListener
        extends EventListener {
    public boolean onCallBack(android.content.Context var1, boolean var2, Object[] var3);
}
