package com.example.lgoin;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;

import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class HomeActivity extends AppCompatActivity {
    private Spinner spinnerRoomType;
    private Button btnCheckIn, btnCheckOut, btnConfirm;
    private Date checkIn, checkOut;
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_act);

        spinnerRoomType = findViewById(R.id.spinnerRoomType);
        btnCheckIn = findViewById(R.id.btnCheckIn);
        btnCheckOut = findViewById(R.id.btnCheckOut);
        btnConfirm = findViewById(R.id.btnConfirmBooking);

        btnCheckIn.setOnClickListener(v -> selectDate(true));
        btnCheckOut.setOnClickListener(v -> selectDate(false));
        btnConfirm.setOnClickListener(v -> submitBooking());
    }

    private void selectDate(boolean isCheckIn) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            if (isCheckIn) {
                checkIn = selected.getTime();
                btnCheckIn.setText("Check-in: " + sdf.format(checkIn));
            } else {
                checkOut = selected.getTime();
                btnCheckOut.setText("Check-out: " + sdf.format(checkOut));
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void submitBooking() {
        if (checkIn == null || checkOut == null) {
            Toast.makeText(this, "Please select dates", Toast.LENGTH_SHORT).show();
            return;
        }
        String roomType = spinnerRoomType.getSelectedItem().toString();

        new Thread(() -> {
            try {
                URL url = new URL("https://your-api-domain.com/api/bookings");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONObject booking = new JSONObject();
                booking.put("roomType", roomType);
                booking.put("checkIn", sdf.format(checkIn));
                booking.put("checkOut", sdf.format(checkOut));
                booking.put("userEmail", "user@gmail.com"); // replace dynamically if needed

                OutputStream os = conn.getOutputStream();
                os.write(booking.toString().getBytes());
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                runOnUiThread(() -> Toast.makeText(this,
                        responseCode == 200 ? "Booking successful" : "Booking failed: " + responseCode,
                        Toast.LENGTH_SHORT).show());
                conn.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
    private static final int REQ_POST_NOTIFICATIONS = 101;

    @Override
    protected void onStart() {
        super.onStart();
        askNotificationPermission();
    }

    private void askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQ_POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIFICATIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // permission granted
            } else {
                // permission denied
            }
        }
    }
}
