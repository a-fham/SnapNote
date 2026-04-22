package com.example.myapplication;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class CaptureActivity extends AppCompatActivity {

    private static final int CAMERA_REQUEST   = 100;
    private static final int PERMISSION_REQUEST = 200;
    private static final int LOCATION_PERMISSION = 300;
    private static final int GALLERY_REQUEST  = 400;
    private static final int GALLERY_PERMISSION = 500;

    private ImageView  imageView;
    private EditText   titleEditText, subjectEditText, topicEditText, folderEditText;
    private TextView   imageCountTextView;
    private String     imagePath;

    private final ArrayList<String> capturedImagePaths = new ArrayList<>();
    private final ArrayList<Double> capturedLatitudes  = new ArrayList<>();
    private final ArrayList<Double> capturedLongitudes = new ArrayList<>();

    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capture);

        sharedPreferences    = getSharedPreferences("SnapNotePrefs", MODE_PRIVATE);
        fusedLocationClient  = LocationServices.getFusedLocationProviderClient(this);

        imageView         = findViewById(R.id.imagePreview);
        titleEditText     = findViewById(R.id.titleEditText);
        subjectEditText   = findViewById(R.id.subjectEditText);
        topicEditText     = findViewById(R.id.topicEditText);
        folderEditText    = findViewById(R.id.folderEditText);
        imageCountTextView= findViewById(R.id.imageCountTextView);

        Button captureBtn = findViewById(R.id.captureButton);
        Button galleryBtn = findViewById(R.id.galleryButton);
        Button saveBtn    = findViewById(R.id.saveButton);
        Button homeBtn    = findViewById(R.id.homeButton);

        requestLocationPermission();

        captureBtn.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST);
            } else {
                getCurrentLocation();
                openCamera();
            }
        });

        galleryBtn.setOnClickListener(v -> openGallery());
        saveBtn.setOnClickListener(v -> saveNote());
        homeBtn.setOnClickListener(v -> { startActivity(new Intent(this, DashboardActivity.class)); finish(); });
    }

    

    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION);
        } else {
            getCurrentLocation();
        }
    }

    @SuppressLint("MissingPermission")
    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;
        fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) currentLocation = loc;
        });
    }

    

    private void openCamera() {
        try {
            File photoFile = createImageFile();
            if (photoFile == null) { Toast.makeText(this, "Could not create image file", Toast.LENGTH_SHORT).show(); return; }
            Uri photoUri = FileProvider.getUriForFile(this,
                    "com.example.myapplication.fileprovider", photoFile);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            startActivityForResult(intent, CAMERA_REQUEST);
        } catch (Exception e) {
            Toast.makeText(this, "Error opening camera", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() {
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        try {
            File f = File.createTempFile("JPEG_" + ts + "_", ".jpg", dir);
            imagePath = f.getAbsolutePath();
            return f;
        } catch (IOException e) { return null; }
    }

    

    private void openGallery() {
        String permission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, GALLERY_PERMISSION);
        } else {
            launchGalleryIntent();
        }
    }

    private void launchGalleryIntent() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, GALLERY_REQUEST);
    }

    private String copyGalleryImage(android.net.Uri uri) throws java.io.IOException {
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File dest = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "GALLERY_" + ts + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) throw new IOException("Cannot open input stream");
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
        }
        return dest.getAbsolutePath();
    }

    

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CAMERA_REQUEST && resultCode == RESULT_OK && imagePath != null) {
            addImage(imagePath);
        } else if (requestCode == GALLERY_REQUEST && resultCode == RESULT_OK && data != null) {
            try {
                String path = copyGalleryImage(data.getData());
                addImage(path);
            } catch (IOException e) {
                Toast.makeText(this, "Failed to import image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void addImage(String path) {
        Bitmap bm = BitmapFactory.decodeFile(path);
        if (bm != null) imageView.setImageBitmap(bm);
        capturedImagePaths.add(path);
        double lat = currentLocation != null ? currentLocation.getLatitude()  : 0;
        double lng = currentLocation != null ? currentLocation.getLongitude() : 0;
        capturedLatitudes.add(lat);
        capturedLongitudes.add(lng);
        updateImageCount();
    }

    private void updateImageCount() {
        if (imageCountTextView != null)
            imageCountTextView.setText(capturedImagePaths.size() + " image(s) captured");
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] perms, @NonNull int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == PERMISSION_REQUEST && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else if (req == LOCATION_PERMISSION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        } else if (req == GALLERY_PERMISSION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            launchGalleryIntent();
        }
    }

    

    private void saveNote() {
        if (capturedImagePaths.isEmpty()) {
            Toast.makeText(this, "Capture or import at least 1 image", Toast.LENGTH_SHORT).show();
            return;
        }
        long userId = sharedPreferences.getLong("userId", -1);
        if (userId == -1) { Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show(); return; }

        String title  = titleEditText.getText().toString().trim();
        String subject= subjectEditText.getText().toString().trim();
        String topic  = topicEditText.getText().toString().trim();
        String folder = folderEditText.getText().toString().trim().toLowerCase();
        if (title.isEmpty())  title  = "Note";
        if (folder.isEmpty()) folder = "general";

        Note note = new Note(title, subject, topic, capturedImagePaths.get(0));
        note.setUserId(userId);
        note.setFolder(folder);
        note.setLatitude( capturedLatitudes.get(0));
        note.setLongitude(capturedLongitudes.get(0));

        NoteDatabase db = NoteDatabase.getInstance(this);
        long noteId = db.insertNote(note);

        if (noteId > 0) {
            for (int i = 0; i < capturedImagePaths.size(); i++) {
                db.insertNoteImage(noteId, capturedImagePaths.get(i),
                        capturedLatitudes.get(i), capturedLongitudes.get(i));
            }

            Intent svc = new Intent(this, NoteService.class);
            svc.putExtra("noteId", noteId);
            startService(svc);

            Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
        }
    }
}
