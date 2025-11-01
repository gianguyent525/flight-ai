package com.example.lgoin;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

public class SearchActivity extends AppCompatActivity {

    EditText etFrom, etTo, etDate;
    Button btnSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.search_activity);

        etFrom = findViewById(R.id.etFrom);
        etTo = findViewById(R.id.etTo);
        etDate = findViewById(R.id.etDate);
        btnSearch = findViewById(R.id.btnSearch);

        btnSearch.setOnClickListener(v -> {
            String from = etFrom.getText().toString().trim();
            String to = etTo.getText().toString().trim();
            String date = etDate.getText().toString().trim();

            Intent intent = new Intent(SearchActivity.this, ResultActivity.class);
            intent.putExtra("from", from);
            intent.putExtra("to", to);
            intent.putExtra("date", date);
            startActivity(intent);
        });

        Button askAiBtn = findViewById(R.id.askAiBtn);
        askAiBtn.setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, ChatbotActivity.class);
            startActivity(intent);
        });
    }
}