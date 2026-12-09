package com.example.sicnorp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.telecom.Call;
import android.telecom.InCallService;

/**
 * Telecom binds to this service when the app is the default phone app.
 * It shows our own call screen for every call. Telecom still plays the ringtone.
 */
public class CallService extends InCallService {

    static final String CHANNEL_ID = "incoming_calls";
    static final int NOTIFICATION_ID = 42;

    private final Call.Callback ringingWatcher = new Call.Callback() {
        @Override
        public void onStateChanged(Call call, int state) {
            if (state != Call.STATE_RINGING) cancelNotification();
        }
    };

    @Override
    public void onCallAdded(Call call) {
        CallManager.setCall(call);
        call.registerCallback(ringingWatcher);

        if (CallManager.getState(call) == Call.STATE_RINGING) {
            showIncomingNotification(call);
        }
        // InCallService is allowed to start activities from the background.
        Intent ui = new Intent(this, CallActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(ui);
        } catch (RuntimeException ignored) {
            // The full-screen notification is the fallback.
        }
    }

    @Override
    public void onCallRemoved(Call call) {
        call.unregisterCallback(ringingWatcher);
        CallManager.clearCall(call);
        cancelNotification();
    }

    private void showIncomingNotification(Call call) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, getString(R.string.channel_incoming), NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null, null); // Telecom already rings
        nm.createNotificationChannel(channel);

        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

        PendingIntent openUi = PendingIntent.getActivity(this, 0,
                new Intent(this, CallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags);

        PendingIntent answer = PendingIntent.getActivity(this, 1,
                new Intent(this, CallActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra(CallActivity.EXTRA_ANSWER, true), flags);

        PendingIntent decline = PendingIntent.getBroadcast(this, 2,
                new Intent(this, CallActionReceiver.class).setAction(CallActionReceiver.ACTION_DECLINE), flags);

        String name = CallManager.displayName(call);

        Notification n = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_call)
                .setContentTitle(getString(R.string.incoming_call))
                .setContentText(name != null ? name : getString(R.string.unknown_caller))
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true)
                .setContentIntent(openUi)
                .setFullScreenIntent(openUi, true)
                .addAction(new Notification.Action.Builder((Icon) null, getString(R.string.decline), decline).build())
                .addAction(new Notification.Action.Builder((Icon) null, getString(R.string.accept), answer).build())
                .build();

        try {
            nm.notify(NOTIFICATION_ID, n);
        } catch (SecurityException ignored) {
            // Notification permission not granted; the call screen still opens.
        }
    }

    private void cancelNotification() {
        getSystemService(NotificationManager.class).cancel(NOTIFICATION_ID);
    }
}
