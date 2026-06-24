package com.example.audiomfccdemo;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.audiomfccdemo.audio.PcmAudioRecorder;
import com.example.audiomfccdemo.data.AudioSample;
import com.example.audiomfccdemo.data.AudioSampleDbHelper;
import com.example.audiomfccdemo.data.NameUtils;
import com.example.audiomfccdemo.dsp.AudioConfig;
import com.example.audiomfccdemo.metrics.EvaluationResult;
import com.example.audiomfccdemo.metrics.Evaluator;
import com.example.audiomfccdemo.search.AudioFeatureExtractor;
import com.example.audiomfccdemo.search.SearchEngine;
import com.example.audiomfccdemo.search.SearchResult;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int REQ_RECORD_AUDIO = 1001;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private AudioSampleDbHelper db;
    private final PcmAudioRecorder recorder = new PcmAudioRecorder();
    private final AudioFeatureExtractor extractor = new AudioFeatureExtractor();
    private final SearchEngine searchEngine = new SearchEngine();
    private final Evaluator evaluator = new Evaluator();

    private EditText edtName;
    private Button btnAdd;
    private Button btnQuery;
    private Button btnEvaluate;
    private Button btnRefresh;
    private Button btnDeleteAll;
    private TextView tvStatus;
    private TextView tvSamples;
    private TextView tvResults;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new AudioSampleDbHelper(this);
        setContentView(createContentView());
        ensureRecordPermission();
        refreshSampleList();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        if (db != null) db.close();
    }

    private View createContentView() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        scrollView.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        TextView title = text("Audio MFCC + DTW Demo", 22, true);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(title, matchWrap());

        TextView desc = text(
                "Đặt tên mẫu kiểu: message1, message2, facebook1, tinnhan1. " +
                        "Phần chữ trước số cuối được xem là group/nội dung khi đánh giá.",
                14,
                false
        );
        desc.setPadding(0, dp(8), 0, dp(12));
        root.addView(desc, matchWrap());

        edtName = new EditText(this);
        edtName.setHint("Tên bản ghi, ví dụ: message1");
        edtName.setSingleLine(true);
        edtName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        root.addView(edtName, matchWrap());

        btnAdd = button("Ghi & thêm mẫu 3s");
        btnAdd.setOnClickListener(v -> addSampleFlow());
        root.addView(btnAdd, matchWrapWithTop(10));

        btnQuery = button("Query: ghi 3s & tìm kiếm");
        btnQuery.setOnClickListener(v -> queryFlow());
        root.addView(btnQuery, matchWrapWithTop(8));

        btnEvaluate = button("Đánh giá Precision/Recall/F1/MAP@5");
        btnEvaluate.setOnClickListener(v -> evaluateFlow());
        root.addView(btnEvaluate, matchWrapWithTop(8));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        root.addView(row, matchWrapWithTop(8));

        btnRefresh = button("Tải lại DS");
        btnRefresh.setOnClickListener(v -> refreshSampleList());
        row.addView(btnRefresh, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        btnDeleteAll = button("Xóa tất cả");
        btnDeleteAll.setOnClickListener(v -> confirmDeleteAll());
        LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        deleteLp.leftMargin = dp(8);
        row.addView(btnDeleteAll, deleteLp);

        tvStatus = text("Sẵn sàng.", 14, false);
        tvStatus.setPadding(0, dp(12), 0, dp(8));
        root.addView(tvStatus, matchWrap());

        TextView sampleHeader = text("Danh sách mẫu", 18, true);
        sampleHeader.setPadding(0, dp(10), 0, dp(4));
        root.addView(sampleHeader, matchWrap());

        tvSamples = monospace("Chưa có mẫu.", 13);
        root.addView(tvSamples, matchWrap());

        TextView resultHeader = text("Kết quả", 18, true);
        resultHeader.setPadding(0, dp(14), 0, dp(4));
        root.addView(resultHeader, matchWrap());

        tvResults = monospace("Chưa có kết quả.", 13);
        root.addView(tvResults, matchWrap());

        return scrollView;
    }

    private void addSampleFlow() {
        if (!ensureRecordPermission()) return;
        String rawName = edtName.getText().toString();
        final String name;
        try {
            NameUtils.validateName(rawName);
            name = NameUtils.normalizeName(rawName);
        } catch (IllegalArgumentException e) {
            toast(e.getMessage());
            return;
        }

        runBusy("Đang ghi mẫu '" + name + "' trong 3 giây...", () -> {
            short[] pcm = recorder.recordBlocking(AudioConfig.RECORD_DURATION_MS);
            AudioFeatureExtractor.ExtractionResult result = extractor.extract(pcm);
            long id = db.insertOrReplace(name, result.durationMs, result.featureMatrix);
            return "Đã lưu mẫu: " + name +
                    "\nID: " + id +
                    "\nGroup: " + NameUtils.groupFromName(name) +
                    "\nSpeech duration: " + result.durationMs + "ms" +
                    "\nFrames: " + result.featureMatrix.frames +
                    "\nDims/frame: " + result.featureMatrix.dims +
                    "\nPeak trước normalize: " + format(result.peakBeforeNormalize);
        }, true);
    }

    private void queryFlow() {
        if (!ensureRecordPermission()) return;
        if (db.countSamples() == 0) {
            toast("DB chưa có mẫu. Hãy ghi vài mẫu trước.");
            return;
        }

        runBusy("Đang ghi query trong 3 giây...", () -> {
            short[] pcm = recorder.recordBlocking(AudioConfig.RECORD_DURATION_MS);
            AudioFeatureExtractor.ExtractionResult query = extractor.extract(pcm);
            List<AudioSample> samples = db.getAllSamples();
            List<SearchResult> results = searchEngine.search(query.featureMatrix, samples, 5);

            StringBuilder sb = new StringBuilder();
            sb.append("Query speech duration: ").append(query.durationMs).append("ms\n");
            sb.append("Query frames: ").append(query.featureMatrix.frames).append("\n");
            sb.append("Top kết quả DTW, score càng nhỏ càng giống:\n");
            for (int i = 0; i < results.size(); i++) {
                SearchResult r = results.get(i);
                sb.append(i + 1).append(". ")
                        .append(r.sample.name)
                        .append(" | group=").append(r.sample.groupName)
                        .append(" | score=").append(format(r.score))
                        .append("\n");
            }
            if (results.size() >= 2) {
                double best = results.get(0).score;
                double second = results.get(1).score;
                sb.append("\nMargin top1-top2: ").append(format(second - best));
            }
            return sb.toString();
        }, false);
    }

    private void evaluateFlow() {
        runBusy("Đang đánh giá leave-one-out trên toàn bộ mẫu...", () -> {
            List<AudioSample> samples = db.getAllSamples();
            EvaluationResult result = evaluator.evaluate(samples);
            StringBuilder sb = new StringBuilder();
            sb.append("Feature: ").append(AudioConfig.FEATURE_DESCRIPTION).append("\n\n");
            sb.append("Total samples: ").append(result.totalSamples).append("\n");
            sb.append("Evaluated queries: ").append(result.evaluatedQueries).append("\n");
            sb.append("Skipped queries: ").append(result.skippedQueries).append("\n\n");
            sb.append("Precision@5: ").append(format(result.precisionAt5)).append("\n");
            sb.append("Recall@5: ").append(format(result.recallAt5)).append("\n");
            sb.append("F1@5: ").append(format(result.f1At5)).append("\n");
            sb.append("MAP@5: ").append(format(result.mapAt5)).append("\n");
            sb.append("Top1 accuracy: ").append(format(result.top1Accuracy)).append("\n\n");
            sb.append("Chi tiết:\n").append(result.detailText);
            return sb.toString();
        }, false);
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa tất cả mẫu?")
                .setMessage("Hành động này xóa toàn bộ feature đã lưu trong DB local.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> {
                    db.deleteAll();
                    refreshSampleList();
                    tvResults.setText("Đã xóa toàn bộ mẫu.");
                })
                .show();
    }

    private void refreshSampleList() {
        List<AudioSample> samples = db.getAllSamples();
        if (samples.isEmpty()) {
            tvSamples.setText("Chưa có mẫu.\nGợi ý: ghi message1, message2, facebook1, facebook2...");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Tổng: ").append(samples.size()).append(" mẫu\n");
        for (AudioSample sample : samples) {
            sb.append("- ").append(sample.name)
                    .append(" | group=").append(sample.groupName)
                    .append(" | ").append(sample.durationMs).append("ms")
                    .append(" | frames=").append(sample.frames)
                    .append(" | dims=").append(sample.dims)
                    .append("\n");
        }
        tvSamples.setText(sb.toString());
    }

    private void runBusy(String startMessage, BackgroundTask task, boolean refreshListAfterSuccess) {
        setBusy(true);
        tvStatus.setText(startMessage);
        executor.execute(() -> {
            try {
                String result = task.run();
                mainHandler.post(() -> {
                    setBusy(false);
                    tvStatus.setText("Xong.");
                    tvResults.setText(result);
                    if (refreshListAfterSuccess) refreshSampleList();
                });
            } catch (Throwable throwable) {
                mainHandler.post(() -> {
                    setBusy(false);
                    tvStatus.setText("Lỗi.");
                    tvResults.setText("Lỗi: " + throwable.getMessage());
                });
            }
        });
    }

    private boolean ensureRecordPermission() {
        if (android.os.Build.VERSION.SDK_INT < 23) return true;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            toast(granted ? "Đã cấp quyền ghi âm." : "Cần quyền RECORD_AUDIO để ghi âm.");
        }
    }

    private void setBusy(boolean busy) {
        btnAdd.setEnabled(!busy);
        btnQuery.setEnabled(!busy);
        btnEvaluate.setEnabled(!busy);
        btnRefresh.setEnabled(!busy);
        btnDeleteAll.setEnabled(!busy);
        edtName.setEnabled(!busy);
    }

    private TextView text(String value, int sp, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(sp);
        tv.setTextColor(0xFF171225);
        if (bold) tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tv.setLineSpacing(0f, 1.08f);
        return tv;
    }

    private TextView monospace(String value, int sp) {
        TextView tv = text(value, sp, false);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(10), dp(10), dp(10), dp(10));
        tv.setBackgroundColor(0xFFF2F0FA);
        return tv;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        return b;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private LinearLayout.LayoutParams matchWrapWithTop(int topDp) {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(topDp);
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private static String format(double value) {
        return String.format(Locale.US, "%.4f", value);
    }

    private interface BackgroundTask {
        String run() throws Exception;
    }
}
