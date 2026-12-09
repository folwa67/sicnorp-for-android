package com.example.sicnorp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.telecom.TelecomManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Setup screen + a simple dialpad (needed so outgoing calls still work). */
public class MainActivity extends Activity {

    private static final int REQ_ROLE = 1;
    private static final int REQ_PERMS = 2;

    private EditText numberField;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        numberField = findViewById(R.id.number);
        statusText = findViewById(R.id.status);

        findViewById(R.id.btn_default).setOnClickListener(v -> requestDefaultDialer());
        findViewById(R.id.btn_preview).setOnClickListener(v ->
                startActivity(new Intent(this, CallActivity.class)
                        .putExtra(CallActivity.EXTRA_PREVIEW, true)));
        findViewById(R.id.btn_call).setOnClickListener(v -> placeCall());

        handleDialIntent(getIntent());
        requestRuntimePermissions();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDialIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void handleDialIntent(Intent intent) {
        Uri data = intent.getData();
        if (data != null && "tel".equals(data.getScheme())) {
            numberField.setText(data.getSchemeSpecificPart());
        }
    }

    private boolean isDefaultDialer() {
        RoleManager rm = getSystemService(RoleManager.class);
        return rm != null && rm.isRoleHeld(RoleManager.ROLE_DIALER);
    }

    private void updateStatus() {
        statusText.setText(isDefaultDialer() ? R.string.status_default : R.string.status_not_default);
    }

    private void requestDefaultDialer() {
        RoleManager rm = getSystemService(RoleManager.class);
        if (rm == null || !rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
            Toast.makeText(this, R.string.role_unavailable, Toast.LENGTH_LONG).show();
        } else if (rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            Toast.makeText(this, R.string.status_default, Toast.LENGTH_SHORT).show();
        } else {
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), REQ_ROLE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ROLE) updateStatus();
    }

    private void requestRuntimePermissions() {
        List<String> wanted = new ArrayList<>();
        wanted.add(Manifest.permission.CALL_PHONE);
        wanted.add(Manifest.permission.READ_CONTACTS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        List<String> missing = new ArrayList<>();
        for (String p : wanted) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) missing.add(p);
        }
        if (!missing.isEmpty()) requestPermissions(missing.toArray(new String[0]), REQ_PERMS);
    }

    @SuppressLint("MissingPermission")
    private void placeCall() {
        String number = numberField.getText().toString().trim();
        if (number.isEmpty()) return;
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, REQ_PERMS);
            return;
        }
        try {
            TelecomManager tm = getSystemService(TelecomManager.class);
            tm.placeCall(Uri.fromParts("tel", number, null), new Bundle());
        } catch (SecurityException e) {
            Toast.makeText(this, R.string.call_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
