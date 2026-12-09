package com.example.flymestatusbarsizer.ui;

import android.content.Context;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.openwith.OpenWithContentType;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Editor entry for ordinary Resolver ("Open With") candidate apps by content type. */
public final class ResolverTargetsEditor {
    private static TargetsEditorDialog.Config buildConfig() {
        return new TargetsEditorDialog.Config(
                I18n.get(R.string.nsl_resolver_title),
                I18n.get(R.string.nsl_resolver_type_desc_prefix),
                I18n.get(R.string.nsl_resolver_search_hint),
                I18n.get(R.string.nsl_resolver_search_desc),
                I18n.get(R.string.nsl_resolver_scanning),
                I18n.get(R.string.nsl_resolver_loading),
                I18n.get(R.string.nsl_resolver_scan_error),
                I18n.get(R.string.nsl_resolver_no_targets),
                I18n.get(R.string.nsl_resolver_save_toast),
                I18n.get(R.string.nsl_resolver_exit_title),
                I18n.get(R.string.nsl_resolver_more_title),
                I18n.get(R.string.nsl_resolver_reorder_note),
                I18n.get(R.string.nsl_resolver_help_title),
                I18n.get(R.string.nsl_resolver_help_msg),
                I18n.get(R.string.nsl_resolver_entry_fallback),
                "resolver-target",
                I18n.get(R.string.nsl_resolver_search_hint),
                I18n.get(R.string.nsl_resolver_app_switch_suffix)
        );
    }

    private final MainActivity activity;
    private final ResolverTargetsUiApi.Provider provider;
    private final Executor scanner;

    public ResolverTargetsEditor(MainActivity activity) {
        this(activity, ResolverTargetsUiApi.getProvider());
    }

    public ResolverTargetsEditor(MainActivity activity, ResolverTargetsUiApi.Provider provider) {
        this.activity = activity;
        this.provider = provider != null ? provider : ResolverTargetsUiApi.getProvider();
        this.scanner = command -> new Thread(command, "resolver-target-scan").start();
    }

    public void show() {
        new TargetsEditorDialog(activity, scanner, new TargetsEditorDialog.DataSource() {
            @Override
            public List<ResolverTargetsUiApi.ContentType> getContentTypes(Context context) {
                List<ResolverTargetsUiApi.ContentType> raw = provider.getContentTypes(context);
                if (raw == null) return new ArrayList<>();
                List<ResolverTargetsUiApi.ContentType> localized = new ArrayList<>(raw.size());
                for (ResolverTargetsUiApi.ContentType ct : raw) {
                    try {
                        OpenWithContentType type = OpenWithContentType.valueOf(ct.id);
                        String label = type.getLabel();
                        localized.add(new ResolverTargetsUiApi.ContentType(ct.id, label, label, ct.isDefault));
                    } catch (IllegalArgumentException ignored) {
                        localized.add(ct);
                    }
                }
                return localized;
            }

            @Override
            public ResolverTargetsUiApi.CatalogSnapshot loadTargets(
                    Context context, ResolverTargetsUiApi.ContentType type, BooleanSupplier cancelled) {
                return provider.loadTargets(context, type, cancelled);
            }

            @Override
            public ResolverTargetsUiApi.CatalogSnapshot loadTargets(
                    Context context,
                    ResolverTargetsUiApi.ContentType type,
                    BooleanSupplier cancelled,
                    Consumer<ResolverTargetsUiApi.ScanProgress> progress) {
                return provider.loadTargets(context, type, cancelled, progress);
            }

            @Override
            public ResolverTargetsUiApi.SavedState loadState(Context context) {
                return provider.loadRules(context);
            }

            @Override
            public void saveState(Context context, ResolverTargetsUiApi.SavedState state) {
                provider.saveRules(context, state);
            }

            @Override
            public boolean isReadManifestEntriesEnabled(Context context) {
                return provider.isReadManifestEntriesEnabled(context);
            }

            @Override
            public void setReadManifestEntriesEnabled(Context context, boolean enabled) {
                provider.setReadManifestEntriesEnabled(context, enabled);
            }
        }, buildConfig()).show();
    }
}
