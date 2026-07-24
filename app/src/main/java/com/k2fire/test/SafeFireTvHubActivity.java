package com.k2fire.test;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

/**
 * Fire TV launcher wrapper that applies a final overscan-safe and remote-safe
 * polish pass to the hub after its normal UI is created.
 */
public class SafeFireTvHubActivity extends FireTvHubActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        View content = findViewById(android.R.id.content);
        content.setPadding(dp(18), dp(12), dp(18), dp(14));
        content.setClipToOutline(false);
        content.post(() -> polishTree(content));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void polishTree(View view) {
        view.setClipToOutline(false);

        if (view instanceof TextView) {
            TextView text = (TextView) view;
            text.setIncludeFontPadding(false);
        }

        if (view instanceof Button) {
            Button button = (Button) view;
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setPadding(dp(14), dp(2), dp(14), dp(2));
            button.setStateListAnimator(null);
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            group.setClipChildren(false);
            group.setClipToPadding(false);
            for (int i = 0; i < group.getChildCount(); i++) {
                polishTree(group.getChildAt(i));
            }
        }
    }
}