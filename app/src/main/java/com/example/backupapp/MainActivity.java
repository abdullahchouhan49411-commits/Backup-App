
package com.example.backupapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private EditText etNotes;
    private TextView tvStatus;
    private TextView tvFileInfo;
    private WorkManager workManager;

    private static final String PREF_NAME = "notes_backup_prefs";
    private static final String PREF_NOTES = "saved_notes";
    private static final String DAILY_WORK_NAME = "daily_notes_backup";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNotes = findViewById(R.id.etNotes);
        Button btnBackup = findViewById(R.id.btnBackup);
        Button btnDailyBackup = findViewById(R.id.btnDailyBackup);
        tvStatus = findViewById(R.id.tvStatus);
        tvFileInfo = findViewById(R.id.tvFileInfo);

        workManager = WorkManager.getInstance(getApplicationContext());

        String savedNotes = getSharedPreferences(
                PREF_NAME, MODE_PRIVATE
        ).getString(PREF_NOTES, "");

        etNotes.setText(savedNotes);

        btnBackup.setOnClickListener(v -> startBackup());

        btnDailyBackup.setOnClickListener(v -> scheduleDailyBackup());
    }

    private void startBackup() {
        String notes = etNotes.getText().toString();

        if (notes.trim().isEmpty()) {
            etNotes.setError("Please enter your notes");
            return;
        }

        saveNotes(notes);

        Data inputData = new Data.Builder()
                .putString(BackupWorker.KEY_NOTES, notes)
                .build();

        OneTimeWorkRequest backupRequest =
                new OneTimeWorkRequest.Builder(BackupWorker.class)
                        .setInputData(inputData)
                        .build();

        tvStatus.setText("Backup Status: Enqueued");

        tvFileInfo.setText("Waiting for backup...");

        workManager.enqueue(backupRequest);

        workManager.getWorkInfoByIdLiveData(
                backupRequest.getId()
        ).observe(this, workInfo -> {

            if (workInfo != null) {
                updateStatus(workInfo);

                if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                    tvFileInfo.setText(
                            "Backup file created!\n"
                                    + getFilesDir().getAbsolutePath()
                                    + "/notes_backup.txt"
                    );
                } else if (workInfo.getState() == WorkInfo.State.FAILED) {
                    tvFileInfo.setText("Backup failed!");
                }
            }
        });
    }

    private void scheduleDailyBackup() {
        String notes = etNotes.getText().toString();

        if (notes.trim().isEmpty()) {
            etNotes.setError("Please enter your notes");
            return;
        }

        saveNotes(notes);

        PeriodicWorkRequest dailyRequest =
                new PeriodicWorkRequest.Builder(
                        BackupWorker.class,
                        24,
                        TimeUnit.HOURS
                ).build();

        workManager.enqueueUniquePeriodicWork(
                DAILY_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                dailyRequest
        );

        tvStatus.setText("Daily backup scheduled successfully!");

        workManager.getWorkInfosForUniqueWorkLiveData(
                DAILY_WORK_NAME
        ).observe(this, workInfos -> {

            if (workInfos != null && !workInfos.isEmpty()) {
                updateStatus(workInfos.get(0));
            }
        });
    }

    private void saveNotes(String notes) {
        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .putString(PREF_NOTES, notes)
                .apply();
    }

    private void updateStatus(WorkInfo workInfo) {

        switch (workInfo.getState()) {

            case ENQUEUED:
                tvStatus.setText("Backup Status: Enqueued");
                break;

            case RUNNING:
                tvStatus.setText("Backup Status: Running...");
                break;

            case SUCCEEDED:
                tvStatus.setText("Backup Status: Successful!");
                break;

            case FAILED:
                tvStatus.setText("Backup Status: Failed!");
                break;

            case BLOCKED:
                tvStatus.setText("Backup Status: Blocked");
                break;

            case CANCELLED:
                tvStatus.setText("Backup Status: Cancelled");
                break;
        }
    }
}
