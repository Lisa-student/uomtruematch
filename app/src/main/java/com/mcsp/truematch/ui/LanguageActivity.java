package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;
import android.content.Intent;

public class LanguageActivity extends AppCompatActivity {

    private static final int STEP = 6;   // 当前是第 6 页
    private static final int TOTAL = 6;  // 总共有 6 页

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language);

        AutoCompleteTextView etLanguage  = findViewById(R.id.etLanguage);
        AutoCompleteTextView etEthnicity = findViewById(R.id.etEthnicity);
        FloatingActionButton fab         = findViewById(R.id.fabNext);

        // 下拉数据
        String[] languages  = {"Chinese", "Spanish", "Indian", "German"};
        String[] ethnicities = {"Asian", "African", "European", "Latino"};

        ArrayAdapter<String> langAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, languages);
        etLanguage.setAdapter(langAdapter);

        ArrayAdapter<String> ethAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, ethnicities);
        etEthnicity.setAdapter(ethAdapter);

        // FAB 点击：允许空值继续
        fab.setOnClickListener(v -> {
            String language  = etLanguage.getText().toString().trim();
            String ethnicity = etEthnicity.getText().toString().trim();

            Toast.makeText(this,
                    "Language: " + (language.isEmpty() ? "(none)" : language)
                            + " | Ethnicity: " + (ethnicity.isEmpty() ? "(none)" : ethnicity),
                    Toast.LENGTH_SHORT).show();

            // TODO: 跳到下一页
             startActivity(new Intent(this, TagsActivity.class));
        });

        // 进度点动画
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float) (STEP - 1) / (TOTAL - 1);
                    float startX = line.getX();
                    float endX   = line.getX() + endFraction * line.getWidth();
                    dot.setX(startX - dot.getWidth() * 0.5f);
                    ObjectAnimator anim = ObjectAnimator.ofFloat(
                            dot, "x",
                            dot.getX(),
                            endX - dot.getWidth() * 0.5f
                    );
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }
    }
}
