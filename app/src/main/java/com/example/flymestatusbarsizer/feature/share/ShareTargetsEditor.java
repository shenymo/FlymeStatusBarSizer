package com.example.flymestatusbarsizer.feature.share;

import android.content.Context;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.ui.ResolverTargetsUiApi;
import com.example.flymestatusbarsizer.ui.TargetsEditorDialog;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

public final class ShareTargetsEditor {
    private static TargetsEditorDialog.Config buildConfig() {
        return new TargetsEditorDialog.Config(
                I18n.get(R.string.nsl_share_title),
                I18n.get(R.string.nsl_share_type_desc_prefix),
                I18n.get(R.string.nsl_share_search_hint),
                I18n.get(R.string.nsl_share_search_desc),
                I18n.get(R.string.nsl_share_scanning),
                I18n.get(R.string.nsl_share_loading),
                I18n.get(R.string.nsl_share_scan_error),
                I18n.get(R.string.nsl_share_no_targets),
                I18n.get(R.string.nsl_share_save_toast),
                I18n.get(R.string.nsl_share_exit_title),
                I18n.get(R.string.nsl_share_more_title),
                I18n.get(R.string.nsl_share_reorder_note),
                I18n.get(R.string.nsl_share_help_title),
                I18n.get(R.string.nsl_share_help_msg),
                I18n.get(R.string.nsl_share_entry_fallback),
                "share-target",
                I18n.get(R.string.nsl_share_search_hint),
                I18n.get(R.string.nsl_share_app_switch_suffix)
        );
    }

    private final MainActivity activity;
    private final Executor scanner;
    private final BiFunction<Context, ShareContentType, ShareTargetCatalog.Snapshot> catalog;
    private ShareTargetCatalog.Session scanSession;

    public ShareTargetsEditor(MainActivity activity) {
        this.activity = activity;
        this.scanner = command -> new Thread(command, "share-target-scan").start();
        this.catalog = null;
    }

    ShareTargetsEditor(MainActivity activity, Executor scanner,
            Function<Context, List<ShareTargetCatalog.Target>> catalog) {
        this(activity, scanner, (context, type) -> catalog.apply(context));
    }

    ShareTargetsEditor(MainActivity activity, Executor scanner,
            BiFunction<Context, ShareContentType, List<ShareTargetCatalog.Target>> catalog) {
        this.activity = activity;
        this.scanner = scanner;
        this.catalog = (context, type) -> new ShareTargetCatalog.Snapshot(catalog.apply(context, type), true);
    }

