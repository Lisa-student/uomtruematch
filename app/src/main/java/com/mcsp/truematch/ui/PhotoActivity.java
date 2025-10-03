package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class PhotoActivity extends AppCompatActivity {

    private static final int STEP = 3;
    private static final int TOTAL = 6;

    private ImageView imgPreview, iconUpload;
    private Uri selectedUri = null;

    private RegistrationData reg;


    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedUri = uri;
                    if (iconUpload != null) iconUpload.setVisibility(View.GONE);
                    if (imgPreview != null) {
                        imgPreview.setVisibility(View.VISIBLE);
                        imgPreview.setImageURI(uri);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo);


        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        FrameLayout card = findViewById(R.id.cardPick);
        imgPreview = findViewById(R.id.imgPreview);
        iconUpload = findViewById(R.id.iconUpload);
        FloatingActionButton fab = findViewById(R.id.fabNext);


        if (reg.photoUri != null && !reg.photoUri.isEmpty()) {
            selectedUri = Uri.parse(reg.photoUri);
            iconUpload.setVisibility(View.GONE);
            imgPreview.setVisibility(View.VISIBLE);
            imgPreview.setImageURI(selectedUri);
        }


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
                            dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f
                    );
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }


        card.setOnClickListener(v -> pickImage.launch("image/*"));


        fab.setOnClickListener(v -> {
            if (selectedUri == null) {
                Toast.makeText(this, "Please upload a profile photo", Toast.LENGTH_SHORT).show();
                return;
            }
            reg.photoUri = selectedUri.toString();

            Intent i = new Intent(this, LanguageActivity.class);
            i.putExtra("reg", reg);
            startActivity(i);
        });
    }
}
