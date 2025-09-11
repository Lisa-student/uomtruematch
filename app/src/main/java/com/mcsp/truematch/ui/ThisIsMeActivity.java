package com.mcsp.truematch.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

import java.util.Calendar;

public class ThisIsMeActivity extends AppCompatActivity {

    private TextView etFirstName, etLastName, tvBirthday;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_this_is_me);

        etFirstName = findViewById(R.id.etFirstName);
        etLastName  = findViewById(R.id.etLastName);
        tvBirthday  = findViewById(R.id.tvBirthday);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // Birthday
        tvBirthday.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dp = new DatePickerDialog(
                    ThisIsMeActivity.this,
                    (view, y, m, d) -> {
                        String dd = String.format("%02d", d);
                        String MM = String.format("%02d", m + 1);
                        tvBirthday.setText(dd + "/" + MM + "/" + y);
                        tvBirthday.setTextColor(0xFF111827);
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
            );
            dp.show();
        });


        fab.setOnClickListener(v -> {
            String first = etFirstName.getText().toString().trim();
            String last  = etLastName.getText().toString().trim();
            String bday  = tvBirthday.getText().toString().trim();
            if (first.isEmpty() || last.isEmpty() || bday.equals("DD/MM/YYYY")) {
                Toast.makeText(this, "Pleases fill in each filed", Toast.LENGTH_SHORT).show();
                return;
            }
            // Save user input
            startActivity(new android.content.Intent(this, GenderActivity.class));
        });
    }
}