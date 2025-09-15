package com.mcsp.truematch;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.auth.LoginActivity;
import com.mcsp.truematch.ui.auth.RegisterActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import android.os.Handler;
import android.os.Looper;


/**
 * 壳 Activity：只负责初始化（如 Firebase）并跳转到真正的首屏。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        //setContentView(R.layout.activity_main);// 这里显示 main 的布局

        // First set layout
//        setContentView(R.layout.activity_login);
//
//        // Now you can safely find views
//        Button btnGoToRegister = findViewById(R.id.btnGoToRegister);
//
//        btnGoToRegister.setOnClickListener(v -> {
//            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
//            startActivity(intent);
//        });

        // TODO: remove -> was only to create testuser
//        // Create test user bound to specific UID
//        UserDto testUser = new UserDto(
//                "3DsvbPy3wHca5bbqOuUeEhMFIVQ2",
//                "k.cleres@icloud.com",
//                "Karl",
//                "Cleres",
//                "male",
//                "This is Karl's biography.",
//                new ArrayList<>(Arrays.asList("German", "Spanish")),
//                new Date(95, 7, 20), // 2001-05-12
//                null
//        );
//
//        // Save it in Firestore under users/3DsvbPy3wHca5bbqOuUeEhMFIVQ2
//        UserRepository userRepo = new UserRepository(
//                new FirestoreDataSource(),
//                new FirebaseStorageDataSource()
//        );
//
//        userRepo.createUser(testUser).addOnCompleteListener(task -> {
//            if (task.isSuccessful()) {
//                System.out.println("✅ User written successfully!");
//            } else {
//                System.out.println("❌ Failed: " + task.getException().getMessage());
//            }
//        });


        // Immediately open the Login screen
        startActivity(new Intent(this, LoginActivity.class));

        // Close MainActivity so back button won’t return here
        finish();

        // 直接跳到实际页面（ThisIsMeActivity 里处理 UI 和交互）
//        startActivity(new Intent(this, com.mcsp.truematch.MainActivity.class));
//TODO: uncomment ->        startActivity(new Intent(this, com.mcsp.truematch.ui.ThisIsMeActivity.class));
        // 关闭壳 Activity，避免返回键回到空白页



//        finish();
    }
}