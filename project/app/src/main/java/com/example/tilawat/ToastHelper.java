package com.example.tilawat;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class ToastHelper {
    private static Toast current;

    public static void show(Context ctx, String message, int iconRes) {
        try {
            if (current != null) {
                current.cancel();
                current = null;
            }

            LayoutInflater inflater = LayoutInflater.from(ctx);
            View layout = inflater.inflate(R.layout.toast_custom, null);

            TextView text = layout.findViewById(R.id.toastText);
            ImageView icon = layout.findViewById(R.id.toastIcon);

            text.setText(message);
            icon.setImageResource(iconRes);

            Toast toast = new Toast(ctx.getApplicationContext());
            toast.setDuration(Toast.LENGTH_SHORT);
            toast.setView(layout);
            toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 100);
            toast.show();
            current = toast;
        } catch (Exception e) {
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
        }
    }

    public static void repeat(Context ctx, String message) {
        show(ctx, message, R.drawable.ic_repeat);
    }
}
