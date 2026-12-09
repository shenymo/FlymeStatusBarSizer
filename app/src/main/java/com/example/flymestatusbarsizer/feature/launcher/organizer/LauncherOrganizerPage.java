package com.example.flymestatusbarsizer.feature.launcher.organizer;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.RemoteSettingsSync;
import com.example.flymestatusbarsizer.ui.PageViewUtils;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

public final class LauncherOrganizerPage {
    public static String defaultCorePrompt() {
        return I18n.get(R.string.nsl_organizer_default_core_prompt);
    }

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final LinearLayout preview;
    private final TextView status;
    private final TextView desktopStatus;
    private final TextView aiConfigSummary;
    private final TextView aiConfigButton;
    private final EditText customPrompt;
    private final TextView liveOutput;
    private final TextView readStep;
    private final TextView selectStep;
    private final TextView generateStep;
    private final TextView previewStep;
    private final TextView readButton;
    private final TextView generateButton;
    private final TextView applyButton;
    private final Switch reuseExistingFolders;
    private final ProgressBar progress;
    private final List<View> controls = new ArrayList<>();
    private final List<EditText> names = new ArrayList<>();
    private final LauncherOrganizerScopeEditor scopeEditor;
    private LauncherOrganizerScope scope = new LauncherOrganizerScope();
    private JSONObject desktop;
    private JSONArray groups;
    private boolean busy;
    private long startedAt;
    private volatile String phase = "";
    private volatile String liveText = "";
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!busy || activity.isDestroyed()) return;
            status.setText(I18n.get(R.string.nsl_organizer_elapsed_fmt, phase, (SystemClock.elapsedRealtime() - startedAt) / 1000));
            liveOutput.setText(liveText);
            liveOutput.setVisibility(liveText.isEmpty() ? View.GONE : View.VISIBLE);
            status.postDelayed(this, 500);
        }
    };

    public static void bind(MainActivity activity, LinearLayout root) {
        new LauncherOrganizerPage(activity, root);
    }

    private LauncherOrganizerPage(MainActivity activity, LinearLayout root) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("launcher_organizer_ai", Context.MODE_PRIVATE);
        try { scope = new LauncherOrganizerScope(new JSONObject(prefs.getString("scope", ""))); }
        catch (Exception ignored) { scope = new LauncherOrganizerScope(); }

        LinearLayout steps = new LinearLayout(activity);
        steps.setOrientation(LinearLayout.HORIZONTAL);
        steps.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        steps.setPadding(activity.dp(6), activity.dp(4), activity.dp(6), activity.dp(4));
        readStep = step(steps, I18n.get(R.string.nsl_organizer_step_1));
        selectStep = step(steps, I18n.get(R.string.nsl_organizer_step_2));
        generateStep = step(steps, I18n.get(R.string.nsl_organizer_step_3));
        previewStep = step(steps, I18n.get(R.string.nsl_organizer_step_4));
        root.addView(steps, PageViewUtils.matchWrap());

        // 1. 读取桌面
        LinearLayout readSection = column();
        desktopStatus = label(readSection, "", 14);
        readButton = button(readSection, I18n.get(R.string.nsl_organizer_read_btn), this::confirmReadDesktop);
        readButton.setTextSize(16);
        root.addView(activity.buildSectionCard(I18n.get(R.string.nsl_organizer_step1_card_title), I18n.get(R.string.nsl_organizer_step1_card_sub), readSection, true),
                activity.matchWrapWithTop(8));

        // 2. 选择范围
        LinearLayout scopeRoot = column();
        scopeEditor = new LauncherOrganizerScopeEditor(activity, scopeRoot, this::changeScope);
        root.addView(activity.buildSectionCard(I18n.get(R.string.nsl_organizer_step2_card_title), I18n.get(R.string.nsl_organizer_step2_card_sub), scopeRoot, true),
                activity.matchWrapWithTop(8));

        // 3. 生成分类
        LinearLayout generateSection = column();
        aiConfigSummary = label(generateSection, "", 14);

        aiConfigButton = actionButton(I18n.get(R.string.nsl_organizer_config_ai_btn));
        aiConfigButton.setTextSize(13);
        aiConfigButton.setMinHeight(activity.dp(36));
        activity.setTapClickListener(aiConfigButton, v -> activity.openPage(MainActivity.Page.LAUNCHER_ORGANIZER_AI_SETTINGS));
        generateSection.addView(aiConfigButton, activity.matchWrapWithTop(8));
        controls.add(aiConfigButton);

        customPrompt = promptInput(generateSection, I18n.get(R.string.nsl_organizer_custom_prompt_label),
                I18n.get(R.string.nsl_organizer_custom_prompt_hint),
                prefs.getString("prompt", ""), 3, 5);
        customPrompt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                prefs.edit().putString("prompt", s.toString().trim()).apply();
                updateAiConfigSummary();
            }
        });
        controls.add(customPrompt);

        updateAiConfigSummary();
        prefs.registerOnSharedPreferenceChangeListener((sp, k) -> {
            activity.runOnUiThread(this::updateAiConfigSummary);
        });

        reuseExistingFolders = new Switch(activity);
        activity.styleSwitch(reuseExistingFolders);
        reuseExistingFolders.setText(I18n.get(R.string.nsl_organizer_reuse_folders));
        reuseExistingFolders.setTextColor(activity.textColor());
        reuseExistingFolders.setChecked(prefs.getBoolean("reuse_existing_folders", false));
        activity.addSearchItem(reuseExistingFolders, I18n.get(R.string.nsl_organizer_reuse_folders), "");
        generateSection.addView(reuseExistingFolders, activity.matchWrapWithTop(8));
        controls.add(reuseExistingFolders);
        attachReuseFoldersListener();

        generateButton = button(generateSection, I18n.get(R.string.nsl_organizer_generate_btn), this::generate);

        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        generateSection.addView(progress, activity.matchWrapWithTop(8));

        status = label(generateSection, "", 14);
        liveOutput = label(generateSection, "", 13);
        liveOutput.setVisibility(View.GONE);

        root.addView(activity.buildSectionCard(I18n.get(R.string.nsl_organizer_step3_card_title), I18n.get(R.string.nsl_organizer_step3_card_sub), generateSection, true),
                activity.matchWrapWithTop(8));

        // 4. 预览与应用
        LinearLayout previewSection = column();
        preview = column();
        previewSection.addView(preview, PageViewUtils.matchWrap());
        applyButton = button(previewSection, I18n.get(R.string.nsl_organizer_apply_btn), this::confirmApply);
        applyButton.setTextSize(16);
        root.addView(activity.buildSectionCard(I18n.get(R.string.nsl_organizer_step4_card_title), I18n.get(R.string.nsl_organizer_step4_card_sub), previewSection, true),
                activity.matchWrapWithTop(8));

        try {
            String saved = prefs.getString("preview", "");
            if (!saved.isEmpty()) {
                JSONObject data = new JSONObject(saved);
                desktop = data.getJSONObject("desktop");
                LauncherOrganizerScope.requireSnapshot(desktop);
                scope = new LauncherOrganizerScope(data.getJSONObject("scope"));
                groups = data.optJSONArray("groups");
                if (groups != null) {
                    cleanGroups();
                    LauncherOrganizerProvider.validateGroups(selectedApps(), groups);
                    savePreview();
                }
            }
        } catch (Exception ignored) { desktop = null; groups = null; }
        renderPreview();
        updateFlowState();
    }

    private void confirmReadDesktop() {
        if (busy) return;
        if (groups != null) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(I18n.get(R.string.nsl_organizer_reread_btn))
                    .setMessage(I18n.get(R.string.nsl_organizer_reread_confirm_msg))
                    .setPositiveButton(I18n.get(R.string.nsl_common_ok), (dialog, which) -> doReadDesktop())
                    .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                    .show();
        } else {
            doReadDesktop();
        }
    }

    private void doReadDesktop() {
        run(() -> {
            desktop = new JSONObject(command("read", null));
            scope.retainAvailable(desktop);
            groups = null;
            savePreview();
            int appCount = desktop.getJSONArray("apps").length();
            int folderCount = desktop.getJSONArray("folders").length();
            return I18n.get(R.string.nsl_organizer_read_success, appCount, folderCount);
        });
    }

    private void attachReuseFoldersListener() {
        reuseExistingFolders.setOnCheckedChangeListener((buttonView, checked) -> {
            if (groups != null && desktop != null && !busy) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(I18n.get(R.string.nsl_organizer_change_setting_title))
                        .setMessage(I18n.get(R.string.nsl_organizer_reuse_change_msg))
                        .setPositiveButton(I18n.get(R.string.nsl_common_ok), (dialog, which) -> {
                            prefs.edit().putBoolean("reuse_existing_folders", checked).apply();
                            groups = null;
                            try { savePreview(); } catch (Exception error) { status.setText(error.getMessage()); }
                            renderPreview();
                            status.setText(I18n.get(R.string.nsl_organizer_setting_updated_regen));
                        })
                        .setNegativeButton(I18n.get(R.string.nsl_common_cancel), (dialog, which) -> {
                            reuseExistingFolders.setOnCheckedChangeListener(null);
                            reuseExistingFolders.setChecked(!checked);
                            attachReuseFoldersListener();
                        })
                        .setOnCancelListener(dialog -> {
                            reuseExistingFolders.setOnCheckedChangeListener(null);
                            reuseExistingFolders.setChecked(!checked);
                            attachReuseFoldersListener();
                        })
                        .show();
            } else {
                prefs.edit().putBoolean("reuse_existing_folders", checked).apply();
            }
        });
    }

    private void updateAiConfigSummary() {
        String ep = prefs.getString("endpoint", "").trim();
        String mdl = prefs.getString("model", "").trim();
        String pr = customPrompt != null ? customPrompt.getText().toString().trim() : prefs.getString("prompt", "").trim();
        if (ep.isEmpty() || mdl.isEmpty()) {
            aiConfigSummary.setText(I18n.get(R.string.nsl_organizer_ai_not_configured));
            aiConfigSummary.setTextColor(activity.subtextColor());
        } else {
            StringBuilder sb = new StringBuilder(I18n.get(R.string.nsl_organizer_ai_configured_model, mdl));
            if (!pr.isEmpty()) {
                sb.append(I18n.get(R.string.nsl_organizer_ai_has_custom_prompt));
            }
            aiConfigSummary.setText(sb.toString());
            aiConfigSummary.setTextColor(activity.subtextColor());
        }
    }

    private void generate() {
        String address = prefs.getString("endpoint", "").trim();
        String modelName = prefs.getString("model", "").trim();
        String apiKey = prefs.getString("key", "").trim();
        String systemPrompt = prefs.getString("core_prompt", defaultCorePrompt()).trim();
        String instructions = customPrompt != null ? customPrompt.getText().toString().trim() : prefs.getString("prompt", "").trim();
        prefs.edit().putString("prompt", instructions).apply();
        if (desktop == null) { status.setText(I18n.get(R.string.nsl_organizer_err_read_first)); return; }
        if (address.isEmpty() || modelName.isEmpty()) {
            status.setText(I18n.get(R.string.nsl_organizer_err_config_ai_first));
            activity.openPage(MainActivity.Page.LAUNCHER_ORGANIZER_AI_SETTINGS);
            return;
        }
        if (systemPrompt.isEmpty()) {
            status.setText(I18n.get(R.string.nsl_organizer_err_core_prompt_empty));
            activity.openPage(MainActivity.Page.LAUNCHER_ORGANIZER_AI_SETTINGS);
            return;
        }
        final JSONArray selected;
        final boolean allowExistingFolders = reuseExistingFolders.isChecked();
        try {
            selected = requireSelectedApps();
            if (groups != null) { collectNames(); savePreview(); }
        } catch (Exception error) { status.setText(error.getMessage()); return; }
        run(() -> {
            JSONArray generated = classify(selected, desktop, address, modelName, apiKey, systemPrompt,
                    instructions, allowExistingFolders);
            // Publish the parsed result before validation so a malformed AI grouping remains
            // visible for correction instead of looking like no result was generated.
            groups = generated;
            cleanGroups();
            savePreview();
            List<String> unclassified = LauncherOrganizerProvider.validateGroups(selected, groups);
            return I18n.get(R.string.nsl_organizer_generated_summary, groups.length(), unclassified.size());
        });
    }

    private void confirmApply() {
        try {
            if (desktop == null || groups == null) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_generate_first));
            JSONArray selected = requireSelectedApps();
            collectNames();
            if (!validateCategoryNames()) {
                status.setText(I18n.get(R.string.nsl_organizer_err_invalid_names));
                return;
            }
            cleanGroups();
            renderPreview();
            LauncherOrganizerProvider.validateGroups(selected, groups);
            savePreview();
            String plan = new JSONObject().put("hash", desktop.getString("hash")).put("groups", groups)
                    .put("scope", scope.toJson()).toString();
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_apply_confirm_title))
                    .setMessage(I18n.get(R.string.nsl_organizer_apply_confirm_msg, LauncherOrganizerScopeEditor.summary(desktop, scope)))
                    .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                    .setPositiveButton(I18n.get(R.string.nsl_organizer_confirm_apply), (dialog, which) -> run(() -> {
                        JSONObject current = new JSONObject(command("read", null));
                        if (!desktop.getString("hash").equals(current.getString("hash"))) {
                            throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_changed_reclassify));
                        }
                        String result = command("apply", plan);
                        desktop = null;
                        groups = null;
                        savePreview();
                        return result;
                    })).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private String command(String action, String data) throws Exception {
        phase = I18n.get(R.string.nsl_organizer_phase_connecting);
        SharedPreferences remote = RemoteSettingsSync.remotePrefs();
        if (remote == null) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_no_lsposed));
        Bundle payload = new Bundle();
        payload.putString("data", data == null ? "" : data);
        Bundle submitted = activity.getContentResolver().call(LauncherOrganizerProvider.URI, "submit", action, payload);
        if (submitted == null) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_create_op));
        String id = submitted.getString("id");
        if (!remote.edit().putString(LauncherOrganizerProvider.SIGNAL, id).commit()) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_notify_launcher));
        long deadline = SystemClock.elapsedRealtime() + 60_000;
        while (SystemClock.elapsedRealtime() < deadline) {
            Bundle state = activity.getContentResolver().call(LauncherOrganizerProvider.URI, "status", id, null);
            String current = state == null ? "" : state.getString("state", "");
            phase = "running".equals(current)
                    ? I18n.get("read".equals(action) ? R.string.nsl_organizer_phase_reading : R.string.nsl_organizer_phase_saving)
                    : I18n.get(R.string.nsl_organizer_phase_waiting);
            if (id.equals(state == null ? "" : state.getString("id", "")) && "done".equals(current)) {
                String error = state.getString("error", "");
                if (!error.isEmpty()) throw new IllegalStateException(error);
                String result = state.getString("data", "");
                if ("read".equals(action)) LauncherOrganizerScope.requireSnapshot(new JSONObject(result));
                return result;
            }
            Thread.sleep(250);
        }
        activity.getContentResolver().call(LauncherOrganizerProvider.URI, "cancel", id, null);
        throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_launcher_timeout));
    }

    private JSONArray classify(JSONArray apps, JSONObject desktop, String address, String model, String key,
            String systemPrompt, String instructions, boolean allowExistingFolders) throws Exception {
        phase = I18n.get(R.string.nsl_organizer_phase_preparing_apps, apps.length());
        URL url = new URL(address);
        if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getHost().isEmpty() || url.getUserInfo() != null) {
            throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_ai_https_required));
        }
        JSONArray input = new JSONArray();
        Map<String, String> ids = new LinkedHashMap<>();
        for (int i = 0; i < apps.length(); i++) {
            JSONObject app = apps.getJSONObject(i);
            String id = "a" + i;
            ids.put(id, app.getString("id"));
            input.put(new JSONObject().put("id", id).put("name", app.getString("name")).put("package", app.getString("package")));
        }
        JSONArray existingFolders = new JSONArray();
        JSONArray desktopApps = desktop.getJSONArray("apps");
        JSONArray folders = desktop.getJSONArray("folders");
        for (int i = 0; allowExistingFolders && i < folders.length(); i++) {
            JSONObject folder = folders.getJSONObject(i);
            JSONArray members = new JSONArray();
            int folderId = folder.getInt("id");
            for (int j = 0; j < desktopApps.length(); j++) {
                JSONObject app = desktopApps.getJSONObject(j);
                if (app.getInt("folderId") == folderId) {
                    members.put(new JSONObject().put("name", app.getString("name"))
                            .put("package", app.getString("package")));
                }
            }
            existingFolders.put(new JSONObject().put("id", folderId)
                    .put("name", folder.getString("name")).put("apps", members));
        }
        JSONObject inputData = new JSONObject().put("apps", input).put("existingFolders", existingFolders);
        String userContent = (instructions.isEmpty() ? "" : I18n.get(R.string.nsl_organizer_ai_user_instructions, instructions))
                + I18n.get(allowExistingFolders
                        ? R.string.nsl_organizer_ai_user_reuse_folders
                        : R.string.nsl_organizer_ai_user_no_reuse_folders)
                + I18n.get(R.string.nsl_organizer_ai_user_input_header, inputData.toString());
        boolean isResponses = LauncherOrganizerAiSettingsPage.isResponsesApi(address);
        JSONObject request = new JSONObject().put("model", model).put("stream", true);
        if (isResponses) {
            request.put("input", new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(new JSONObject().put("role", "user").put("content", userContent)));
        } else {
            request.put("messages", new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(new JSONObject().put("role", "user").put("content", userContent)));
        }
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            phase = I18n.get(R.string.nsl_organizer_phase_connecting_ai);
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(120_000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "text/event-stream, application/json");
            if (!key.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + key);
            connection.setDoOutput(true);
            byte[] bytes = request.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
            phase = I18n.get(R.string.nsl_organizer_phase_sent_waiting);
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_http, code));
            String text;
            String contentType = connection.getContentType();
            if (contentType != null && contentType.toLowerCase(java.util.Locale.ROOT).contains("text/event-stream")) {
                StringBuilder content = new StringBuilder();
                boolean[] finished = {false};
                long[] lastUpdate = {0};
                long[] lastEvent = {SystemClock.elapsedRealtime()};
                int[] reasoningChars = {0};
                phase = I18n.get(R.string.nsl_organizer_phase_connected_waiting);
                try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                    LauncherOrganizerStream.readEvents(reader, event -> {
                        if (event.trim().isEmpty()) return true;
                        if ("[DONE]".equals(event.trim())) { finished[0] = true; return false; }
                        lastEvent[0] = SystemClock.elapsedRealtime();
                        try {
                            JSONObject data = new JSONObject(event);
                            if (data.has("error")) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_stream_error));
                            JSONArray choices = data.optJSONArray("choices");
                            if (choices != null && choices.length() > 0) {
                                JSONObject choice = choices.getJSONObject(0);
                                JSONObject delta = choice.optJSONObject("delta");
                                if (delta != null) {
                                    Object fragment = delta.opt("content");
                                    if (fragment instanceof String part) content.append(part);
                                    Object reasoning = delta.has("reasoning_content")
                                            ? delta.opt("reasoning_content") : delta.opt("reasoning");
                                    if (reasoning instanceof String part && !part.isEmpty()) {
                                        reasoningChars[0] += part.length();
                                        phase = I18n.get(R.string.nsl_organizer_phase_reasoning, reasoningChars[0]);
                                    } else if (content.length() == 0 && reasoning == null) {
                                        phase = I18n.get(R.string.nsl_organizer_phase_waiting_fields);
                                    }
                                    if (content.length() > 1_048_576) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_too_large));
                                }
                                String reason = choice.isNull("finish_reason") ? "" : choice.optString("finish_reason");
                                if (!reason.isEmpty()) {
                                    checkFinishReason(reason);
                                    finished[0] = true;
                                    return false;
                                }
                            } else {
                                String type = data.optString("type", "");
                                if ("response.output_text.delta".equals(type) || data.has("delta")) {
                                    Object deltaObj = data.opt("delta");
                                    if (deltaObj instanceof String part) {
                                        content.append(part);
                                    } else if (deltaObj instanceof JSONObject dJson) {
                                        Object textPart = dJson.opt("text");
                                        if (textPart instanceof String p) content.append(p);
                                    }
                                    if (content.length() > 1_048_576) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_too_large));
                                } else if ("response.done".equals(type) || "response.completed".equals(type)) {
                                    finished[0] = true;
                                    return false;
                                }
                            }
                            long now = SystemClock.elapsedRealtime();
                            if (content.length() > 0 && now - lastUpdate[0] >= 250) {
                                updateGenerationProgress(content, ids);
                                lastUpdate[0] = now;
                            }
                            if (now - lastEvent[0] > 120_000) {
                                throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_stalled));
                            }
                            if (now - startedAt > 600_000) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_10min));
                            return true;
                        } catch (org.json.JSONException error) {
                            throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_ai_stream_format), error);
                        }
                    });
                }
                if (!finished[0]) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_premature_end));
                updateGenerationProgress(content, ids);
                text = content.toString().trim();
            } else {
                phase = I18n.get(R.string.nsl_organizer_phase_generating_full);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                try (InputStream inputStream = connection.getInputStream()) {
                    byte[] chunk = new byte[8192];
                    int count;
                    while ((count = inputStream.read(chunk)) != -1) {
                        if (buffer.size() + count > 1_048_576) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_too_large));
                        buffer.write(chunk, 0, count);
                        phase = I18n.get(R.string.nsl_organizer_phase_receiving_bytes, buffer.size());
                    }
                }
                JSONObject jsonResp = new JSONObject(buffer.toString(StandardCharsets.UTF_8.name()));
                if (jsonResp.has("choices")) {
                    JSONObject choice = jsonResp.getJSONArray("choices").getJSONObject(0);
                    checkFinishReason(choice.optString("finish_reason"));
                    text = choice.getJSONObject("message").getString("content").trim();
                } else if (jsonResp.has("output_text")) {
                    text = jsonResp.getString("output_text").trim();
                } else if (jsonResp.has("output")) {
                    JSONArray output = jsonResp.getJSONArray("output");
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < output.length(); i++) {
                        JSONObject item = output.getJSONObject(i);
                        if (item.has("content")) {
                            JSONArray contentArr = item.optJSONArray("content");
                            if (contentArr != null) {
                                for (int j = 0; j < contentArr.length(); j++) {
                                    JSONObject c = contentArr.getJSONObject(j);
                                    if (c.has("text")) sb.append(c.getString("text"));
                                }
                            }
                        }
                    }
                    text = sb.toString().trim();
                } else {
                    throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_unknown_format));
                }
            }
            phase = I18n.get(R.string.nsl_organizer_phase_validating);
            if (text.startsWith("```")) {
                int newline = text.indexOf('\n');
                if (newline < 0 || !text.endsWith("```")) throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_ai_incomplete_format));
                text = text.substring(newline + 1, text.length() - 3).trim();
            }
            JSONArray groups = new JSONObject(text).getJSONArray("groups");
            Set<Integer> folderIds = new HashSet<>();
            JSONArray folderInfo = desktop.getJSONArray("folders");
            for (int i = 0; i < folderInfo.length(); i++) folderIds.add(folderInfo.getJSONObject(i).getInt("id"));
            for (int i = 0; i < groups.length(); i++) {
                JSONObject group = groups.getJSONObject(i);
                group.remove("folderType");
                if (group.has("folderId")) {
                    if (!allowExistingFolders) group.remove("folderId");
                    else {
                        int folderId = group.optInt("folderId", -1);
                        if (!folderIds.contains(folderId)) throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_ai_invalid_folder));
                        group.put("folderId", folderId);
                    }
                }
                JSONArray members = group.getJSONArray("apps");
                for (int j = 0; j < members.length(); j++) {
                    members.put(j, ids.getOrDefault(members.getString(j), ""));
                }
            }
            return groups;
        } finally { connection.disconnect(); }
    }

    private void run(Callable<String> work) {
        if (busy) return;
        busy = true;
        scopeEditor.setBusy(true);
        for (View control : controls) { control.setEnabled(false); control.setAlpha(0.5f); }
        phase = I18n.get(R.string.nsl_organizer_phase_preparing);
        liveText = "";
        startedAt = SystemClock.elapsedRealtime();
        progress.setVisibility(View.VISIBLE);
        tick.run();
        new Thread(() -> {
            String message;
            try { message = work.call(); }
            catch (Exception error) {
                message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
                String secret = prefs.getString("key", "");
                if (!secret.isEmpty()) message = message.replace(secret, "••••");
            }
            String result = message;
            activity.runOnUiThread(() -> {
                if (activity.isDestroyed()) return;
                busy = false;
                scopeEditor.setBusy(false);
                status.removeCallbacks(tick);
                progress.setVisibility(View.GONE);
                for (View control : controls) { control.setEnabled(true); control.setAlpha(1f); }
                status.setText(I18n.get(R.string.nsl_organizer_done_elapsed, result, (SystemClock.elapsedRealtime() - startedAt) / 1000));
                liveOutput.setText(liveText);
                liveOutput.setVisibility(groups == null && !liveText.isEmpty() ? View.VISIBLE : View.GONE);
                renderPreview();
                updateFlowState();
            });
        }, "FlymeOrganizer").start();
    }

    private static void checkFinishReason(String reason) {
        if ("length".equals(reason)) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_truncated));
        if ("content_filter".equals(reason)) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_ai_filtered));
    }

    private void updateGenerationProgress(CharSequence content, Map<String, String> ids) {
        StringBuilder summary = new StringBuilder();
        Set<String> assigned = new HashSet<>();
        int count = 0;
        for (String object : LauncherOrganizerStream.completedGroups(content)) {
            try {
                JSONObject group = new JSONObject(object);
                JSONArray members = group.getJSONArray("apps");
                String name = group.getString("name");
                int size = 0;
                for (int i = 0; i < members.length(); i++) {
                    String id = members.getString(i);
                    if (ids.containsKey(id) && assigned.add(id)) size++;
                }
                if (summary.length() > 0) summary.append('\n');
                summary.append(I18n.get(R.string.nsl_organizer_live_group_item, name, size));
                count++;
            } catch (org.json.JSONException ignored) { }
        }
        phase = I18n.get(R.string.nsl_organizer_phase_streaming_chars, content.length());
        if (count > 0) phase += I18n.get(R.string.nsl_organizer_phase_streaming_progress, count, assigned.size(), ids.size());
        liveText = summary.toString();
    }


    private void renderPreview() {
        scopeEditor.render(desktop, scope);
        preview.removeAllViews();
        names.clear();
        if (desktop == null || groups == null) {
            TextView emptyHint = text(I18n.get(desktop == null
                    ? R.string.nsl_organizer_preview_empty_no_desktop
                    : R.string.nsl_organizer_preview_empty_no_groups), 14);
            emptyHint.setTextColor(activity.subtextColor());
            preview.addView(emptyHint, activity.matchWrapWithTop(8));
            updateFlowState();
            return;
        }
        try {
            Map<String, String> labels = new LinkedHashMap<>();
            Set<String> assigned = new HashSet<>();
            JSONArray apps = selectedApps();
            for (int i = 0; i < apps.length(); i++) labels.put(apps.getJSONObject(i).getString("id"), apps.getJSONObject(i).getString("name"));
            label(preview, I18n.get(R.string.nsl_organizer_preview_summary, groups.length(), apps.length()), 14);
            for (int i = 0; i < groups.length(); i++) {
                JSONObject group = groups.getJSONObject(i);
                LinearLayout groupView = activity.card(activity.surfaceSoftColor(), 12);
                preview.addView(groupView, activity.matchWrapWithTop(12));
                LinearLayout header = new LinearLayout(activity);
                header.setGravity(android.view.Gravity.CENTER_VERTICAL);
                EditText name = new EditText(activity);
                name.setSingleLine(true);
                name.setTextColor(activity.textColor());
                name.setText(group.getString("name"));
                name.setTextSize(15);
                name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                name.setHint(I18n.get(R.string.nsl_organizer_group_name_hint));
                name.setHintTextColor(activity.subtextColor());
                name.setBackground(activity.roundRect(activity.surfaceStrongColor(), 8));
                name.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
                names.add(name);
                LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                nameLp.rightMargin = activity.dp(8);
                header.addView(name, nameLp);
                name.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                    @Override public void afterTextChanged(Editable text) {
                        boolean valid = validateCategoryNames();
                        if (valid) {
                            try {
                                collectNames();
                                savePreview();
                            } catch (Exception ignored) {}
                        }
                    }
                });
                int groupIndex = i;
                TextView delete = actionButton(I18n.get(R.string.nsl_organizer_delete_group));
                activity.setTapClickListener(delete, view -> deleteGroup(groupIndex));
                header.addView(delete, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                groupView.addView(header, PageViewUtils.matchWrap());
                JSONArray members = group.getJSONArray("apps");
                int requested = group.optInt("folderType", -1);
                int type = LauncherOrganizerLayout.folderType(requested, members.length(),
                        desktop.getInt("columns"), desktop.getInt("rows"));
                int targetFolder = group.optInt("folderId", -1);
                TextView folderType = actionButton(targetFolder >= 0 ? I18n.get(R.string.nsl_organizer_existing_folder_keep)
                        : members.length() == 1 ? I18n.get(R.string.nsl_organizer_single_app_desktop)
                                : I18n.get(requested == -1
                                        ? R.string.nsl_organizer_folder_type_auto_btn
                                        : R.string.nsl_organizer_folder_type_manual_btn,
                                        members.length(), LauncherOrganizerLayout.folderTypeName(type)));
                folderType.setEnabled(members.length() > 1 && targetFolder < 0);
                activity.setTapClickListener(folderType, view -> selectFolderType(groupIndex));
                groupView.addView(folderType, activity.matchWrapWithTop(4));
                String targetName = existingFolderName(targetFolder);
                TextView destination = actionButton(targetFolder < 0
                        ? I18n.get(members.length() == 1 ? R.string.nsl_organizer_dest_desktop : R.string.nsl_organizer_dest_new_folder)
                        : I18n.get(R.string.nsl_organizer_dest_existing_folder, targetName));
                activity.setTapClickListener(destination, view -> selectDestination(groupIndex));
                groupView.addView(destination, activity.matchWrapWithTop(4));
                for (int j = 0; j < members.length(); j++) {
                    assigned.add(members.getString(j));
                    int memberIndex = j;
                    LinearLayout row = new LinearLayout(activity);
                    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    TextView app = new TextView(activity);
                    app.setText(labels.get(members.getString(j)));
                    app.setTextSize(15);
                    app.setTextColor(activity.textColor());
                    row.addView(app, new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    TextView adjust = actionButton(I18n.get(R.string.nsl_organizer_adjust));
                    activity.setTapClickListener(adjust, view -> {
                        String moveUpText = I18n.get(R.string.nsl_common_move_up);
                        List<String> choices = new ArrayList<>();
                        choices.add(I18n.get(R.string.nsl_organizer_move_to_group));
                        if (memberIndex > 0) choices.add(moveUpText);
                        if (memberIndex + 1 < members.length()) choices.add(I18n.get(R.string.nsl_common_move_down));
                        new MaterialAlertDialogBuilder(activity).setTitle(app.getText())
                                .setItems(choices.toArray(new String[0]), (dialog, which) -> {
                                    if (which == 0) moveApp(groupIndex, memberIndex);
                                    else reorder(groupIndex, memberIndex, moveUpText.equals(choices.get(which)) ? -1 : 1);
                                }).show();
                    });
                    activity.setTapClickListener(app, view -> moveApp(groupIndex, memberIndex));
                    row.addView(adjust);
                    groupView.addView(row, activity.matchWrapWithTop(4));
                }
            }
            int unclassifiedCount = 0;
            for (String id : labels.keySet()) if (!assigned.contains(id)) unclassifiedCount++;
            label(preview, I18n.get(R.string.nsl_organizer_unclassified_header, unclassifiedCount), 16);
            for (int i = 0; i < apps.length(); i++) {
                JSONObject app = apps.getJSONObject(i);
                if (assigned.contains(app.getString("id"))) continue;
                int appIndex = i;
                LinearLayout row = new LinearLayout(activity);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                TextView name = new TextView(activity);
                name.setText(app.getString("name"));
                name.setTextSize(15);
                name.setTextColor(activity.textColor());
                activity.setTapClickListener(name, view -> moveApp(-1, appIndex));
                row.addView(name, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                if (app.getInt("folderId") < 0 && desktop.getJSONArray("folders").length() > 0) {
                    TextView addToFolder = actionButton(I18n.get(R.string.nsl_organizer_add_to_existing_folder));
                    activity.setTapClickListener(addToFolder, view -> addUnclassifiedToExistingFolder(appIndex));
                    row.addView(addToFolder);
                }
                TextView move = actionButton(I18n.get(R.string.nsl_organizer_move));
                activity.setTapClickListener(move, view -> moveApp(-1, appIndex));
                row.addView(move);
                preview.addView(row, activity.matchWrapWithTop(4));
            }
            validateCategoryNames();
        } catch (Exception error) { status.setText(error.getMessage()); }
        updateFlowState();
    }

    private boolean validateCategoryNames() {
        boolean allValid = true;
        Map<String, Integer> counts = new HashMap<>();
        for (EditText nameInput : names) {
            String str = nameInput.getText().toString().trim();
            if (!str.isEmpty()) {
                counts.put(str, counts.getOrDefault(str, 0) + 1);
            }
        }
        for (EditText nameInput : names) {
            String str = nameInput.getText().toString().trim();
            if (str.isEmpty()) {
                nameInput.setError(I18n.get(R.string.nsl_organizer_err_name_empty));
                allValid = false;
            } else if (str.length() > 30) {
                nameInput.setError(I18n.get(R.string.nsl_organizer_err_name_long));
                allValid = false;
            } else if (counts.getOrDefault(str, 0) > 1) {
                nameInput.setError(I18n.get(R.string.nsl_organizer_err_name_dup));
                allValid = false;
            } else {
                nameInput.setError(null);
            }
        }
        return allValid;
    }

    private TextView step(LinearLayout parent, String title) {
        TextView view = new TextView(activity);
        view.setText(title);
        view.setTextSize(12);
        view.setGravity(android.view.Gravity.CENTER);
        view.setPadding(activity.dp(2), activity.dp(8), activity.dp(2), activity.dp(8));
        parent.addView(view, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return view;
    }

    private void updateFlowState() {
        boolean hasDesktop = desktop != null;
        boolean hasGroups = groups != null;
        readButton.setEnabled(!busy);
        readButton.setAlpha(busy ? 0.45f : 1f);
        readButton.setText(I18n.get(hasDesktop ? R.string.nsl_organizer_reread_btn : R.string.nsl_organizer_read_btn));

        desktopStatus.setText(hasDesktop
                ? I18n.get(R.string.nsl_organizer_desktop_status_loaded, desktop.optJSONArray("apps").length(), desktop.optJSONArray("folders").length())
                : I18n.get(R.string.nsl_organizer_desktop_status_empty));
        desktopStatus.setTextColor(hasDesktop ? activity.textColor() : activity.subtextColor());

        generateButton.setEnabled(hasDesktop && !busy);
        generateButton.setAlpha(hasDesktop && !busy ? 1f : 0.45f);

        boolean canApply = hasDesktop && hasGroups && !busy && validateCategoryNames();
        applyButton.setEnabled(canApply);
        applyButton.setAlpha(canApply ? 1f : 0.45f);

        int primary = activity.primaryColor();
        int subtext = activity.subtextColor();
        readStep.setTextColor(primary);
        selectStep.setTextColor(hasDesktop ? primary : subtext);
        generateStep.setTextColor(hasDesktop ? primary : subtext);
        previewStep.setTextColor(hasGroups ? primary : subtext);

        readStep.setTypeface(null, !hasDesktop ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        selectStep.setTypeface(null, hasDesktop && !hasGroups
                ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        generateStep.setTypeface(null, hasDesktop && !hasGroups
                ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        previewStep.setTypeface(null, hasGroups ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void collectNames() throws Exception {
        for (int i = 0; i < names.size(); i++) groups.getJSONObject(i).put("name", names.get(i).getText().toString().trim());
    }

    private void cleanGroups() throws Exception {
        Set<String> remaining = new HashSet<>();
        JSONArray apps = selectedApps();
        for (int i = 0; i < apps.length(); i++) remaining.add(apps.getJSONObject(i).getString("id"));
        for (int i = 0; i < groups.length();) {
            JSONArray members = groups.getJSONObject(i).getJSONArray("apps");
            for (int j = 0; j < members.length();) {
                if (remaining.remove(members.getString(j))) j++;
                else members.remove(j);
            }
            if (members.length() == 0) groups.remove(i);
            else i++;
        }
    }

    private void selectFolderType(int groupIndex) {
        if (busy) return;
        try {
            collectNames();
            JSONObject group = groups.getJSONObject(groupIndex);
            List<String> choices = new ArrayList<>();
            List<Integer> types = new ArrayList<>();
            int autoType = LauncherOrganizerLayout.folderType(-1, group.getJSONArray("apps").length(),
                    desktop.getInt("columns"), desktop.getInt("rows"));
            choices.add(I18n.get(R.string.nsl_organizer_folder_type_auto_choice, LauncherOrganizerLayout.folderTypeName(autoType)));
            types.add(-1);
            for (int type = 0; type < LauncherOrganizerLayout.FOLDER_TYPE_RES.length; type++) {
                int[] span = LauncherOrganizerLayout.folderSpan(type);
                if (span[0] > desktop.optInt("columns", Integer.MAX_VALUE)
                        || span[1] > desktop.optInt("rows", Integer.MAX_VALUE)) continue;
                choices.add(LauncherOrganizerLayout.folderTypeName(type));
                types.add(type);
            }
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_choose_folder_type))
                    .setSingleChoiceItems(choices.toArray(new String[0]), types.indexOf(group.optInt("folderType", -1)), (dialog, which) -> {
                        try {
                            group.put("folderType", types.get(which));
                            savePreview();
                            renderPreview();
                            dialog.dismiss();
                        } catch (Exception error) { status.setText(error.getMessage()); }
                    }).setNegativeButton(I18n.get(R.string.nsl_common_cancel), null).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private void selectDestination(int groupIndex) {
        if (busy) return;
        try {
            collectNames();
            List<Integer> ids = new ArrayList<>();
            List<String> choices = new ArrayList<>();
            JSONObject group = groups.getJSONObject(groupIndex);
            if (group.getJSONArray("apps").length() == 1) {
                ids.add(-1);
                choices.add(I18n.get(R.string.nsl_organizer_dest_option_desktop));
            } else {
                ids.add(-1);
                choices.add(I18n.get(R.string.nsl_organizer_dest_option_new));
            }
            JSONArray folders = desktop.getJSONArray("folders");
            for (int i = 0; i < folders.length(); i++) {
                JSONObject folder = folders.getJSONObject(i);
                ids.add(folder.getInt("id"));
                choices.add(I18n.get(R.string.nsl_organizer_dest_option_existing, folder.getString("name")));
            }
            int selected = ids.indexOf(group.optInt("folderId", -1));
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_choose_dest))
                    .setSingleChoiceItems(choices.toArray(new String[0]), selected, (dialog, which) -> {
                        try {
                            int folderId = ids.get(which);
                            if (folderId < 0) group.remove("folderId");
                            else group.put("folderId", folderId);
                            savePreview();
                            renderPreview();
                            dialog.dismiss();
                        } catch (Exception error) { status.setText(error.getMessage()); }
                    }).setNegativeButton(I18n.get(R.string.nsl_common_cancel), null).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private String existingFolderName(int folderId) throws Exception {
        if (folderId < 0) return "";
        JSONArray folders = desktop.getJSONArray("folders");
        for (int i = 0; i < folders.length(); i++) {
            JSONObject folder = folders.getJSONObject(i);
            if (folder.getInt("id") == folderId) return folder.getString("name");
        }
        return I18n.get(R.string.nsl_organizer_unknown_folder);
    }

    private void addUnclassifiedToExistingFolder(int appIndex) {
        if (busy) return;
        try {
            JSONArray folders = desktop.getJSONArray("folders");
            String[] choices = new String[folders.length()];
            for (int i = 0; i < folders.length(); i++) {
                choices[i] = folders.getJSONObject(i).getString("name");
            }
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_add_to_existing_folder))
                    .setItems(choices, (dialog, which) -> {
                        try {
                            JSONArray apps = selectedApps();
                            String appId = apps.getJSONObject(appIndex).getString("id");
                            int folderId = folders.getJSONObject(which).getInt("id");
                            JSONObject target = null;
                            for (int i = 0; i < groups.length(); i++) {
                                JSONObject group = groups.getJSONObject(i);
                                if (group.optInt("folderId", -1) == folderId) {
                                    target = group;
                                    break;
                                }
                            }
                            if (target == null) {
                                String baseName = I18n.get(R.string.nsl_organizer_put_into_folder_name, choices[which]);
                                String name = baseName;
                                int suffix = 2;
                                while (containsGroupName(name)) name = baseName + " " + suffix++;
                                target = new JSONObject().put("name", name).put("folderId", folderId)
                                        .put("apps", new JSONArray());
                                groups.put(target);
                            }
                            target.getJSONArray("apps").put(appId);
                            savePreview();
                            renderPreview();
                        } catch (Exception error) { status.setText(error.getMessage()); }
                    }).setNegativeButton(I18n.get(R.string.nsl_common_cancel), null).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private boolean containsGroupName(String name) throws Exception {
        for (int i = 0; i < groups.length(); i++) {
            if (name.equals(groups.getJSONObject(i).getString("name"))) return true;
        }
        return false;
    }

    private void moveApp(int source, int member) {
        if (busy) return;
        try {
            collectNames();
            String[] choices = new String[groups.length() + 1];
            for (int i = 0; i < groups.length(); i++) choices[i] = groups.getJSONObject(i).getString("name");
            choices[groups.length()] = I18n.get(R.string.nsl_organizer_unclassified_choice);
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_move_to_group)).setItems(choices, (dialog, target) -> {
                if (source == target || (source < 0 && target == groups.length())) return;
                try {
                    JSONArray from = source < 0 ? null : groups.getJSONObject(source).getJSONArray("apps");
                    String id = from == null ? selectedApps().getJSONObject(member).getString("id") : from.getString(member);
                    if (target < groups.length()) groups.getJSONObject(target).getJSONArray("apps").put(id);
                    if (from != null) {
                        from.remove(member);
                        if (from.length() == 0) groups.remove(source);
                    }
                    savePreview();
                    renderPreview();
                } catch (Exception error) { status.setText(error.getMessage()); }
            }).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private void reorder(int groupIndex, int member, int direction) {
        try {
            collectNames();
            JSONArray members = groups.getJSONObject(groupIndex).getJSONArray("apps");
            int target = member + direction;
            if (target < 0 || target >= members.length()) return;
            Object current = members.get(member);
            members.put(member, members.get(target));
            members.put(target, current);
            savePreview();
            renderPreview();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private void deleteGroup(int source) {
        if (busy) return;
        try {
            collectNames();
            String[] choices = new String[groups.length()];
            int[] indexes = new int[choices.length];
            int cursor = 0;
            for (int i = 0; i < groups.length(); i++) {
                if (i == source) continue;
                choices[cursor] = groups.getJSONObject(i).getString("name");
                indexes[cursor++] = i;
            }
            choices[cursor] = I18n.get(R.string.nsl_organizer_unclassified_choice);
            indexes[cursor] = -1;
            new MaterialAlertDialogBuilder(activity).setTitle(I18n.get(R.string.nsl_organizer_delete_group_title))
                    .setItems(choices, (dialog, which) -> {
                        try {
                            JSONArray removed = groups.getJSONObject(source).getJSONArray("apps");
                            if (indexes[which] >= 0) {
                                JSONArray target = groups.getJSONObject(indexes[which]).getJSONArray("apps");
                                for (int i = 0; i < removed.length(); i++) target.put(removed.getString(i));
                            }
                            groups.remove(source);
                            savePreview();
                            renderPreview();
                        } catch (Exception error) { status.setText(error.getMessage()); }
                    }).show();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private TextView actionButton(String title) {
        TextView button = activity.filledButton(title, activity.surfaceStrongColor(), activity.primaryColor());
        if (button instanceof MaterialButton mb) {
            mb.setStrokeColor(ColorStateList.valueOf(activity.strokeColor()));
            mb.setStrokeWidth(activity.dp(1));
            mb.setCornerRadius(activity.dp(10));
        }
        button.setTextSize(12);
        button.setMinHeight(activity.dp(34));
        button.setPadding(activity.dp(10), 0, activity.dp(10), 0);
        return button;
    }

    private void savePreview() throws Exception {
        prefs.edit().putString("preview", desktop == null ? "" : new JSONObject().put("desktop", desktop)
                .put("groups", groups == null ? JSONObject.NULL : groups).put("scope", scope.toJson()).toString())
                .putString("scope", scope.toJson().toString()).apply();
    }

    private JSONArray selectedApps() throws Exception { return scope.selectedApps(desktop); }

    private JSONArray requireSelectedApps() throws Exception {
        JSONArray apps = selectedApps();
        if (apps.length() == 0) throw new IllegalStateException(I18n.get(R.string.nsl_organizer_err_no_selected_apps));
        return apps;
    }

    private void changeScope(LauncherOrganizerScope next) {
        if (busy || desktop == null) return;
        try {
            if (scope.toJson().toString().equals(next.toJson().toString())) return;
            if (groups != null) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(I18n.get(R.string.nsl_organizer_change_scope_title))
                        .setMessage(I18n.get(R.string.nsl_organizer_change_scope_msg))
                        .setPositiveButton(I18n.get(R.string.nsl_common_ok), (dialog, which) -> {
                            scope = next;
                            groups = null;
                            liveText = "";
                            liveOutput.setVisibility(View.GONE);
                            try { savePreview(); } catch (Exception error) { status.setText(error.getMessage()); }
                            status.setText(I18n.get(R.string.nsl_organizer_scope_updated_regen));
                            renderPreview();
                        })
                        .setNegativeButton(I18n.get(R.string.nsl_common_cancel), (dialog, which) -> {
                            scopeEditor.render(desktop, scope);
                        })
                        .setOnCancelListener(dialog -> scopeEditor.render(desktop, scope))
                        .show();
                return;
            }
            scope = next;
            groups = null;
            liveText = "";
            liveOutput.setVisibility(View.GONE);
            savePreview();
            status.setText(I18n.get(R.string.nsl_organizer_scope_updated_gen));
            renderPreview();
        } catch (Exception error) { status.setText(error.getMessage()); }
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(String text, int size) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(activity.textColor());
        return view;
    }

    private TextView label(LinearLayout root, String text, int size) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(activity.textColor());
        root.addView(view, activity.matchWrapWithTop(8));
        return view;
    }

    private EditText input(LinearLayout root, String title, String hint, String value, boolean password) {
        label(root, title, 14);
        EditText edit = new EditText(activity);
        edit.setTextColor(activity.textColor());
        edit.setHintTextColor(activity.subtextColor());
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | (password ? InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_TEXT_VARIATION_URI));
        edit.setHint(hint);
        edit.setText(value);
        edit.setSaveEnabled(false);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        root.addView(edit, PageViewUtils.matchWrap());
        return edit;
    }

    private EditText promptInput(LinearLayout root, String title, String hint, String value, int minLines, int maxLines) {
        EditText edit = input(root, title, hint, value, false);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        edit.setSingleLine(false);
        edit.setMinLines(minLines);
        edit.setMaxLines(maxLines);
        edit.setTextSize(14);
        edit.setLineSpacing(activity.dp(3), 1f);
        edit.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        edit.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
        edit.setBackground(activity.roundRect(activity.surfaceSoftColor(), 10));
        edit.setVerticalScrollBarEnabled(true);
        float[] lastY = {0f};
        edit.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    lastY[0] = event.getY();
                    view.getParent().requestDisallowInterceptTouchEvent(
                            view.canScrollVertically(-1) || view.canScrollVertically(1));
                }
                case MotionEvent.ACTION_MOVE -> {
                    float delta = lastY[0] - event.getY();
                    if (delta != 0f) {
                        view.getParent().requestDisallowInterceptTouchEvent(
                                view.canScrollVertically(delta > 0f ? 1 : -1));
                    }
                    lastY[0] = event.getY();
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false; // Keep native cursor placement, selection and text scrolling.
        });
        return edit;
    }

    private TextView button(LinearLayout root, String title, Runnable action) {
        TextView button = activity.filledButton(title, activity.primaryColor(), Color.WHITE);
        activity.setTapClickListener(button, view -> action.run());
        activity.addSearchItem(button, title, "");
        root.addView(button, activity.matchWrapWithTop(8));
        controls.add(button);
        return button;
    }
}
