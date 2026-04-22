package com.example.myapplication;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.util.Log;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.util.List;
import com.google.android.gms.tasks.Tasks;


public class NoteService extends Service {

    private static final String TAG = "NoteService";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            long noteId = intent.getLongExtra("noteId", -1);
            if (noteId > 0) {
                new Thread(() -> processNoteImages(noteId)).start();
            }
        }
        return START_NOT_STICKY;
    }

    private void processNoteImages(long noteId) {
        try {
            NoteDatabase db = NoteDatabase.getInstance(this);
            List<NoteImage> images = db.getNoteImages(noteId);
            if (images.isEmpty()) { 
                stopSelf(); 
                return; 
            }

            StringBuilder allText = new StringBuilder();
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

            for (NoteImage img : images) {
                File imgFile = new File(img.getImagePath());
                if (imgFile.exists()) {
                    InputImage inputImage = InputImage.fromFilePath(this, Uri.fromFile(imgFile));
                    

                    com.google.mlkit.vision.text.Text result = Tasks.await(recognizer.process(inputImage));
                    
                    String text = result.getText().trim();
                    if (!text.isEmpty()) {
                        if (allText.length() > 0) {
                            allText.append("\n\n");
                        }
                        allText.append(text);
                    }
                }
            }

            recognizer.close();

            if (allText.length() > 0) {
                db.updateExtractedText(noteId, allText.toString());
                
                Intent done = new Intent("com.example.myapplication.IMAGE_PROCESSED");
                done.putExtra("noteId", noteId);
                sendBroadcast(done);
            }
        } catch (Exception e) {
            Log.e(TAG, "OCR failed", e);
        } finally {
            stopSelf();
        }
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
