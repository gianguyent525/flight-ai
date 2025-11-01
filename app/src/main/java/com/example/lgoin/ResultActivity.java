package com.example.lgoin;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.view.View;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

public class ResultActivity extends AppCompatActivity {

    private static final String API_KEY = BuildConfig.AVIATIONSTACK_KEY;
    LinearLayout resultContainer;
    OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.search_result);

        resultContainer = findViewById(R.id.resultContainer);

        Intent intent = getIntent();
        String from = intent.getStringExtra("from");
        String to = intent.getStringExtra("to");
        String date = intent.getStringExtra("date");

        fetchFlights(from, to, date);
    }

    private void fetchFlights(String from, String to, String date) {
        // Build endpoint (see AviationStack documentation)
        String url = "https://api.aviationstack.com/v1/flights?access_key=" + API_KEY
                + "&dep_iata=" + from
                + "&arr_iata=" + to
                + "&flight_date=" + date;

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> showError("Failed: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                runOnUiThread(() -> parseAndDisplay(body));
            }
        });
    }

    private void parseAndDisplay(String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONArray data = root.getJSONArray("data");

            if (data.length() == 0) {
                showError("No flights found.");
                return;
            }

            for (int i = 0; i < Math.min(10, data.length()); i++) {
                JSONObject flight = data.getJSONObject(i);
                JSONObject airline = flight.getJSONObject("airline");
                JSONObject dep = flight.getJSONObject("departure");
                JSONObject arr = flight.getJSONObject("arrival");

                String flightName = flight.getJSONObject("flight").optString("iata", "N/A");
                String airlineName = airline.optString("name", "Unknown Airline");
                String depTime = dep.optString("scheduled", "N/A");
                String arrTime = arr.optString("scheduled", "N/A");

                addFlightCard(airlineName, flightName, depTime, arrTime);
            }
        } catch (Exception e) {
            showError("Error parsing data: " + e.getMessage());
        }
    }

    private void addFlightCard(String airline, String flightNo, String depTime, String arrTime) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 20, 20, 20);

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Airline: " + airline +
                "\nFlight: " + flightNo +
                "\nDeparture: " + depTime +
                "\nArrival: " + arrTime);
        card.addView(tvInfo);

        Button btnBook = new Button(this);
        btnBook.setText("Book on " + airline);
        btnBook.setOnClickListener(v -> redirectToAirline(airline));
        card.addView(btnBook);

        resultContainer.addView(card);
    }

    private void redirectToAirline(String airline) {
        String pkg = "";

        airline = airline.toLowerCase();
        if (airline.contains("vietnam")) pkg = "com.vietnamairlines.vna";
        else if (airline.contains("vietjet")) pkg = "com.vietjetair.mobileapp";
        else if (airline.contains("bamboo")) pkg = "com.bambooairways.mobileapp";

        if (pkg.isEmpty()) {
            showError("No app found for this airline.");
            return;
        }

        try {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launchIntent != null) startActivity(launchIntent);
            else startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg)));
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + pkg)));
        }
    }

    private void showError(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        resultContainer.addView(tv);
    }
}