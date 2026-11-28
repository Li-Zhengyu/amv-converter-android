package com.amvconverter.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Build metadata, the project's public links and the tiny helpers around them.
 *
 * <p>Everything the About sheet and the update checker need is in one place, so moving the project
 * to another account or changing the video link never requires hunting through activities.
 */
final class AppInfo {

    static final String REPO = "https://github.com/Li-Zhengyu/amv-converter-android";
    static final String ISSUES = REPO + "/issues";
    static final String RELEASES = REPO + "/releases";

    /** The developer's Bilibili space. */
    static final String BILI_SPACE = "https://space.bilibili.com/566796988";

    /**
     * The introduction video. Left empty until it is published; the About sheet hides the row
     * instead of offering a dead button.
     */
    static final String BILI_VIDEO = "";

    /** Feedback address; the row is hidden while this is empty. */
    static final String FEEDBACK_MAIL = "1780788201@qq.com";

    private AppInfo() {
    }

    static String versionName(Context context) {
        try {
            PackageInfo pi = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return pi.versionName == null ? "?" : pi.versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    static int versionCode(Context context) {
        try {
            PackageInfo pi = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return pi.versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * The APK's own timestamp: this build script writes the file at build time and the installer
     * preserves it, so it is an honest "built on" date without generating a resource per build.
     */
    static String buildDate(Context context) {
        try {
            String dir = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), 0).sourceDir;
            long when = dir == null ? 0 : new File(dir).lastModified();
            if (when <= 0) return "未知";
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(when));
        } catch (Throwable t) {
            return "未知";
        }
    }

    /** Opens a link, telling the user when the link has not been configured yet. */
    static void open(Context context, String url) {
        if (TextUtils.isEmpty(url)) {
            Toast.makeText(context, "链接暂未配置", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(context, "没有可打开该链接的应用", Toast.LENGTH_SHORT).show();
        }
    }

    /** "1.8" / "v1.8" -> {1, 8}; null when it contains no number. */
    static int[] parseVersion(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("[^0-9.]", "");
        if (digits.length() == 0) return null;
        String[] parts = digits.split("\\.");
        int[] out = new int[Math.max(2, parts.length)];
        for (int i = 0; i < parts.length && i < out.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (Throwable ignored) {
                out[i] = 0;
            }
        }
        return out;
    }

    /** &gt; 0 when {@code remote} is newer than {@code local}. */
    static int compareVersion(String remote, String local) {
        int[] a = parseVersion(remote);
        int[] b = parseVersion(local);
        if (a == null || b == null) return 0;
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y ? 1 : -1;
        }
        return 0;
    }
}
