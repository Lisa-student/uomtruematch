package com.mcsp.truematch.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

import java.util.Calendar;

/**
 * "This Is Me" 页面
 * 对应布局文件：res/layout/activity_this_is_me.xml
 */
public class ThisIsMeActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName;
    private TextView tvBirthday;
    private FloatingActionButton fabNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_this_is_me);

        // 适配系统栏
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 绑定控件
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        tvBirthday = findViewById(R.id.tvBirthday);
        fabNext = findViewById(R.id.fabNext);

        // birthday selection
        tvBirthday.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dp = new DatePickerDialog(
                    ThisIsMeActivity.this,
                    (DatePicker view, int y, int m, int d) -> {
                        String dd = String.format("%02d", d);
                        String MM = String.format("%02d", m + 1);
                        tvBirthday.setText(dd + "/" + MM + "/" + y);
                        // 把默认灰色文字换成深色
                        tvBirthday.setTextColor(0xFF111827);
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
            );
            dp.show();
        });

        // 下一步 → 跳转到 GenderActivity
        fabNext.setOnClickListener(v -> {
            Intent i = new Intent(ThisIsMeActivity.this,
                    com.mcsp.truematch.ui.GenderActivity.class);
            startActivity(i);
        });
    }
}