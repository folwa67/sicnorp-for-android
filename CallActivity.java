package com.example.sicnorp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.text.format.DateUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * Full-screen call UI. While ringing it shows three buttons:
 * Decline (top), Accept (bottom left) and sicnorp (bottom right).
 */
public class CallActivity extends Activity implements CallManager.Listener {

    static final String EXTRA_PREVIEW = "preview";
    static final String EXTRA_ANSWER = "answer";

    private TextView nameText;
    private TextView statusText;
    private View incomingControls;
    private View activeControls;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            render();
        }
    };

    private boolean preview;
    private boolean previewAnswered;
    private long previewConnectTime;
    private boolean ending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_call);

        nameText = findViewById(R.id.caller_name);
        statusText = findViewById(R.id.call_status);
        incomingControls = findViewById(R.id.incoming_controls);
        activeControls = findViewById(R.id.active_controls);

        findViewById(R.id.btn_decline).setOnClickListener(v -> onHangUp());
        findViewById(R.id.btn_hangup).setOnClickListener(v -> onHangUp());
        findViewById(R.id.btn_accept).setOnClickListener(v -> onAccept());
        findViewById(R.id.btn_sicnorp).setOnClickListener(v -> {
            // sicnorp: visual only for now — intentionally does nothing.
        });

        readIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readIntent(intent);
        render();
    }

    private void readIntent(Intent intent) {
        preview = intent.getBooleanExtra(EXTRA_PREVIEW, false);
        if (preview) {
            previewAnswered = false;
            ending = false;
        } else if (intent.getBooleanExtra(EXTRA_ANSWER, false)) {
            CallManager.answer();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        CallManager.addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        super.onStop();
        CallManager.removeListener(this);
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onCallChanged() {
        if (!preview) render();
    }

    private void onAccept() {
        if (preview) {
            previewAnswered = true;
            previewConnectTime = System.currentTimeMillis();
            render();
        } else {
            CallManager.answer();
        }
    }

    private void onHangUp() {
        if (preview) {
            showEnded();
        } else {
            CallManager.hangUp();
        }
    }

    private void render() {
        handler.removeCallbacks(ticker);
        if (ending) return;

        String name;
        int state;
        long connectTime;

        if (preview) {
            name = getString(R.string.preview_caller);
            state = previewAnswered ? Call.STATE_ACTIVE : Call.STATE_RINGING;
            connectTime = previewConnectTime;
        } else {
            Call call = CallManager.getCall();
            if (call == null) {
                finish();
                return;
            }
            name = CallManager.displayName(call);
            state = CallManager.getState(call);
            connectTime = call.getDetails().getConnectTimeMillis();
        }

        nameText.setText(name != null ? name : getString(R.string.unknown_caller));

        switch (state) {
            case Call.STATE_RINGING:
                statusText.setText(R.string.status_incoming);
                showIncoming(true);
                break;
            case Call.STATE_ACTIVE:
                long elapsed = connectTime > 0 ? (System.currentTimeMillis() - connectTime) / 1000 : 0;
                statusText.setText(DateUtils.formatElapsedTime(Math.max(0, elapsed)));
                showIncoming(false);
                handler.postDelayed(ticker, 1000);
                break;
            case Call.STATE_HOLDING:
                statusText.setText(R.string.status_on_hold);
                showIncoming(false);
                break;
            case Call.STATE_DISCONNECTING:
            case Call.STATE_DISCONNECTED:
                showEnded();
                break;
            default: // dialing, connecting, select account…
                statusText.setText(R.string.status_calling);
                showIncoming(false);
                break;
        }
    }

    private void showIncoming(boolean ringing) {
        incomingControls.setVisibility(ringing ? View.VISIBLE : View.GONE);
        activeControls.setVisibility(ringing ? View.GONE : View.VISIBLE);
    }

    private void showEnded() {
        if (ending) return;
        ending = true;
        handler.removeCallbacks(ticker);
        statusText.setText(R.string.status_ended);
        incomingControls.setVisibility(View.GONE);
        activeControls.setVisibility(View.GONE);
        handler.postDelayed(this::finish, 900);
    }
}
