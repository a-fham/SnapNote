package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    private EditText searchEditText;
    private Spinner filterSpinner;
    private ListView listView;
    private NoteDatabase db;
    private List<Note> notes;
    private SharedPreferences sharedPreferences;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        sharedPreferences = getSharedPreferences("SnapNotePrefs", MODE_PRIVATE);
        db = NoteDatabase.getInstance(this);
        notes = new ArrayList<>();

        userId = sharedPreferences.getLong("userId", -1);
        if (userId == -1) { Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show(); finish(); return; }

        searchEditText  = findViewById(R.id.searchEditText);
        Button searchButton = findViewById(R.id.searchButton);
        Button homeButton   = findViewById(R.id.homeButton);
        filterSpinner   = findViewById(R.id.filterSpinner);
        listView        = findViewById(R.id.notesListView);

        
        String[] filters = {"All", "Subject", "Topic", "Folder"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, filters);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filterSpinner.setAdapter(spinnerAdapter);

        NoteAdapter noteAdapter = new NoteAdapter(this, notes);
        listView.setAdapter(noteAdapter);

        
        String folderFilter = getIntent().getStringExtra("folderFilter");
        if (folderFilter != null && !folderFilter.isEmpty()) {
            searchEditText.setText(folderFilter);

            for (int i = 0; i < filters.length; i++) {
                if (filters[i].equals("Folder")) { filterSpinner.setSelection(i); break; }
            }
            performSearch(folderFilter, "Folder", noteAdapter);
        } else {

            performSearch("", "All", noteAdapter);
        }

        listView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < notes.size()) openNote(notes.get(position));
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < notes.size()) {
                showNoteOptionsMenu(notes.get(position), noteAdapter);
            }
            return true;
        });

        searchButton.setOnClickListener(v -> {
            String keyword = searchEditText.getText().toString().trim();
            String filter  = filterSpinner.getSelectedItem().toString();
            performSearch(keyword, filter, noteAdapter);
        });

        homeButton.setOnClickListener(v -> { startActivity(new Intent(this, DashboardActivity.class)); finish(); });
    }

    private void performSearch(String keyword, String filter, NoteAdapter noteAdapter) {
        notes.clear();

        if (TextUtils.isEmpty(keyword)) {
            notes.addAll(db.getAllNotes(userId));
        } else {
            switch (filter) {
                case "Subject": notes.addAll(db.getNotesBySubject(keyword, userId)); break;
                case "Topic":   notes.addAll(db.getNotesByTopic(keyword, userId));   break;
                case "Folder":  notes.addAll(db.getNotesByFolder(keyword, userId));  break;
                default:        notes.addAll(db.searchNotes(keyword, userId));       break;
            }
        }

        noteAdapter.notifyDataSetChanged();
        if (notes.isEmpty() && !TextUtils.isEmpty(keyword))
            Toast.makeText(this, "No notes found", Toast.LENGTH_SHORT).show();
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

    private void showNoteOptionsMenu(Note note, NoteAdapter adapter) {
        String[] options = {"Open Note", "Edit Name", "Move to Folder", "Delete Note"};
        new android.app.AlertDialog.Builder(this)
                .setTitle(note.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: openNote(note); break;
                        case 1: showEditNameDialog(note, adapter); break;
                        case 2: showMoveFolderDialog(note, adapter); break;
                        case 3: confirmDeleteNote(note, adapter); break;
                    }
                })
                .show();
    }

    private void refreshList(NoteAdapter noteAdapter) {
        String keyword = searchEditText.getText().toString().trim();
        String filter  = filterSpinner.getSelectedItem().toString();
        performSearch(keyword, filter, noteAdapter);
    }

    private void showEditNameDialog(Note note, NoteAdapter adapter) {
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
                        db.updateNote(note);
                        refreshList(adapter);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showMoveFolderDialog(Note note, NoteAdapter adapter) {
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
                                        refreshList(adapter);
                                    }
                                }).show();
                    } else {
                        note.setFolder(folders.get(which));
                        db.updateNote(note);
                        refreshList(adapter);
                    }
                }).show();
    }

    private void confirmDeleteNote(Note note, NoteAdapter adapter) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("Are you sure you want to delete this note?")
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteNoteImages(note.getId());
                    db.deleteNote(note.getId());
                    refreshList(adapter);
                    Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
