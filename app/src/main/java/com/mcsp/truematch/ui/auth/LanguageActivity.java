package com.mcsp.truematch.ui.auth;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

import java.util.Arrays;

public class LanguageActivity extends AppCompatActivity {

    private static final int STEP = 4;   // 当前是第 4 页
    private static final int TOTAL = 6;  // 总共有 6 页

    private RegistrationData reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language);

        // 接收聚合数据
        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        AutoCompleteTextView etLanguage = findViewById(R.id.etLanguage);
        Button btnAddLanguage = findViewById(R.id.btnAddLanguage);
        Button btnRemoveLanguage = findViewById(R.id.btnRemoveLanguage); // 新增删除按钮
        TextView tvSelected = findViewById(R.id.tvSelectedLanguages);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // 下拉数据（你可以扩充）
        String[] languages = {"Chinese", "English", "Spanish", "Hindi", "Arabic", "French", "German", "Japanese", "Korean", "Russian", "Portuguese", "Italian", "Turkish", "Vietnamese", "Thai", "Indonesian"};

        ArrayAdapter<String> langAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, languages);
        etLanguage.setAdapter(langAdapter);

        // 点击输入框时展开下拉
        etLanguage.setOnClickListener(v -> etLanguage.showDropDown());

        // 添加语言按钮
        btnAddLanguage.setOnClickListener(v -> {
            String lang = etLanguage.getText().toString().trim();
            if (!lang.isEmpty()) {
                if (!reg.languages.contains(lang)) {
                    reg.languages.add(lang);
                    tvSelected.setText("Selected: " + Arrays.toString(reg.languages.toArray()));
                    Toast.makeText(this, "Added: " + lang, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Already added: " + lang, Toast.LENGTH_SHORT).show();
                }
                etLanguage.setText(""); // 清空输入框
            }
        });

        // 删除语言按钮（新增）
        btnRemoveLanguage.setOnClickListener(v -> {
            String lang = etLanguage.getText().toString().trim();
            if (lang.isEmpty()) {
                Toast.makeText(this, "Type or select a language to remove", Toast.LENGTH_SHORT).show();
                return;
            }
            if (reg.languages.contains(lang)) {
                reg.languages.remove(lang);
                if (reg.languages.isEmpty()) {
                    tvSelected.setText("Selected: (none)");
                } else {
                    tvSelected.setText("Selected: " + Arrays.toString(reg.languages.toArray()));
                }
                Toast.makeText(this, "Removed: " + lang, Toast.LENGTH_SHORT).show();
                etLanguage.setText("");
            } else {
                Toast.makeText(this, "Not found: " + lang, Toast.LENGTH_SHORT).show();
            }
        });

        // 下一步按钮
        fab.setOnClickListener(v -> {
            if (reg.languages.isEmpty()) {
                Toast.makeText(this, "No languages selected, continuing...", Toast.LENGTH_SHORT).show();
            }
            Intent intent = new Intent(this, TagsActivity.class);
            intent.putExtra("reg", reg);
            startActivity(intent);
        });

        // 进度点动画
        final View dot = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float) (STEP - 1) / (TOTAL - 1);
                    float startX = line.getX();
                    float endX = line.getX() + endFraction * line.getWidth();
                    dot.setX(startX - dot.getWidth() * 0.5f);
                    ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f);
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }
    }
}
