package com.example.myapplication;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NoteDetailActivity extends AppCompatActivity {

    private static final int EDIT_REQUEST         = 10;
    private static final int ADD_CAMERA_REQUEST   = 11;
    private static final int ADD_GALLERY_REQUEST  = 12;
    private static final int GALLERY_PERMISSION   = 13;

    private ImageView imageView;
    private TextView  locationTextView;
    private TextView  pageIndicatorTextView;
    private TextView  pageCountTextView;
    private TextView  dateCreatedTextView;
    private TextView  extractedTextView;

    private List<NoteImage> noteImages;
    private int    currentIndex = 0;
    private String currentImagePath;
    private long   noteId;
    private String tempCameraPath;

    private BroadcastReceiver ocrReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                android.widget.Toast.makeText(this, "Crash: " + throwable.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            });
        });

        try {
            setContentView(R.layout.activity_note_detail);

        imageView            = findViewById(R.id.detailImageView);
        TextView titleView   = findViewById(R.id.detailTitleTextView);
        TextView subjectView = findViewById(R.id.detailSubjectTextView);
        TextView topicView   = findViewById(R.id.detailTopicTextView);
        locationTextView     = findViewById(R.id.detailLocationTextView);
        dateCreatedTextView  = findViewById(R.id.detailDateCreatedTextView);
        pageCountTextView    = findViewById(R.id.detailPageCountTextView);
        pageIndicatorTextView= findViewById(R.id.pageIndicatorTextView);
        extractedTextView    = findViewById(R.id.detailExtractedTextView);

        Button backBtn    = findViewById(R.id.detailHomeButton);
        Button prevBtn    = findViewById(R.id.prevImageButton);
        Button nextBtn    = findViewById(R.id.nextImageButton);
        Button editBtn    = findViewById(R.id.detailEditButton);
        Button deleteBtn  = findViewById(R.id.detailDeleteButton);
        Button addPageBtn = findViewById(R.id.detailAddPageButton);


        noteId = getIntent().getLongExtra("noteId", -1);
        String title   = getIntent().getStringExtra("title");
        String subject = getIntent().getStringExtra("subject");
        String topic   = getIntent().getStringExtra("topic");
        String fallbackPath = getIntent().getStringExtra("imagePath");
        double fallbackLat  = getIntent().getDoubleExtra("latitude",  0);
        double fallbackLng  = getIntent().getDoubleExtra("longitude", 0);

        titleView.setText(title   != null ? title   : "Note");
        subjectView.setText(subject != null && !subject.isEmpty() ? subject : "-");
        topicView.setText(topic     != null && !topic.isEmpty()   ? topic   : "-");

        loadNoteData(fallbackPath, fallbackLat, fallbackLng);

        
        ocrReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long finishedNoteId = intent.getLongExtra("noteId", -1);
                if (finishedNoteId == noteId) {
                    reloadExtractedText();
                }
            }
        };

        IntentFilter filter = new IntentFilter("com.example.myapplication.IMAGE_PROCESSED");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(ocrReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(ocrReceiver, filter);
        }

        
        backBtn.setOnClickListener(v -> finish());

        prevBtn.setOnClickListener(v -> {
            if (noteImages == null || currentIndex <= 0) return;
            showImageAtIndex(--currentIndex);
        });
        nextBtn.setOnClickListener(v -> {
            if (noteImages == null || currentIndex >= noteImages.size() - 1) return;
            showImageAtIndex(++currentIndex);
        });

        
        editBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditNoteActivity.class);
            intent.putExtra("noteId", noteId);
            startActivityForResult(intent, EDIT_REQUEST);
        });

        
        deleteBtn.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("This will permanently delete this note and all its images.")
                .setPositiveButton("Delete", (d, w) -> {
                    NoteDatabase db = NoteDatabase.getInstance(this);
                    db.deleteNoteImages(noteId);
                    db.deleteNote(noteId);
                    Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show()
        );

        
        addPageBtn.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Add Page")
                .setItems(new String[]{"Take Photo", "Import from Gallery"}, (d, which) -> {
                    if (which == 0) openCameraForPage();
                    else            openGalleryForPage();
                })
                .show()
        );

        

        
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.toString();
            android.widget.Toast.makeText(this, "FATAL ONCREATE ERRROR: " + msg, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    

    private void showMoveFolderDialog() {
        long userId = getSharedPreferences("SnapNotePrefs", MODE_PRIVATE).getLong("userId", -1);
        NoteDatabase db = NoteDatabase.getInstance(this);
        java.util.List<String> folders = db.getFolders(userId);

        
        String[] items = new String[folders.size() + 1];
        for (int i = 0; i < folders.size(); i++) items[i] = "" + folders.get(i);
        items[folders.size()] = "New folder…";

        new AlertDialog.Builder(this)
                .setTitle("Move to Folder")
                .setItems(items, (d, which) -> {
                    if (which == folders.size()) {
                        showNewFolderInputDialog();
                    } else {
                        moveToFolder(folders.get(which));
                    }
                })
                .show();
    }

    private void showNewFolderInputDialog() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Folder name");
        input.setPadding(64, 32, 64, 8);
        input.setTextColor(getResources().getColor(R.color.text_primary,   getTheme()));
        input.setHintTextColor(getResources().getColor(R.color.text_hint,   getTheme()));

        new AlertDialog.Builder(this)
                .setTitle("New Folder")
                .setView(input)
                .setPositiveButton("Create & Move", (d, w) -> {
                    String name = input.getText().toString().trim().toLowerCase();
                    if (!name.isEmpty()) moveToFolder(name);
                    else Toast.makeText(this, "Folder name cannot be empty", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void moveToFolder(String folder) {
        if (noteId == -1) return;
        NoteDatabase db = NoteDatabase.getInstance(this);
        Note note = db.getNoteById(noteId);
        if (note == null) return;
        note.setFolder(folder);
        db.updateNote(note);
        Toast.makeText(this, "Moved to \"" + folder + "\"", Toast.LENGTH_SHORT).show();
    }

    

    private void reloadExtractedText() {
        if (noteId != -1 && extractedTextView != null) {
            Note note = NoteDatabase.getInstance(this).getNoteById(noteId);
            if (note != null && note.getExtractedText() != null && !note.getExtractedText().isEmpty()) {
                extractedTextView.setText(note.getExtractedText());
            } else {
                extractedTextView.setText("No text extracted yet or extraction failed.");
            }
        }
    }

    private void loadNoteData(String fallbackPath, double fallbackLat, double fallbackLng) {
        if (noteId != -1) {
            NoteDatabase db = NoteDatabase.getInstance(this);
            noteImages = db.getNoteImages(noteId);

            Note note = db.getNoteById(noteId);
            if (note != null && dateCreatedTextView != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
                dateCreatedTextView.setText(sdf.format(new Date(note.getDateCreated())));

                if (note.getExtractedText() != null && !note.getExtractedText().isEmpty()) {
                    extractedTextView.setText(note.getExtractedText());
                } else {

                     extractedTextView.setText("No text found or still processing...");
                }
            }
        }
        refreshPageCount();

        if (noteImages != null && !noteImages.isEmpty()) {
            showImageAtIndex(0);
        } else {
            currentImagePath = fallbackPath;
            showSingleImageWithLocation(fallbackPath, fallbackLat, fallbackLng);
            updatePageIndicator(1, 1);
        }
    }

    private void refreshPageCount() {
        int n = (noteImages != null) ? noteImages.size() : 1;
        if (pageCountTextView != null)
            pageCountTextView.setText(n + (n == 1 ? " page" : " pages"));
    }

    private void showImageAtIndex(int idx) {
        if (noteImages == null || idx < 0 || idx >= noteImages.size()) return;
        NoteImage img = noteImages.get(idx);
        currentImagePath = img.getImagePath();
        locationTextView.setText((img.getLatitude() != 0 || img.getLongitude() != 0)
                ? String.format(Locale.getDefault(), "%.6f, %.6f", img.getLatitude(), img.getLongitude())
                : "Not available");
        loadBitmap(currentImagePath);
        updatePageIndicator(idx + 1, noteImages.size());
    }

    private void showSingleImageWithLocation(String path, double lat, double lng) {
        locationTextView.setText((lat != 0 || lng != 0)
                ? String.format(Locale.getDefault(), "%.6f, %.6f", lat, lng)
                : "Not available");
        loadBitmap(path);
    }

    private void loadBitmap(String path) {
        if (path == null) return;
        File f = new File(path);
        if (!f.exists()) return;
        Bitmap bm = BitmapFactory.decodeFile(path);
        if (bm != null) imageView.setImageBitmap(bm);
    }

    private void updatePageIndicator(int cur, int total) {
        if (pageIndicatorTextView != null)
            pageIndicatorTextView.setText(cur + " / " + total);
    }

    

    

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);

        if (req == EDIT_REQUEST && res == RESULT_OK) {

            if (noteId != -1) {
                Note note = NoteDatabase.getInstance(this).getNoteById(noteId);
                if (note != null) {
                    ((TextView) findViewById(R.id.detailTitleTextView)).setText(note.getTitle());
                    ((TextView) findViewById(R.id.detailSubjectTextView)).setText(
                            note.getSubject() != null && !note.getSubject().isEmpty() ? note.getSubject() : "-");
                    ((TextView) findViewById(R.id.detailTopicTextView)).setText(
                            note.getTopic() != null && !note.getTopic().isEmpty() ? note.getTopic() : "-");
                }
            }
        } else if (req == ADD_CAMERA_REQUEST && res == RESULT_OK && tempCameraPath != null) {
            addPageFromPath(tempCameraPath);
        } else if (req == ADD_GALLERY_REQUEST && res == RESULT_OK && data != null) {
            try {
                String path = copyGalleryImage(data.getData());
                addPageFromPath(path);
            } catch (IOException e) {
                Toast.makeText(this, "Failed to import image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void addPageFromPath(String path) {
        if (noteId == -1) return;
        NoteDatabase db = NoteDatabase.getInstance(this);
        db.insertNoteImage(noteId, path, 0, 0);

        
        noteImages = db.getNoteImages(noteId);
        refreshPageCount();
        currentIndex = noteImages.size() - 1;
        showImageAtIndex(currentIndex);

        
        Intent svc = new Intent(this, NoteService.class);
        svc.putExtra("noteId", noteId);
        startService(svc);

        Toast.makeText(this, "Page added", Toast.LENGTH_SHORT).show();
    }

    

    private void openCameraForPage() {
        try {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File f = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "PAGE_" + ts + ".jpg");
            tempCameraPath = f.getAbsolutePath();
            Uri uri = FileProvider.getUriForFile(this, "com.example.myapplication.fileprovider", f);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            startActivityForResult(intent, ADD_CAMERA_REQUEST);
        } catch (Exception e) {
            Toast.makeText(this, "Error opening camera", Toast.LENGTH_SHORT).show();
        }
    }

    

    private void openGalleryForPage() {
        String perm = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{perm}, GALLERY_PERMISSION);
        } else {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(Intent.createChooser(intent, "Select image"), ADD_GALLERY_REQUEST);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] p, @NonNull int[] r) {
        super.onRequestPermissionsResult(req, p, r);
        if (req == GALLERY_PERMISSION && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(Intent.createChooser(intent, "Select image"), ADD_GALLERY_REQUEST);
        }
    }

    private String copyGalleryImage(Uri uri) throws IOException {
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File dest = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "ADD_" + ts + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) throw new IOException("Stream null");
            byte[] buf = new byte[8192]; int len;
            while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
        }
        return dest.getAbsolutePath();
    }

    



    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ocrReceiver != null) {
            unregisterReceiver(ocrReceiver);
        }
    }
}
