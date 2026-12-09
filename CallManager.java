package com.example.sicnorp;

import android.net.Uri;
import android.os.Build;
import android.telecom.Call;
import android.telecom.VideoProfile;
import android.telephony.PhoneNumberUtils;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/** Holds the current call and tells the UI when it changes. */
final class CallManager {

    interface Listener {
        void onCallChanged();
    }

    private static Call currentCall;
    private static final Set<Listener> listeners = new CopyOnWriteArraySet<>();

    private static final Call.Callback callback = new Call.Callback() {
        @Override
        public void onStateChanged(Call call, int state) {
            notifyListeners();
        }

        @Override
        public void onDetailsChanged(Call call, Call.Details details) {
            notifyListeners();
        }
    };

    private CallManager() {}

    static void setCall(Call call) {
        if (currentCall != null) currentCall.unregisterCallback(callback);
        currentCall = call;
        call.registerCallback(callback);
        notifyListeners();
    }

    static void clearCall(Call call) {
        if (currentCall == call) {
            call.unregisterCallback(callback);
            currentCall = null;
            notifyListeners();
        }
    }

    static Call getCall() {
        return currentCall;
    }

    static void answer() {
        if (currentCall != null) currentCall.answer(VideoProfile.STATE_AUDIO_ONLY);
    }

    /** Declines a ringing call, or hangs up any other call. */
    static void hangUp() {
        if (currentCall == null) return;
        if (getState(currentCall) == Call.STATE_RINGING) {
            currentCall.reject(false, null);
        } else {
            currentCall.disconnect();
        }
    }

    @SuppressWarnings("deprecation")
    static int getState(Call call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return call.getDetails().getState();
        }
        return call.getState();
    }

    static String displayName(Call call) {
        Call.Details d = call.getDetails();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            String contact = d.getContactDisplayName();
            if (contact != null && !contact.isEmpty()) return contact;
        }
        String callerName = d.getCallerDisplayName();
        if (callerName != null && !callerName.isEmpty()) return callerName;
        Uri handle = d.getHandle();
        if (handle != null) {
            String number = handle.getSchemeSpecificPart();
            if (number != null && !number.isEmpty()) {
                String formatted = PhoneNumberUtils.formatNumber(number, Locale.getDefault().getCountry());
                return formatted != null ? formatted : number;
            }
        }
        return null;
    }

    static void addListener(Listener l) {
        listeners.add(l);
    }

    static void removeListener(Listener l) {
        listeners.remove(l);
    }

    private static void notifyListeners() {
        for (Listener l : listeners) l.onCallChanged();
    }
}
