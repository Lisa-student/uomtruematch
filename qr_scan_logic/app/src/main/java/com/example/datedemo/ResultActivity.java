package com.example.datedemo;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.datedemo.databinding.ActivityResultBinding;

public class ResultActivity extends AppCompatActivity {
    private ActivityResultBinding b;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityResultBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        String text = getIntent().getStringExtra("result_text");
        b.tvResult.setText(text != null ? text : "No result");
    }
}
