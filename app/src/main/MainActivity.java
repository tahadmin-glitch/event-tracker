package com.example.eventtracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int CREATE_PDF = 41;
    private DBHelper db;
    private EditText eventInput, searchInput;
    private LinearLayout results;
    private ArrayList<EventRow> visibleRows = new ArrayList<>();
    private String pendingPdfTitle = "events.pdf";
    private final SimpleDateFormat displayDate =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);
    private final SimpleDateFormat fileDate =
            new SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE);

    static class EventRow {
        long id;
        String event;
        long created;
        EventRow(long id, String event, long created) {
            this.id = id; this.event = event; this.created = created;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db = new DBHelper();
        buildUi();
        refreshResults("");
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, float size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(0xFF17212B);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        return b;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(12), dp(18), dp(12));
        return l;
    }

    private void buildUi() {
        LinearLayout page = vertical();
        page.setBackgroundColor(0xFFF3F5F7);

        TextView title = text("Event Tracker", 26, true);
        title.setPadding(0, dp(8), 0, dp(14));
        page.addView(title);

        TextView addTitle = text("Add an event", 18, true);
        page.addView(addTitle);

        eventInput = new EditText(this);
        eventInput.setHint("Enter event description...");
        eventInput.setMinLines(2);
        eventInput.setGravity(Gravity.TOP);
        page.addView(eventInput, new LinearLayout.LayoutParams(-1, -2));

        Button add = button("Save event");
        page.addView(add);
        add.setOnClickListener(v -> addEvent());

        View divider1 = new View(this);
        divider1.setBackgroundColor(0xFFD5DADF);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, dp(1));
        dlp.setMargins(0, dp(16), 0, dp(16));
        page.addView(divider1, dlp);

        page.addView(text("Search events", 18, true));
        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setHint("Search words or phrases...");
        page.addView(searchInput);
        searchInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshResults(s.toString());
            }
            public void afterTextChanged(Editable e) {}
        });

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button all = button("View all");
        Button pdf = button("Export PDF");
        actions.addView(all, new LinearLayout.LayoutParams(0, -2, 1));
        actions.addView(pdf, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(actions);
        all.setOnClickListener(v -> {
            searchInput.setText("");
            refreshResults("");
        });
        pdf.setOnClickListener(v -> exportPdf());

        TextView resultsTitle = text("Entries", 18, true);
        resultsTitle.setPadding(0, dp(12), 0, dp(6));
        page.addView(resultsTitle);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(page);
    }

    private void addEvent() {
        String value = eventInput.getText().toString().trim();
        if (value.isEmpty()) {
            Toast.makeText(this, "Please enter an event.", Toast.LENGTH_SHORT).show();
            return;
        }
        db.insert(value);
        eventInput.setText("");
        refreshResults(searchInput.getText().toString());
        Toast.makeText(this, "Event saved.", Toast.LENGTH_SHORT).show();
    }

    private void refreshResults(String query) {
        if (results == null) return;
        visibleRows = db.find(query);
        results.removeAllViews();
        if (visibleRows.isEmpty()) {
            TextView empty = text(query.isEmpty() ? "No events yet." : "No matching events.", 15, false);
            results.addView(empty);
            return;
        }
        for (EventRow row : visibleRows) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            card.setBackgroundColor(0xFFFFFFFF);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.setMargins(0, dp(4), 0, dp(6));
            results.addView(card, cp);

            TextView event = text(row.event, 16, true);
            card.addView(event);
            TextView stamp = text("Added: " + displayDate.format(new Date(row.created)), 12, false);
            stamp.setTextColor(0xFF687581);
            stamp.setPadding(0, dp(6), 0, 0);
            card.addView(stamp);
        }
    }

    private void exportPdf() {
        if (visibleRows.isEmpty()) {
            Toast.makeText(this, "There are no entries to export.", Toast.LENGTH_SHORT).show();
            return;
        }
        pendingPdfTitle = "events_" + fileDate.format(new Date()) + ".pdf";
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_TITLE, pendingPdfTitle);
        startActivityForResult(intent, CREATE_PDF);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CREATE_PDF && resultCode == RESULT_OK && data != null) {
            try {
                writePdf(data.getData(), new ArrayList<>(visibleRows));
                Toast.makeText(this, "PDF saved.", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Could not save PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void writePdf(Uri uri, ArrayList<EventRow> rows) throws Exception {
        PdfDocument pdf = new PdfDocument();
        final int pageWidth = 595, pageHeight = 842;
        final int left = 42, right = 553;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int pageNumber = 1;
        PdfDocument.Page page = newPage(pdf, pageNumber, pageWidth, pageHeight);
        Canvas canvas = page.getCanvas();
        int y = 55;

        paint.setColor(0xFF17212B);
        paint.setTextSize(20);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", 1));
        canvas.drawText("Event Tracker", left, y, paint);
        y += 24;
        paint.setTextSize(10);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", 0));
        canvas.drawText("Exported: " + displayDate.format(new Date()), left, y, paint);
        y += 24;

        String activeSearch = searchInput.getText().toString().trim();
        if (!activeSearch.isEmpty()) {
            paint.setTextSize(11);
            canvas.drawText("Search: " + activeSearch, left, y, paint);
            y += 20;
        }

        paint.setStrokeWidth(1);
        paint.setColor(0xFFB9C2CA);
        canvas.drawLine(left, y, right, y, paint);
        y += 22;

        for (EventRow row : rows) {
            ArrayList<String> lines = wrap(row.event, 86);
            int needed = 18 + lines.size() * 16 + 22;
            if (y + needed > pageHeight - 45) {
                pdf.finishPage(page);
                pageNumber++;
                page = newPage(pdf, pageNumber, pageWidth, pageHeight);
                canvas = page.getCanvas();
                y = 55;
            }
            paint.setColor(0xFF17212B);
            paint.setTextSize(11);
            paint.setTypeface(android.graphics.Typeface.create("sans-serif", 1));
            for (String line : lines) {
                canvas.drawText(line, left, y, paint);
                y += 16;
            }
            paint.setTextSize(9);
            paint.setTypeface(android.graphics.Typeface.create("sans-serif", 0));
            paint.setColor(0xFF687581);
            canvas.drawText(displayDate.format(new Date(row.created)), left, y + 1, paint);
            y += 21;
            paint.setColor(0xFFD5DADF);
            canvas.drawLine(left, y, right, y, paint);
            y += 14;
        }
        pdf.finishPage(page);
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IllegalStateException("Unable to open destination");
            pdf.writeTo(out);
        } finally {
            pdf.close();
        }
    }

    private PdfDocument.Page newPage(PdfDocument pdf, int number, int width, int height) {
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(width, height, number).create();
        return pdf.startPage(info);
    }

    private ArrayList<String> wrap(String value, int maxChars) {
        ArrayList<String> lines = new ArrayList<>();
        String[] words = value.replace("\n", " \n ").split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            if (word.equals("\n")) {
                lines.add(line.toString()); line.setLength(0); continue;
            }
            if (line.length() > 0 && line.length() + word.length() + 1 > maxChars) {
                lines.add(line.toString()); line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        if (lines.isEmpty()) lines.add("");
        return lines;
    }

    private class DBHelper extends SQLiteOpenHelper {
        DBHelper() { super(MainActivity.this, "events.db", null, 1); }
        public void onCreate(SQLiteDatabase database) {
            database.execSQL("CREATE TABLE events (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "event TEXT NOT NULL, created_at INTEGER NOT NULL)");
        }
        public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {}
        void insert(String event) {
            ContentValues values = new ContentValues();
            values.put("event", event);
            values.put("created_at", System.currentTimeMillis());
            getWritableDatabase().insertOrThrow("events", null, values);
        }
        ArrayList<EventRow> find(String query) {
            ArrayList<EventRow> rows = new ArrayList<>();
            String selection = null;
            String[] args = null;
            if (query != null && !query.trim().isEmpty()) {
                selection = "event LIKE ?";
                args = new String[]{"%" + query.trim() + "%"};
            }
            try (Cursor c = getReadableDatabase().query(
                    "events", new String[]{"id", "event", "created_at"},
                    selection, args, null, null, "created_at DESC, id DESC")) {
                while (c.moveToNext()) {
                    rows.add(new EventRow(c.getLong(0), c.getString(1), c.getLong(2)));
                }
            }
            return rows;
        }
    }
}
