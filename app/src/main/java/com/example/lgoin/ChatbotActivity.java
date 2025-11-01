package com.example.lgoin;

import com.example.lgoin.BuildConfig;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import okhttp3.*;
import com.google.gson.*;
import java.io.IOException;

public class ChatbotActivity extends AppCompatActivity {

    private LinearLayout chatContainer;
    private EditText inputMessage;
    private OkHttpClient client = new OkHttpClient();

    // Replace with your keys
    private static final String openAiKey = BuildConfig.OPENAI_API_KEY;
    private static final String flightKey = BuildConfig.AVIATIONSTACK_KEY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.chatbot_screen);

        chatContainer = findViewById(R.id.chatContainer);
        inputMessage = findViewById(R.id.inputMessage);
        Button sendButton = findViewById(R.id.sendButton);

        sendButton.setOnClickListener(v -> {
            String message = inputMessage.getText().toString().trim();
            if (!message.isEmpty()) {
                addMessage("You: " + message);
                inputMessage.setText("");
                interpretFlightQuery(message);
            }
        });
    }

    private void addMessage(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        chatContainer.addView(tv);
    }

    private void addBookButton(String airlineName, String packageName, String fallbackUrl) {
        Button btn = new Button(this);
        btn.setText("Book Now (" + airlineName + ")");
        btn.setOnClickListener(v -> openAirlineApp(packageName, fallbackUrl));
        chatContainer.addView(btn);
    }

    private void openAirlineApp(String packageName, String storeUrl) {
        PackageManager pm = getPackageManager();
        Intent intent = pm.getLaunchIntentForPackage(packageName);
        if (intent != null) {
            startActivity(intent);
        } else {
            Intent storeIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl));
            startActivity(storeIntent);
        }
    }

    // --- Step 1: Ask OpenAI to extract details ---
    private void interpretFlightQuery(String message) {
        String json = "{"
                + "\"model\": \"gpt-3.5-turbo\","
                + "\"messages\": ["
                + "{\"role\": \"system\", \"content\": \"You are a flight assistant. Extract origin, destination, and date from user input and return JSON with keys: origin, destination, date (YYYY-MM-DD). If unknown, set null.\"},"
                + "{\"role\": \"user\", \"content\": \"" + message + "\"}"
                + "]"
                + "}";

        RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url("https://api.openai.com/v1/chat/completions")
                .header("Authorization", "Bearer " + openAiKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ChatbotActivity.this, "Network error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String responseBody = response.body().string();
                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(ChatbotActivity.this, "API error: " + response.code() + "\n" + responseBody, Toast.LENGTH_LONG).show()
                    );
                    return;
                }
                String res = response.body().string();
                JsonObject jsonObject = JsonParser.parseString(res).getAsJsonObject();
                String reply = jsonObject
                        .getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString();

                runOnUiThread(() -> addMessage("AI parsed: " + reply));

                try {
                    JsonObject parsed = JsonParser.parseString(reply).getAsJsonObject();
                    String origin = parsed.get("origin").getAsString();
                    String destination = parsed.get("destination").getAsString();
                    String date = parsed.get("date").getAsString();

                    runOnUiThread(() ->
                            addMessage("Searching flights: " + origin + " → " + destination + " on " + date)
                    );

                    fetchFlights(origin, destination, date);
                } catch (Exception ex) {
                    runOnUiThread(() -> addMessage("Could not parse AI reply as JSON."));
                }
            }
        });
    }

    // --- Step 2: Fetch flight data from AviationStack ---
    private void fetchFlights(String origin, String destination, String date) {
        if (origin == null || destination == null) {
            runOnUiThread(() -> addMessage("Missing flight info."));
            return;
        }

        String url = "https://api.aviationstack.com/v1/flights"
                + "?access_key=" + flightKey
                + "&dep_iata=" + origin
                + "&arr_iata=" + destination
                + "&flight_date=" + date;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> addMessage("API Error: " + e.getMessage()));
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() -> addMessage("Flight API failed: " + response.message()));
                    return;
                }

                String result = response.body().string();
                JsonObject json = JsonParser.parseString(result).getAsJsonObject();
                JsonArray flights = json.getAsJsonArray("data");

                if (flights.size() == 0) {
                    runOnUiThread(() -> addMessage("No flights found."));
                    return;
                }

                int limit = Math.min(3, flights.size());
                for (int i = 0; i < limit; i++) {
                    JsonObject flight = flights.get(i).getAsJsonObject();
                    String airline = flight.getAsJsonObject("airline").get("name").getAsString();
                    String flightNum = flight.getAsJsonObject("flight").get("iata").getAsString();
                    String depTime = flight.getAsJsonObject("departure").get("scheduled").getAsString();
                    String arrTime = flight.getAsJsonObject("arrival").get("scheduled").getAsString();

                    runOnUiThread(() -> {
                        addMessage("Found: " + airline + " " + flightNum
                                + "\nDepart: " + depTime
                                + "\nArrive: " + arrTime);

                        // Map some airline names to their app package (adjust if needed)
                        String pkg = null;
                        String storeUrl = "https://play.google.com/store/search?q=" + airline + "&c=apps";
                        if (airline.toLowerCase().contains("vietnam")) pkg = "com.vietnamairlines.vna";
                        else if (airline.toLowerCase().contains("vietjet")) pkg = "com.vietjetair.mobile";
                        else if (airline.toLowerCase().contains("bamboo")) pkg = "com.bambooairways.app";

                        addBookButton(airline, pkg != null ? pkg : "unknown", storeUrl);
                    });
                }
            }
        });
    }
}
