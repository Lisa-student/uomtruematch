package com.mcsp.truematch.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class PhotoActivity extends AppCompatActivity {

    private ImageView imgPreview, iconUpload;
    private Uri selectedUri = null;

    // Select photo from local album
    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedUri = uri;
                    iconUpload.setVisibility(android.view.View.GONE);
                    imgPreview.setVisibility(android.view.View.VISIBLE);
                    imgPreview.setImageURI(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo);

        FrameLayout card = findViewById(R.id.cardPick);
        imgPreview = findViewById(R.id.imgPreview);
        iconUpload = findViewById(R.id.iconUpload);
        FloatingActionButton fab = findViewById(R.id.fabNext);



        card.setOnClickListener(v -> pickImage.launch("image/*"));

        fab.setOnClickListener(v -> {
            if (selectedUri == null) {
                Toast.makeText(this, "Please upload a profile photo", Toast.LENGTH_SHORT).show();
                return;
            }
            // 存到全局仓库

            // 跳到下一页（LanguageActivity，若还没建，请先注释掉）
            //try {
               // startActivity(new Intent(this, LanguageActivity.class));
            //} catch (Exception e) {
            //    Toast.makeText(this, "：LanguageActivity", Toast.LENGTH_SHORT).show();
            //}
        });
    }
}
