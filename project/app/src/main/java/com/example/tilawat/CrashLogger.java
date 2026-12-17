package com.example.tilawat;

import android.content.Context;
import android.os.Environment;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CrashLogger implements Thread.UncaughtExceptionHandler {
    private final Context ctx;
    private final Thread.UncaughtExceptionHandler defaultHandler;

    public CrashLogger(Context ctx) {
        this.ctx = ctx;
        this.defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        try {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            e.printStackTrace(pw);
            String stackTrace = sw.toString();

            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            String log = "=== CRASH at " + time + " ===\n" + stackTrace + "\n\n";

            // حفظ في Downloads
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "Tilawat");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "crash.log");

            FileWriter fw = new FileWriter(file, true);
            fw.write(log);
            fw.close();
        } catch (Exception ignored) {}

        if (defaultHandler != null) {
            defaultHandler.uncaughtException(t, e);
        }
    }
}
