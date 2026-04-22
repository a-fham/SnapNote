package com.example.myapplication;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NoteAdapter extends BaseAdapter {
    private Context context;
    private List<Note> notes;
    private LayoutInflater inflater;

    public NoteAdapter(Context context, List<Note> notes) {
        this.context = context;
        this.notes = notes;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return notes.size();
    }

    @Override
    public Object getItem(int position) {
        return notes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return notes.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_note, parent, false);
            holder = new ViewHolder();
            holder.titleTextView   = convertView.findViewById(R.id.noteTitleTextView);
            holder.subjectTextView = convertView.findViewById(R.id.noteSubjectTextView);
            holder.topicTextView   = convertView.findViewById(R.id.noteTopicTextView);
            holder.folderTextView  = convertView.findViewById(R.id.noteFolderTextView);
            holder.dateTextView    = convertView.findViewById(R.id.noteDateTextView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Note note = notes.get(position);
        holder.titleTextView.setText(note.getTitle());

        if (note.getSubject() != null && !note.getSubject().isEmpty()) {
            holder.subjectTextView.setText(note.getSubject());
            holder.subjectTextView.setVisibility(View.VISIBLE);
        } else {
            holder.subjectTextView.setVisibility(View.GONE);
        }

        if (note.getTopic() != null && !note.getTopic().isEmpty()) {
            holder.topicTextView.setText(note.getTopic());
            holder.topicTextView.setVisibility(View.VISIBLE);
        } else {
            holder.topicTextView.setVisibility(View.GONE);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        holder.dateTextView.setText(sdf.format(new Date(note.getDateModified())));

        
        if (holder.folderTextView != null) {
            String folder = note.getFolder();
            if (folder != null && !folder.isEmpty() && !folder.equals("General")) {
                holder.folderTextView.setText("" + folder);
                holder.folderTextView.setVisibility(View.VISIBLE);
            } else {
                holder.folderTextView.setVisibility(View.GONE);
            }
        }

        return convertView;
    }

    static class ViewHolder {
        TextView titleTextView;
        TextView subjectTextView;
        TextView topicTextView;
        TextView folderTextView;
        TextView dateTextView;
    }
}
