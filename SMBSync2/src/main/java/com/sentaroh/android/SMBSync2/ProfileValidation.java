package com.sentaroh.android.SMBSync2;

import static com.sentaroh.android.SMBSync2.ScheduleConstants.*;
import static com.sentaroh.android.SMBSync2.SyncTaskItem.*;

import com.sentaroh.smbsync2.sync.StorageBoundary;
import java.util.Arrays;

/** Validate the wire values before the tolerant historical decoders can default them. */
final class ProfileValidation {
    static void require(boolean ok) {
        if (!ok) throw new IllegalArgumentException();
    }

    private static void oneOf(String value, int[] allowed) {
        int n = Integer.parseInt(value);
        for (int valid : allowed) if (n == valid) return;
        throw new IllegalArgumentException();
    }

    private static void number(String value, int min, int max) {
        require(value.matches("[0-9]+"));
        int n = Integer.parseInt(value);
        require(n >= min && n <= max);
    }

    // The lists follow 22 scalar fields. Credentials and ZIP names were not
    // always bracket-escaped, so neither the first '[' nor the last ']' is safe.
    static int listStart(String row) {
        int start = 0;
        for (int i = 0; i < 22; i++) {
            start = row.indexOf('\t', start) + 1;
            require(start > 0);
        }
        return start;
    }

    static int listEnd(String row, int start) {
        int count = 0;
        while (row.startsWith("[", start)) {
            int end = row.indexOf("]\t", start);
            require(end >= 0 && ++count <= 4);
            start = end + 2;
        }
        require(count >= 3);
        return start;
    }

    // Bound split amplification, including legacy rows and nested schedules.
    static void record(String row) {
        require(row != null && row.indexOf('\n') < 0 && row.indexOf('\r') < 0);
        int fields = 0;
        for (int i = 0; i < row.length(); i++) {
            char c = row.charAt(i);
            if (c == '\t' || c == '\1' || c == '\2') require(++fields <= 16384);
        }
    }

    static void filter(String entry) {
        require(entry.length() > 1 && (entry.startsWith("I") || entry.startsWith("E")));
    }

    private static void filters(String row, int start) {
        for (int i = 0; i < 2; i++) {
            int end = row.indexOf("]\t", start);
            if (end != start + 1) {
                for (String entry : row.substring(start + 1, end).split("\t", -1))
                    filter(entry);
            }
            start = end + 2;
        }
    }

    static void task(String row, int version, boolean autosave) {
        require(row.startsWith("S\t") && row.indexOf('\0') < 0);
        int start = listStart(row);
        int end = listEnd(row, start);
        filters(row, start);
        String[] f = (row.substring(0, start) + row.substring(end)).split("\t", -1);
        require(f.length >= 40 && f.length <= 104 && !f[1].trim().isEmpty());
        // Historical writers omitted trailing fields. v6/v7 can end at either mount.
        int length = f.length - ("end".equals(f[f.length - 1]) ? 1 : 0);
        require(length >= 40 && length <= 103);
        // Only a trailing sentinel can omit a mount. Never let the
        // version decoder silently substitute the primary volume.
        for (int i : new int[]{43,44,61,62}) {
            if (i >= length) continue;
            require(!"end".equals(f[i]));
            if (i >= 61 && version < 6) require(f[i].isEmpty());
        }
        require(Arrays.asList(SYNC_TASK_TYPE_LIST).contains(f[3]));
        require(Arrays.asList(SYNC_FOLDER_TYPE_LIST).contains(f[4]));
        require(Arrays.asList(SYNC_FOLDER_TYPE_LIST).contains(f[13]));
        for (int i : new int[]{2,22,23,24,25,26,28,29,30,31,32,33,35,45,46,47,53,54,55,59,60,
                66,67,69,71,74,75,76,77,78,79,80,81,82,84,85,86,87,88,91,93,94,95}) {
            if (i < length && (i < 36 || !f[i].isEmpty())) require("0".equals(f[i]) || "1".equals(f[i]));
        }
        for (int i : new int[]{10,19}) if (!f[i].isEmpty()) number(f[i], 1, 65535);
        number(f[27], 0, 99);
        oneOf(f[34], SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST);
        require(Arrays.asList(SYNC_WIFI_STATUS_WIFI_LIST).contains(f[37]));
        number(f[39], 0, 3);
        for (int i : new int[]{40,64,65,70,72,89,90,92,97,100,101}) {
            if (i >= length || f[i].isEmpty()) continue;
            switch (i) {
                case 64: case 65:
                    require("0".equals(f[i]) || Arrays.asList(SYNC_FOLDER_SMB_PROTOCOL_LIST).contains(f[i]));
                    break;
                case 70: oneOf(f[i], PICTURE_ARCHIVE_RETAIN_FOR_A_LIST); break;
                case 72:
                    // v6 and v7 used "1" for the five-digit suffix.
                    if (version > 7 || !"1".equals(f[i])) oneOf(f[i], PICTURE_ARCHIVE_SUFFIX_DIGIT_LIST);
                    break;
                case 92: oneOf(f[i], SYNC_OPTION_OFFSET_OF_DST_LIST); break;
                case 89: case 90: number(f[i], 0, 7); break;
                case 97: require(f[i].length() <= 5); number(f[i], 0, 99999); break;
                case 100: case 101: require(f[i].length() <= 3); number(f[i], 1, 999); break;
                default: number(f[i], 0, Integer.MAX_VALUE);
            }
        }
        optional(f, length, 49, ZIP_OPTION_COMP_LEVEL_LIST);
        optional(f, length, 50, ZIP_OPTION_COMP_METGOD_LIST);
        optional(f, length, 51, ZIP_OPTION_ENCRYPT_LIST);
        optional(f, length, 96, syncFilterFileSizeTypeValueArray);
        optional(f, length, 98, syncFilterFileSizeUnitValueArray);
        optional(f, length, 99, syncFilterFileDateTypeValueArray);
        if (length > 102) require(Arrays.asList(SYNC_OPTION_CONFLICT_POLICY_LIST).contains(f[102]));
        if (autosave && version >= 8) {
            for (int i : new int[]{5,6,14,15,52}) {
                if (i < length && !f[i].isEmpty()) {
                    byte[] bytes = ProfileInput.base64(f[i]);
                    require(version == 10 ? bytes.length > 28 : bytes.length > 0 && bytes.length % 16 == 0);
                }
            }
        }
    }

