package ru.thoughtlog;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_SPEECH = 1001;

    private TextView logView;
    private File logFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        logFile = new File(getFilesDir(), "log.txt");
        logView = (TextView) findViewById(R.id.log_text);
        refresh();

        findViewById(R.id.btn_mic).setOnClickListener(v -> startSpeech());
        findViewById(R.id.btn_export).setOnClickListener(v -> exportLog());
        findViewById(R.id.btn_delete_last).setOnClickListener(v -> deleteLast());
        findViewById(R.id.btn_clear).setOnClickListener(v -> {
            logFile.delete();
            refresh();
        });
    }

    private void startSpeech() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Говори, я записываю");
        try {
            startActivityForResult(intent, REQ_SPEECH);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Распознавание речи недоступно на этом устройстве",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String text = results.get(0);
                if (text != null && !text.trim().isEmpty()) {
                    append(text.trim().replace('\n', ' '));
                }
            }
        }
    }

    private void append(String text) {
        String stamp =
                new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        try (FileWriter w = new FileWriter(logFile, true)) {
            w.write(stamp + " — " + text + "\n");
        } catch (IOException e) {
            Toast.makeText(this, "Не удалось сохранить запись", Toast.LENGTH_SHORT).show();
            return;
        }
        refresh();
    }

    private void refresh() {
        String all = readAll();
        if (all.isEmpty()) {
            all = "Пока пусто. Нажми микрофон и скажи мысль.";
        }
        logView.setText(all);
    }

    private String readAll() {
        if (!logFile.exists()) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new FileReader(logFile))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
            }
        } catch (IOException ignored) {
        }
        return sb.toString();
    }

    private void exportLog() {
        String all = readAll();
        if (all.isEmpty()) {
            Toast.makeText(this, "Журнал пуст — экспортировать нечего",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "МысльЖурнал");
        send.putExtra(Intent.EXTRA_TEXT, all);
        startActivity(Intent.createChooser(send, "Куда отправить журнал"));
    }

    private void deleteLast() {
        String all = readAll();
        if (all.isEmpty()) {
            Toast.makeText(this, "Журнал пуст", Toast.LENGTH_SHORT).show();
            return;
        }
        int lastBreak = all.lastIndexOf('\n');
        String remaining = (lastBreak >= 0) ? all.substring(0, lastBreak) : "";
        try (FileWriter w = new FileWriter(logFile, false)) {
            w.write(remaining);
        } catch (IOException e) {
            Toast.makeText(this, "Не удалось изменить журнал", Toast.LENGTH_SHORT).show();
        }
        refresh();
    }
}
