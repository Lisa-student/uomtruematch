package com.example.datedemo;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.datedemo.databinding.ActivityGenerateBinding;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class GenerateActivity extends AppCompatActivity {
    private ActivityGenerateBinding b;

    private DocumentReference ref;
    private ListenerRegistration listener;

    // Keys used in your Firestore doc
    private static final String USER_A = "User A"; // this device (generator)
    private static final String USER_B = "User B"; // scanner device

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityGenerateBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        String myUserId = UserIdStore.get(this);
        String inviteId = UUID.randomUUID().toString().substring(0, 8);

        // Save last invite id immediately so MainActivity can verify onResume
        getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                .edit()
                .putString("last_invite_id", inviteId)
                .apply();

        long scheduledAt = getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                .getLong(DateScheduler.KEY_SCHEDULED_AT, 0L);
        String whenIso = (scheduledAt > 0)
                ? new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).format(new Date(scheduledAt))
                : "2025-10-13T19:00";

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        ref = db.collection("dates").document(inviteId);

        // Create minimal doc
        Map<String, Object> doc = new HashMap<>();
        doc.put("inviteId", inviteId);
        doc.put("from", myUserId);
        doc.put("when", whenIso);
        doc.put("type", "dateInvite");
        doc.put("confirmations", new HashMap<String, Object>());
        ref.set(doc, SetOptions.merge());

        // Show QR
        String payload = "{"
                + "\"type\":\"dateInvite\","
                + "\"id\":\"" + inviteId + "\","
                + "\"from\":\"" + myUserId + "\","
                + "\"when\":\"" + whenIso + "\""
                + "}";
        b.tvPayload.setText(payload);
        Bitmap qr = createQrBitmap(payload, 800);
        if (qr != null) b.imgQr.setImageBitmap(qr);

        // 🔒 Listen for confirmation from the other device and lock this phone too
        listener = ref.addSnapshotListener(this, new EventListener<DocumentSnapshot>() {
            @Override public void onEvent(@Nullable DocumentSnapshot snap, @Nullable FirebaseFirestoreException e) {
                if (e != null || snap == null || !snap.exists()) return;

                // Prefer a single authoritative status flag if available
                String status = snap.getString("status");
                if ("CONFIRMED".equals(status)) {
                    lockAndExit();
                    return;
                }

                // Fallback: check confirmations map for both CONFIRMED
                Object raw = snap.get("confirmations");
                if (!(raw instanceof Map)) return;
                @SuppressWarnings("unchecked")
                Map<String, Object> conf = (Map<String, Object>) raw;

                String a = conf.get(USER_A) == null ? null : String.valueOf(conf.get(USER_A));
                String b = conf.get(USER_B) == null ? null : String.valueOf(conf.get(USER_B));
                if ("CONFIRMED".equals(a) && "CONFIRMED".equals(b)) {
                    lockAndExit();
                }
            }

            private void lockAndExit() {
                // Set local lock + clear schedule
                getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                        .edit()
                        .putBoolean(DateScheduler.KEY_UNLOCKED, false)
                        .putLong(DateScheduler.KEY_SCHEDULED_AT, 0L)
                        //.remove("last_invite_id") // optional: stop MainActivity re-checks
                        .apply();

                Toast.makeText(GenerateActivity.this, "Date confirmed. Locking app.", Toast.LENGTH_SHORT).show();

                // Close this screen; MainActivity will show greyed buttons
                finish();
            }
        });
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }

    private Bitmap createQrBitmap(String text, int size) {
        QRCodeWriter writer = new QRCodeWriter();
        try {
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) {
                bmp.setPixel(x, y, bitMatrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
            }
            return bmp;
        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }
}
