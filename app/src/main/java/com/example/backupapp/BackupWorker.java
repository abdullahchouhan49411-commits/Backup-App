package com.example.backupapp;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
public class BackupWorker extends Worker {

    public static final String KEY_NOTES = "notes";

    private static final String PREF_NAME =
            "notes_backup_prefs";

    private static final String PREF_NOTES =
            "saved_notes";

    public BackupWorker(
            @NonNull Context context,
            @NonNull WorkerParameters workerParams) {

        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {

        try {
            String notes = getInputData()
                    .getString(KEY_NOTES);
            if (notes == null) {

                SharedPreferences preferences =
                        getApplicationContext()
                                .getSharedPreferences(
                                        PREF_NAME,
                                        Context.MODE_PRIVATE
                                );

                notes = preferences.getString(
                        PREF_NOTES,
                        ""
                );
            }
            if (notes == null || notes.trim().isEmpty()) {

                return Result.failure();
            }
            File backupFile = new File(
                    getApplicationContext().getFilesDir(),
                    "notes_backup.txt"
            );

            // Write notes into file
            try (FileOutputStream fos =
                         new FileOutputStream(backupFile, false)) {

                fos.write(
                        notes.getBytes(StandardCharsets.UTF_8)
                );

                fos.flush();
            }
            return Result.success();

        } catch (IOException e) {

            e.printStackTrace();
            return Result.retry();

        } catch (Exception e) {

            e.printStackTrace();

            return Result.failure();
        }
    }
}