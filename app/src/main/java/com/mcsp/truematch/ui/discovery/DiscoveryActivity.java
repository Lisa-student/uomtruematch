package com.mcsp.truematch.ui.discovery;


import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.mcsp.truematch.R;

public class DiscoveryActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discovery);

        TextView tv = findViewById(R.id.tvDiscovery);
        tv.setText("🎉 Welcome to Discovery Page!");
    }
}

