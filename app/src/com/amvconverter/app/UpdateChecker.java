package com.amvconverter.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;

/**
 * Checks the project's latest GitHub release for a newer version.
 *
 * <p>The release tag is the source of truth ("v1.8" -> 1.8). A release whose notes contain
 * {@code [force]} or 强制更新 is treated as mandatory: the dialog cannot be dismissed and the only
 * action is to open the download page. Everything runs off the UI thread and fails silently during
 * an automatic check, because an update prompt on a phone without network would be pure noise.
 */
final class UpdateChecker {

    private static final String API =
            "https://api.github.com/repos/Li-Zhengyu/amv-converter-android/releases/latest";
    private static final long CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000;
    private static final String PREF_LAST = "update_last_check";
    private static final String PREF_IGNORED = "update_ignored_version";

    private UpdateChecker() {
    }

    static final class Update {
        String version;
        String notes;
        String apkUrl;
        String pageUrl;
        boolean forced;
    }

    private static final class Result {
        Update update;
        boolean failed;
    }

    /** Entry point: automatic checks are throttled to once a day, manual ones always run. */
    static void check(final Activity activity, final boolean manual) {
        if (activity == null || activity.isFinishing()) return;
        final SharedPreferences prefs =
                activity.getSharedPreferences(MainActivity.PREFS, Activity.MODE_PRIVATE);
        if (!manual) {
            long last = prefs.getLong(PREF_LAST, 0);
            if (System.currentTimeMillis() - last < CHECK_INTERVAL_MS) return;
        }
        prefs.edit().putLong(PREF_LAST, System.currentTimeMillis()).apply();

        final String current = AppInfo.versionName(activity);
        new Thread(new Runnable() {
            public void run() {
                final Result result = fetch(current);
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        if (activity.isFinishing()) return;
                        handle(activity, prefs, result, manual);
                    }
                });
            }
        }, "amv-update").start();
    }

    private static Result fetch(String current) {
        Result result = new Result();
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(API).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "AMV-Converter-Android");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            int code = conn.getResponseCode();
            if (code != 200) {
                result.failed = true;
                return result;
            }
            String body = readAll(conn.getInputStream());
            JSONObject json = new JSONObject(body);
            String tag = json.optString("tag_name", "");
            if (AppInfo.compareVersion(tag, current) <= 0) return result;   // up to date

            Update u = new Update();
            u.version = tag.replaceFirst("^[vV]", "");
            String notes = json.optString("body", "");
            u.forced = notes.contains("[force]") || notes.contains("强制更新")
                    || notes.toLowerCase().contains("[force]");
            u.notes = plainNotes(notes.replace("[force]", ""));
            u.pageUrl = json.optString("html_url", AppInfo.RELEASES);
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    if (name.toLowerCase().endsWith(".apk")) {
                        u.apkUrl = a.optString("browser_download_url", "");
                        break;
                    }
                }
            }
            if (TextUtils.isEmpty(u.apkUrl)) u.apkUrl = u.pageUrl;
            result.update = u;
        } catch (Throwable t) {
            result.failed = true;
        } finally {
            if (conn != null) conn.disconnect();
        }
        return result;
    }

    /**
     * Release notes are Markdown; a dialog must not show "#", "###" or "[text](url)".
     * This keeps the wording, drops the syntax and turns list items into bullets.
     */
    private static String plainNotes(String md) {
        if (md == null) return "";
        String s = md;
        s = s.replaceAll("(?s)```.*?```", "");
        s = s.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "");
        s = s.replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1");
        s = s.replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "");
        s = s.replaceAll("(?m)^\\s*[-*+]\\s+", "· ");
        s = s.replaceAll("(?m)^\\s*-{3,}\\s*$", "");
        s = s.replaceAll("\\*\\*([^*]+)\\*\\*", "$1");
        s = s.replaceAll("__([^_]+)__", "$1");
        s = s.replaceAll("`([^`]*)`", "$1");
        s = s.replaceAll("<[^>]+>", "");
        s = s.replaceAll("(?m)^.*\\.apk.*$", "");
        s = s.replaceAll("[ \\t]+\\n", "\n");
        s = s.replaceAll("\\n{3,}", "\n\n");
        s = s.trim();
        if (s.length() > 340) {
            int cut = s.lastIndexOf('\n', 340);
            s = s.substring(0, cut > 120 ? cut : 340) + "…";
        }
        return s;
    }

    private static void handle(final Activity activity, SharedPreferences prefs,
                               Result result, boolean manual) {
        if (result.failed) {
            if (manual) toast(activity, "检查更新失败，请检查网络");
            return;
        }
        final Update u = result.update;
        if (u == null) {
            if (manual) toast(activity, "已是最新版本 v" + AppInfo.versionName(activity));
            return;
        }
        if (!manual && !u.forced
                && u.version.equals(prefs.getString(PREF_IGNORED, ""))) {
            return;
        }
        showDialog(activity, prefs, u);
    }

    private static void showDialog(final Activity activity, final SharedPreferences prefs,
                                   final Update u) {
        StringBuilder msg = new StringBuilder();
        if (u.forced) {
            msg.append("此版本必须更新后才能继续使用。\n\n");
        } else {
            msg.append("当前 v").append(AppInfo.versionName(activity))
                    .append("，可更新到 v").append(u.version).append("。\n\n");
        }
        String notes = u.notes == null ? "" : u.notes.trim();
        if (notes.length() > 0) msg.append("更新内容：\n").append(notes);

        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle("发现新版本 v" + u.version)
                .setMessage(msg.toString())
                .setPositiveButton("去更新", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        AppInfo.open(activity, u.apkUrl);
                    }
                });
        if (u.forced) {
            b.setCancelable(false);
        } else {
            b.setNegativeButton("以后再说", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int which) {
                    prefs.edit().putString(PREF_IGNORED, u.version).apply();
                }
            });
        }
        b.show();
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return new String(out.toByteArray(), Charset.forName("UTF-8"));
    }

    private static void toast(Activity activity, String text) {
        Toast.makeText(activity, text, Toast.LENGTH_SHORT).show();
    }
}