    public void show() {
        TargetsEditorDialog.Config config = buildConfig();
        new TargetsEditorDialog(activity, scanner, new TargetsEditorDialog.DataSource() {
            @Override
            public List<ResolverTargetsUiApi.ContentType> getContentTypes(Context context) {
                List<ResolverTargetsUiApi.ContentType> result = new ArrayList<>();
                for (ShareContentType type : ShareContentType.values()) {
                    boolean isDefault = type == ShareContentType.DEFAULT;
                    String label = type.getLabel();
                    result.add(new ResolverTargetsUiApi.ContentType(
                            type.name(), label, isDefault ? I18n.get(R.string.nsl_common_default) : label, isDefault));
                }
                return result;
            }

            @Override
            public void onResetScanSession() {
                scanSession = null;
            }

            @Override
            public ResolverTargetsUiApi.CatalogSnapshot loadTargets(
                    Context context, ResolverTargetsUiApi.ContentType type, BooleanSupplier cancelled) {
                return loadTargets(context, type, cancelled, null);
            }

            @Override
            public ResolverTargetsUiApi.CatalogSnapshot loadTargets(
                    Context context,
                    ResolverTargetsUiApi.ContentType type,
                    BooleanSupplier cancelled,
                    Consumer<ResolverTargetsUiApi.ScanProgress> progress) {
                ShareContentType shareType = ShareContentType.valueOf(type.id);
                if (catalog != null) {
                    if (cancelled != null && cancelled.getAsBoolean()) {
                        throw new CancellationException();
                    }
                    reportProgress(progress, config.loadingStatus, 0, -1);
                    ShareTargetCatalog.Snapshot found = catalog.apply(context, shareType);
                    if (cancelled != null && cancelled.getAsBoolean()) {
                        throw new CancellationException();
                    }
                    return toUiSnapshot(found);
                }
                if (scanSession == null) {
                    scanSession = new ShareTargetCatalog.Session();
                }
                ShareTargetCatalog.Snapshot found = scanSession.load(
                        context,
                        shareType,
                        isReadManifestEntriesEnabled(context),
                        cancelled,
                        (current, total, phase) -> reportProgress(progress, phase, current, total));
                return toUiSnapshot(found);
            }

            @Override
            public boolean isReadManifestEntriesEnabled(Context context) {
                return SettingsStore.readBoolean(SettingsStore.prefs(context),
                        SettingsStore.KEY_SHARE_READ_MANIFEST_ENTRIES,
                        SettingsStore.DEFAULT_SHARE_READ_MANIFEST_ENTRIES);
            }

            @Override
            public void setReadManifestEntriesEnabled(Context context, boolean enabled) {
                activity.putBooleanSetting(SettingsStore.KEY_SHARE_READ_MANIFEST_ENTRIES, enabled);
            }

            @Override
            public ResolverTargetsUiApi.SavedState loadState(Context context) {
                ShareTargetRules defaults = ShareTargetRules.parse(
                        SettingsStore.readString(activity.prefs(), SettingsStore.KEY_SHARE_TARGET_ORDER, ""),
                        SettingsStore.readString(activity.prefs(), SettingsStore.KEY_SHARE_HIDDEN_TARGETS, ""));
                ShareTargetProfiles profiles = ShareTargetProfiles.parse(
                        SettingsStore.readString(activity.prefs(), SettingsStore.KEY_SHARE_TARGET_PROFILES, ""));
                Map<String, ResolverTargetsUiApi.Rules> overrides = new LinkedHashMap<>();
                for (ShareContentType type : ShareContentType.values()) {
                    if (type != ShareContentType.DEFAULT && profiles.hasOverride(type)) {
                        overrides.put(type.name(), toUiRules(profiles.rulesFor(type, defaults)));
                    }
                }
                return new ResolverTargetsUiApi.SavedState(toUiRules(defaults), overrides);
            }

            @Override
            public void saveState(Context context, ResolverTargetsUiApi.SavedState state) {
                ShareTargetRules defaults = toShareRules(state.defaultRules);
                ShareTargetProfiles profiles = new ShareTargetProfiles();
                for (ShareContentType type : ShareContentType.values()) {
                    if (type == ShareContentType.DEFAULT) continue;
                    ResolverTargetsUiApi.Rules override = state.typeOverrides.get(type.name());
                    if (override != null) profiles.set(type, toShareRules(override));
                }
                activity.prefs().edit()
                        .putString(SettingsStore.KEY_SHARE_TARGET_PROFILES, profiles.encode())
                        .putString(SettingsStore.KEY_SHARE_TARGET_ORDER, defaults.encodeOrder())
                        .putString(SettingsStore.KEY_SHARE_HIDDEN_TARGETS, defaults.encodeHidden())
                        .apply();
                SettingsStore.notifyChanged(activity);
            }
        }, config).show();
    }

    static String targetName(String component, ShareTargetCatalog.Target target) {
        if (target == null) return I18n.get(R.string.nsl_targets_unavailable_entry);
        return TargetsEditorDialog.targetName(component,
                new ResolverTargetsUiApi.Target(
                        target.component, target.label, target.appName, target.icon, target.appIcon),
                I18n.get(R.string.nsl_share_entry_fallback));
    }

    private static ResolverTargetsUiApi.CatalogSnapshot toUiSnapshot(ShareTargetCatalog.Snapshot found) {
        List<ResolverTargetsUiApi.Target> items = new ArrayList<>(found.targets.size());
        for (ShareTargetCatalog.Target target : found.targets) {
            items.add(new ResolverTargetsUiApi.Target(
                    target.component, target.label, target.appName, target.icon, target.appIcon));
        }
        return new ResolverTargetsUiApi.CatalogSnapshot(items, found.systemOrderAvailable);
    }

    private static void reportProgress(
            Consumer<ResolverTargetsUiApi.ScanProgress> progress, String stage, int processed, int total) {
        if (progress != null) progress.accept(new ResolverTargetsUiApi.ScanProgress(stage, processed, total));
    }

    private static ResolverTargetsUiApi.Rules toUiRules(ShareTargetRules rules) {
        return new ResolverTargetsUiApi.Rules(rules.order(), rules.hidden());
    }

    private static ShareTargetRules toShareRules(ResolverTargetsUiApi.Rules rules) {
        return new ShareTargetRules(rules.order, rules.hidden);
    }
}
