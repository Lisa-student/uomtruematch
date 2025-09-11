package com.mcsp.truematch;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;

/**
 * 壳 Activity：只负责初始化（如 Firebase）并跳转到真正的首屏。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 若还未配置 google-services.json，可先注释下一行再运行验证
        FirebaseApp.initializeApp(this);

        // 直接跳到实际页面（ThisIsMeActivity 里处理 UI 和交互）
        startActivity(new Intent(this, com.mcsp.truematch.ui.ThisIsMeActivity.class));
        // 关闭壳 Activity，避免返回键回到空白页
        finish();
    }
}