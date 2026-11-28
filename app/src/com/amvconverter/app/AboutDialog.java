package com.amvconverter.app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

/**
 * The About sheet: build metadata, the developer's public pages and the feedback channels.
 *
 * <p>Rows whose link is not configured yet (the intro video, the mail address) are hidden rather
 * than shown as buttons that do nothing.
 */
final class AboutDialog {

    private AboutDialog() {
    }

    static void show(final Activity activity) {
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_about);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }

        TextView version = (TextView) dialog.findViewById(R.id.tvAboutVersion);
        version.setText("版本 " + AppInfo.versionName(activity)
                + "（构建号 " + AppInfo.versionCode(activity) + "）");
        TextView build = (TextView) dialog.findViewById(R.id.tvAboutBuild);
        build.setText("构建日期 " + AppInfo.buildDate(activity));

        Button bili = (Button) dialog.findViewById(R.id.btnAboutBili);
        bili.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { AppInfo.open(activity, AppInfo.BILI_SPACE); }
        });
        Button repo = (Button) dialog.findViewById(R.id.btnAboutRepo);
        repo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { AppInfo.open(activity, AppInfo.REPO); }
        });
        Button issue = (Button) dialog.findViewById(R.id.btnAboutIssue);
        issue.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { AppInfo.open(activity, AppInfo.ISSUES); }
        });

        Button video = (Button) dialog.findViewById(R.id.btnAboutVideo);
        if (TextUtils.isEmpty(AppInfo.BILI_VIDEO)) {
            video.setVisibility(View.GONE);
        } else {
            video.setVisibility(View.VISIBLE);
            video.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { AppInfo.open(activity, AppInfo.BILI_VIDEO); }
            });
        }

        Button mail = (Button) dialog.findViewById(R.id.btnAboutMail);
        if (TextUtils.isEmpty(AppInfo.FEEDBACK_MAIL)) {
            mail.setVisibility(View.GONE);
        } else {
            mail.setVisibility(View.VISIBLE);
            mail.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    AppInfo.open(activity, "mailto:" + AppInfo.FEEDBACK_MAIL
                            + "?subject=AMV%20转换器反馈");
                }
            });
        }

        Button update = (Button) dialog.findViewById(R.id.btnAboutUpdate);
        update.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                UpdateChecker.check(activity, true);
            }
        });

        Button close = (Button) dialog.findViewById(R.id.btnAboutClose);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialog.dismiss(); }
        });

        dialog.show();
    }
}
