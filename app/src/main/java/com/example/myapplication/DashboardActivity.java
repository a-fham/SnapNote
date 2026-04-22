package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private static final int  RECENT_LIMIT         = 5;

    private SharedPreferences sharedPreferences;
    private boolean isReturningFromBackground = false;

    private LinearLayout recentNotesContainer;
    private LinearLayout folderChipsContainer;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        sharedPreferences = getSharedPreferences("SnapNotePrefs", MODE_PRIVATE);
        userId = sharedPreferences.getLong("userId", -1);

        TextView accountStatsTextView = findViewById(R.id.accountStatsTextView);
        Button captureButton = findViewById(R.id.captureButton);
        Button searchButton  = findViewById(R.id.searchButton);
        Button logoutButton  = findViewById(R.id.logoutButton);

        recentNotesContainer = findViewById(R.id.recentNotesContainer);
        folderChipsContainer = findViewById(R.id.folderChipsContainer);

        
        NoteDatabase db = NoteDatabase.getInstance(this);
        int noteCount = (userId != -1) ? db.getAllNotes(userId).size() : 0;
        long lastLoginTime = sharedPreferences.getLong("lastLoginTime", 0);
        long notesOpened   = sharedPreferences.getLong("notesOpened", 0);
        double avg = (noteCount > 0) ? (double) notesOpened / noteCount : 0;
        String lastLogin = (lastLoginTime > 0)
                ? new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date(lastLoginTime))
                : "N/A";
        accountStatsTextView.setText(
                "Total notes: " + noteCount
                + "\nNotes opened: " + notesOpened
                + "\nAvg opens/note: " + String.format(Locale.getDefault(), "%.2f", avg)
                + "\nLast login: " + lastLogin);

        captureButton.setOnClickListener(v -> startActivity(new Intent(this, CaptureActivity.class)));
        searchButton.setOnClickListener(v  -> startActivity(new Intent(this, SearchActivity.class)));
        logoutButton.setOnClickListener(v  -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isReturningFromBackground) {
            isReturningFromBackground = false;
        }

        if (userId != -1) {
            refreshRecentNotes();
            refreshFolderChips();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        isReturningFromBackground = true;
        sharedPreferences.edit().putLong("lastActiveTime", System.currentTimeMillis()).apply();
    }

    

    private void refreshRecentNotes() {
        recentNotesContainer.removeAllViews();
        NoteDatabase db = NoteDatabase.getInstance(this);
        List<Note> recent = db.getRecentNotes(userId, RECENT_LIMIT);

        if (recent.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No notes yet — tap Capture Note to get started!");
            empty.setTextColor(getResources().getColor(R.color.text_secondary, getTheme()));
            empty.setTextSize(13);
            empty.setPadding(0, 8, 0, 8);
            recentNotesContainer.addView(empty);
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Note note : recent) {
            View card = inflater.inflate(R.layout.item_recent_note, recentNotesContainer, false);

            TextView title   = card.findViewById(R.id.recentNoteTitleTextView);
            TextView subject = card.findViewById(R.id.recentNoteSubjectTextView);
            TextView folder  = card.findViewById(R.id.recentNoteFolderTextView);
            TextView date    = card.findViewById(R.id.recentNoteDateTextView);

            title.setText(note.getTitle());
            folder.setText(note.getFolder());
            date.setText(sdf.format(new Date(note.getDateModified())));

            if (note.getSubject() != null && !note.getSubject().isEmpty()) {
                subject.setText(note.getSubject());
                subject.setVisibility(View.VISIBLE);
            } else {
                subject.setVisibility(View.GONE);
            }

            card.setOnClickListener(v -> openNote(note));
            card.setOnLongClickListener(v -> {
                showNoteOptionsMenu(note);
                return true;
            });
            recentNotesContainer.addView(card);
        }
    }

    

    private void refreshFolderChips() {
        folderChipsContainer.removeAllViews();
        NoteDatabase db = NoteDatabase.getInstance(this);
        List<String> folders = db.getFolders(userId);

        for (String folder : folders) {
            Button chip = new Button(this);
            chip.setText("" + folder);
            chip.setTextColor(getResources().getColor(R.color.accent_secondary, getTheme()));
            chip.setTextSize(13);
            chip.setTypeface(chip.getTypeface(), Typeface.BOLD);
            chip.setBackgroundResource(R.drawable.btn_secondary);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(10);
            chip.setLayoutParams(lp);
            chip.setPadding(36, 12, 36, 12);
            chip.setStateListAnimator(null);
            chip.setElevation(0);

            chip.setOnClickListener(v -> {
                Intent intent = new Intent(this, SearchActivity.class);
                intent.putExtra("folderFilter", folder);
                startActivity(intent);
            });
            folderChipsContainer.addView(chip);
        }
    }

    

    private void showNoteOptionsMenu(Note note) {
        String[] options = {"Open Note", "Edit Name", "Move to Folder", "Delete Note"};
        new android.app.AlertDialog.Builder(this)
                .setTitle(note.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: openNote(note); break;
                        case 1: showEditNameDialog(note); break;
                        case 2: showMoveFolderDialog(note); break;
                        case 3: confirmDeleteNote(note); break;
                    }
                })
                .show();
    }

    private void showEditNameDialog(Note note) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setText(note.getTitle());
        input.setPadding(64, 32, 64, 8);
        input.setTextColor(getResources().getColor(R.color.text_primary, getTheme()));

        new android.app.AlertDialog.Builder(this)
                .setTitle("Edit Note Name")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        note.setTitle(newName);
                        NoteDatabase.getInstance(this).updateNote(note);
                        refreshRecentNotes();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showMoveFolderDialog(Note note) {
        NoteDatabase db = NoteDatabase.getInstance(this);
        List<String> folders = db.getFolders(userId);

        String[] items = new String[folders.size() + 1];
        for (int i = 0; i < folders.size(); i++) items[i] = "" + folders.get(i);
        items[folders.size()] = "New folder…";

        new android.app.AlertDialog.Builder(this)
                .setTitle("Move to Folder")
                .setItems(items, (d, which) -> {
                    if (which == folders.size()) {
                        android.widget.EditText input = new android.widget.EditText(this);
                        input.setHint("Folder name");
                        input.setPadding(64, 32, 64, 8);
                        new android.app.AlertDialog.Builder(this)
                                .setTitle("New Folder")
                                .setView(input)
                                .setPositiveButton("Move", (d2, w2) -> {
                                    String f = input.getText().toString().trim();
                                    if (!f.isEmpty()) { 
                                        note.setFolder(f); 
                                        db.updateNote(note); 
                                        refreshRecentNotes(); refreshFolderChips(); 
                                    }
                                }).show();
                    } else {
                        note.setFolder(folders.get(which));
                        db.updateNote(note);
                        refreshRecentNotes();
                        refreshFolderChips();
                    }
                }).show();
    }

    private void confirmDeleteNote(Note note) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("Are you sure you want to delete this note?")
                .setPositiveButton("Delete", (d, w) -> {
                    NoteDatabase db = NoteDatabase.getInstance(this);
                    db.deleteNoteImages(note.getId());
                    db.deleteNote(note.getId());
                    refreshRecentNotes();
                    refreshFolderChips();
                    android.widget.Toast.makeText(this, "Note deleted", android.widget.Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    

    private void openNote(Note note) {
        long opened = sharedPreferences.getLong("notesOpened", 0);
        sharedPreferences.edit().putLong("notesOpened", opened + 1).apply();

        Intent intent = new Intent(this, NoteDetailActivity.class);
        intent.putExtra("noteId",    note.getId());
        intent.putExtra("title",     note.getTitle());
        intent.putExtra("subject",   note.getSubject());
        intent.putExtra("topic",     note.getTopic());
        intent.putExtra("imagePath", note.getImagePath());
        intent.putExtra("latitude",  note.getLatitude());
        intent.putExtra("longitude", note.getLongitude());
        startActivity(intent);
    }

    

    private void logout() {
        sharedPreferences.edit().putBoolean("isLoggedIn", false).remove("lastActiveTime").apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }


}
