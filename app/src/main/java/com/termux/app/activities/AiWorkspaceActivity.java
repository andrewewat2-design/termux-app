package com.termux.app.activities;

import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

/**
 * First native shell for the optional AI Workspace.
 *
 * This screen intentionally has no transport or command-execution capability yet.
 * Pairing and execution controls must not appear until their security implementation exists.
 */
public final class AiWorkspaceActivity extends AppCompatActivity {

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView addText(LinearLayout parent, String text, float size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        view.setPadding(0, dp(6), 0, dp(6));
        parent.addView(view, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return view;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(R.string.ai_workspace_title);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(20));
        scrollView.addView(content);
        setContentView(scrollView);

        addText(content, getString(R.string.ai_workspace_title), 24, true);
        addText(content, getString(R.string.ai_workspace_status), 18, true);
        addText(content, getString(R.string.ai_workspace_not_connected), 15, false);
        addText(content, getString(R.string.ai_workspace_intro), 15, false);

        addText(content, getString(R.string.ai_workspace_controls_heading), 17, true);
        addText(content, getString(R.string.ai_workspace_control_pairing), 14, false);
        addText(content, getString(R.string.ai_workspace_control_permissions), 14, false);
        addText(content, getString(R.string.ai_workspace_control_approval), 14, false);
        addText(content, getString(R.string.ai_workspace_control_audit), 14, false);

        addText(content, getString(R.string.ai_workspace_stage_heading), 17, true);
        addText(content, getString(R.string.ai_workspace_stage_text), 14, false);
        addText(content, getString(R.string.ai_workspace_warning), 14, true);

        Button close = new Button(this);
        close.setText(android.R.string.ok);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(view -> finish());
        content.addView(close, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}
