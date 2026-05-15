package com.openclaw.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    private EditText serverUrlInput;
    private EditText passwordInput;
    private Button saveButton;
    private SharedPreferences prefs;

    private static final String PREFS_NAME = "openclaw_config";
    private static final String KEY_SERVER_URL = "server_url";
    private static final String KEY_PASSWORD = "password";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        serverUrlInput = findViewById(R.id.serverUrlInput);
        passwordInput = findViewById(R.id.passwordInput);
        saveButton = findViewById(R.id.btnSave);

        // Load existing values
        String savedUrl = prefs.getString(KEY_SERVER_URL, "");
        String savedPass = prefs.getString(KEY_PASSWORD, "");
        if (!savedUrl.isEmpty()) {
            serverUrlInput.setText(savedUrl.replaceFirst("^https?://", ""));
        }
        if (!savedPass.isEmpty()) {
            passwordInput.setText(savedPass);
        }

        saveButton.setOnClickListener(v -> saveAndConnect());
    }

    private void saveAndConnect() {
        String url = serverUrlInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (url.isEmpty()) {
            serverUrlInput.setError("请输入服务器地址");
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError("请输入访问密码");
            return;
        }

        // Normalize URL
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        url = url.replaceAll("/+$", "");

        prefs.edit()
                .putString(KEY_SERVER_URL, url)
                .putString(KEY_PASSWORD, password)
                .apply();

        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show();

        Intent resultIntent = new Intent();
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}
