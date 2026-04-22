package com.example.myapplication;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class NoteReceiver extends BroadcastReceiver {
    private static final String TAG = "NoteReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if ("com.example.myapplication.IMAGE_PROCESSED".equals(intent.getAction())) {
            String imagePath = intent.getStringExtra("imagePath");
            Log.d(TAG, "Image processed: " + imagePath);
        }
    }
}
