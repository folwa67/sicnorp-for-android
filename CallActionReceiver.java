package com.example.sicnorp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Handles the Decline button in the incoming-call notification. */
public class CallActionReceiver extends BroadcastReceiver {

    static final String ACTION_DECLINE = "com.example.sicnorp.DECLINE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_DECLINE.equals(intent.getAction())) {
            CallManager.hangUp();
        }
    }
}
