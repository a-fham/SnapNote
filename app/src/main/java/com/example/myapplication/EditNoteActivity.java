package com.example.myapplication;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class EditNoteActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        long noteId = getIntent().getLongExtra("noteId", -1);
        if (noteId == -1) { finish(); return; }

        NoteDatabase db = NoteDatabase.getInstance(this);
        Note note = db.getNoteById(noteId);
        if (note == null) { finish(); return; }

        EditText titleField   = findViewById(R.id.editTitleEditText);
        EditText subjectField = findViewById(R.id.editSubjectEditText);
        EditText topicField   = findViewById(R.id.editTopicEditText);
        EditText folderField  = findViewById(R.id.editFolderEditText);
        Button   cancelBtn    = findViewById(R.id.editCancelButton);
        Button   saveHeaderBtn= findViewById(R.id.editSaveButton);
        Button   saveLargeBtn = findViewById(R.id.editSaveButtonLarge);

        
        titleField.setText(note.getTitle());
        subjectField.setText(note.getSubject());
        topicField.setText(note.getTopic());
        folderField.setText(note.getFolder());

        Runnable saveAction = () -> {
            String title = titleField.getText().toString().trim();
            if (title.isEmpty()) { titleField.setError("Title required"); return; }

            note.setTitle(title);
            note.setSubject(subjectField.getText().toString().trim());
            note.setTopic(topicField.getText().toString().trim());
            String folder = folderField.getText().toString().trim();
            note.setFolder(folder.isEmpty() ? "General" : folder);

            db.updateNote(note);
            Toast.makeText(this, "Note updated", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        };

        saveHeaderBtn.setOnClickListener(v -> saveAction.run());
        saveLargeBtn.setOnClickListener(v  -> saveAction.run());
        cancelBtn.setOnClickListener(v     -> finish());
    }
}
