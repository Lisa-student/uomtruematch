package com.mcsp.truematch.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

import java.util.Calendar;
import java.util.Date;

public class ThisIsMeActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName;
    private TextView tvBirthday;
    private FloatingActionButton fabNext;

    private Date selectedBirthDate = null; // 保存选中的生日

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_this_is_me);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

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
                        tvBirthday.setTextColor(0xFF111827); // 改颜色表示已选择

                        // 保存 Date 对象
                        Calendar picked = Calendar.getInstance();
                        picked.set(y, m, d, 0, 0, 0);
                        selectedBirthDate = picked.getTime();
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
            );
            dp.show();
        });

        // Navigate to NextPage GenderActivity with validation
        fabNext.setOnClickListener(v -> {
            String firstName = etFirstName.getText().toString().trim();
            String lastName = etLastName.getText().toString().trim();
            String birthday = tvBirthday.getText().toString().trim();

            if (TextUtils.isEmpty(firstName)) {
                Toast.makeText(this, "Please enter your first name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(lastName)) {
                Toast.makeText(this, "Please enter your last name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedBirthDate == null || birthday.equals("Select your birthday")) {
                Toast.makeText(this, "Please select your birthday", Toast.LENGTH_SHORT).show();
                return;
            }

            // —— 把数据存入 RegistrationData 并传递给下一页 ——
            RegistrationData data = new RegistrationData();
            data.firstName = firstName;
            data.lastName = lastName;
            data.birthDate = selectedBirthDate;

            Intent i = new Intent(ThisIsMeActivity.this, GenderActivity.class);
            i.putExtra("reg", data); // 关键
            startActivity(i);
        });
    }
}
