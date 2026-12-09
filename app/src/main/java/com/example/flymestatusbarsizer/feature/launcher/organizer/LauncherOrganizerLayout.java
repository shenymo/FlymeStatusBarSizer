package com.example.flymestatusbarsizer.feature.launcher.organizer;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/** Grid calculation without Android state; each rectangle is screen, x, y, width, height. */
final class LauncherOrganizerLayout {
    @StringRes
    static final int[] FOLDER_TYPE_RES = {
            R.string.nsl_organizer_folder_normal,
            R.string.nsl_organizer_folder_1x3,
            R.string.nsl_organizer_folder_3x1,
            R.string.nsl_organizer_folder_3x3,
            R.string.nsl_organizer_folder_4x3,
            R.string.nsl_organizer_folder_6x3,
            R.string.nsl_organizer_folder_7x3
    };

    static String folderTypeName(int type) {
        return I18n.get(FOLDER_TYPE_RES[type]);
    }

    // Flyme's preview grid differs from its occupied desktop cells (spanToConfig).
    static int[] folderSpan(int type) {
        return switch (type) {
            case 0 -> new int[]{1, 1};
            case 1 -> new int[]{1, 2};
            case 2 -> new int[]{2, 1};
            case 3 -> new int[]{2, 2};
            case 4 -> new int[]{3, 2};
            case 5 -> new int[]{4, 2};
            case 6 -> new int[]{5, 2};
            default -> throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_unsupported_folder));
        };
    }

    // -1 means automatic; explicit choices keep their size as membership changes.
    static int folderType(int requested, int appCount, int columns, int rows) {
        if (requested != -1) folderSpan(requested);
        if (appCount <= 1) return 0;
        if (requested != -1) return requested;
        int type = appCount <= 3 ? 2 : appCount <= 9 ? 3 : appCount <= 12 ? 4 : appCount <= 18 ? 5 : 6;
        // Use the smallest large preview that fits the apps, capped by the desktop grid.
        for (; type > 0; type--) {
            int[] span = folderSpan(type);
            if (span[0] <= columns && span[1] <= rows) return type;
        }
        return 0;
    }

    static List<int[]> place(int columns, int rows, List<Integer> screens,
            List<int[]> reserved, List<int[]> sizes) {
        return place(columns, rows, screens, reserved, sizes, java.util.Collections.emptySet());
    }

    static List<int[]> place(int columns, int rows, List<Integer> screens,
            List<int[]> reserved, List<int[]> sizes, Set<Integer> protectedScreens) {
        if (columns < 1 || columns > 20 || rows < 1 || rows > 30 || sizes.size() > 2000) {
            throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_unsupported_grid));
        }
        for (int[] size : sizes) {
            if (size[0] < 1 || size[1] < 1 || size[0] > columns || size[1] > rows) {
                throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_folder_too_large));
            }
        }
        LinkedHashMap<Integer, boolean[][]> pages = new LinkedHashMap<>();
        for (int screen : screens) {
            if (screen >= 0 && screen < 100_000_000) pages.put(screen, new boolean[columns][rows]);
        }
        if (pages.isEmpty()) pages.put(0, new boolean[columns][rows]);
        for (int[] rect : reserved) {
            boolean[][] cells = pages.computeIfAbsent(rect[0], ignored -> new boolean[columns][rows]);
            if (rect[1] < 0 || rect[2] < 0 || rect[3] < 1 || rect[4] < 1
                    || rect[1] + rect[3] > columns || rect[2] + rect[4] > rows) {
                throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_icon_out_of_grid));
            }
            for (int x = rect[1]; x < rect[1] + rect[3]; x++) {
                for (int y = rect[2]; y < rect[2] + rect[4]; y++) cells[x][y] = true;
            }
        }
        // Protect the whitespace as well as the existing items on a preserved page.
        for (int screen : protectedScreens) {
            boolean[][] cells = pages.get(screen);
            if (cells != null) for (boolean[] column : cells) java.util.Arrays.fill(column, true);
        }
        List<int[]> result = new ArrayList<>();
        while (result.size() < sizes.size()) {
            int[] size = sizes.get(result.size());
            boolean placed = false;
            for (int screen : pages.keySet()) {
                boolean[][] cells = pages.get(screen);
                for (int y = 0; y <= rows - size[1] && !placed; y++) {
                    for (int x = 0; x <= columns - size[0] && !placed; x++) {
                        boolean free = true;
                        for (int dx = 0; dx < size[0] && free; dx++) {
                            for (int dy = 0; dy < size[1]; dy++) {
                                if (cells[x + dx][y + dy]) { free = false; break; }
                            }
                        }
                        if (!free) continue;
                        for (int dx = 0; dx < size[0]; dx++) {
                            for (int dy = 0; dy < size[1]; dy++) cells[x + dx][y + dy] = true;
                        }
                        result.add(new int[]{screen, x, y});
                        placed = true;
                    }
                }
                if (placed) break;
            }
            if (!placed) {
                int screen = java.util.Collections.max(pages.keySet()) + 1;
                if (screen >= 100_000_000) throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_cannot_add_page));
                pages.put(screen, new boolean[columns][rows]);
            }
        }
        return result;
    }

    static List<String> validateMembership(List<String> expected, List<List<String>> groups) {
        Set<String> missing = new LinkedHashSet<>(expected);
        if (missing.size() != expected.size() || missing.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_app_list_invalid));
        }
        for (List<String> group : groups) {
            if (group.isEmpty()) throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_empty_folder));
            for (String id : group) {
                if (!missing.remove(id)) throw new IllegalArgumentException(I18n.get(R.string.nsl_organizer_err_dup_or_unknown_app, id));
            }
        }
        return new ArrayList<>(missing);
    }
}