    private static void optional(String[] fields, int length, int index, String[] domain) {
        if (index < length && !fields[index].isEmpty()) require(Arrays.asList(domain).contains(fields[index]));
    }

    // Only the writer's public keys can reach SharedPreferences. Ignore obsolete
    // keys instead of restoring arbitrary settings_* or system_rest* values.
    static boolean setting(String row, GlobalParameters gp) {
        String[] parts = row.split("\t", -1);
        require(parts.length == 4 && "T".equals(parts[0]) && !parts[1].isEmpty());
        String key = parts[1], type = parts[2], value = parts[3];
        if (key.equals(SCHEDULER_SCHEDULE_SAVED_DATA_V5)) {
            require("S".equals(type));
            schedule(value);
            return true;
        }
        require(value.indexOf('\0') < 0);
        switch (key) {
            case "settings_error_option":
            case "settings_wifi_lock":
            case "settings_sync_history_log":
            case "settings_force_screen_on_while_sync":
            case "settings_enable_edit_usb_uuid_list":
            case "settings_suppress_warning_app_specific_dir":
            case "settings_device_orientation_portrait":
            case "settings_device_orientation_landscape_tablet":
            case "settings_use_dynamic_color":
            case "settings_dim_screen_on_while_sync":
            case "settings_log_option":
            case "settings_put_logcat_option":
            case "settings_smb_use_extended_security":
            case "settings_smb_disable_plain_text_passwords":
            case "settings_exported_profile_encryption":
                require("B".equals(type) && ("true".equals(value) || "false".equals(value)));
                return true;
            case "settings_playback_ringtone_volume":
                require("I".equals(type));
                number(value, 0, 100);
                return true;
            case "settings_notification_message_when_sync_ended":
            case "settings_playback_ringtone_when_sync_ended":
            case "settings_vibrate_when_sync_ended":
            case "settings_display_font_scale_factor":
            case "settings_log_level": require(value.matches("[0-3]")); break;
            case "settings_screen_theme": require(value.matches("[0-2]")); break;
            case "settings_smb_lm_compatibility": require(value.matches("[0-4]")); break;
            case "settings_smb_client_reponse_timeout": number(value, 1, 600000); break;
            case "settings_conflict_bulk_collision_limit": number(value, 0, Integer.MAX_VALUE); break;
            case "settings_log_file_max_count": number(value, 1, 100); break;
            case "settings_screen_theme_language": require(value.matches("[0-6]|en|fr|it|ja|ru|zh")); break;
            case "settings_screen_theme_week_number": require(value.matches("default|USA|ISO|MIDDLE_EAST")); break;
            case "settings_no_compress_file_type": break;
            case "settings_mgt_dir":
                if (value.isEmpty()) return false;
                StorageBoundary.management(gp, value);
                break;
            default: return false;
        }
        require("S".equals(type));
        return true;
    }

    private static void schedule(String value) {
        if ("-1".equals(value)) return;
        String[] entries = value.split(SCHEDULER_SEPARATOR_ENTRY, -1);
        require("end".equals(entries[entries.length - 1]));
        for (int i = 0; i < entries.length - 1; i++) {
            String[] f = entries[i].split(SCHEDULER_SEPARATOR_ITEM);
            require(f.length >= 14 && f.length <= 17);
            for (int j = 0; j < f.length; j++) f[j] = f[j].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
            for (int j : new int[]{0,11,12,15}) if (j < f.length) require(f[j].matches("[01]"));
            if (f.length > 16) require(f[16].matches("[0-2]"));
            require(f[3].matches("[HDWMI]") && f[6].matches("[01]{7}"));
            number(f[2], 0, Integer.MAX_VALUE);
            number(f[4], 0, 23);
            if ("I".equals(f[3])) number(f[5], 1, 1440);
            else number(f[5], 0, 59);
            Long.parseLong(f[8]);
            number(f[13], 0, 3600);
            if (f.length > 14 && !"99".equals(f[14])) number(f[14], 1, 31);
        }
    }
}
