package com.assistanttranslatebubble.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQUEST_NOTIFICATIONS = 10;
    private static final int OPACITY_STEP_PERCENT = 5;

    // Palette, resolved in onCreate for the current light/dark mode.
    private boolean nightMode;
    private int colorBg = 0xFFF6F7F9;
    private int colorSurface = 0xFFFFFFFF;
    private int colorChip = 0xFFF1F3F6;
    private int colorText = 0xFF151A23;
    private int colorMuted = 0xFF697281;
    private int colorLine = 0xFFE8EBF0;
    private int colorAccent = 0xFF2364D2;
    private int colorGoodBg = 0xFFE9F7EF;
    private int colorGoodText = 0xFF167247;
    private int colorNeedBg = 0xFFFFF2D8;
    private int colorNeedText = 0xFF9A6400;
    private int colorOffBg = 0xFFEEF0F3;
    private int colorOffText = 0xFF596170;

    private TextView overlayStatus;
    private TextView accessibilityStatus;
    private TextView notificationStatus;
    private TextView actionStatus;
    private Button translateActionButton;
    private Button screenshotActionButton;
    private TextView modeStatus;
    private Switch modeSwitch;
    private Button toggleButton;
    private Button testButton;
    private Button sizeSmallButton;
    private Button sizeMediumButton;
    private Button sizeLargeButton;
    private TextView opacityStatus;
    private boolean startAfterNotificationPrompt;
    private boolean bubbleActive;
    private boolean bubbleStartRequested;
    private boolean bubbleStopRequested;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resolvePalette();
        configureWindow();
        setContentView(createContentView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        BubbleService.setStateListener(this::updateStatuses);
        updateStatuses();
    }

    @Override
    protected void onPause() {
        BubbleService.setStateListener(null);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updateStatuses();
        if (requestCode == REQUEST_NOTIFICATIONS && startAfterNotificationPrompt) {
            // The bubble works without the notification too, so continue either way.
            startAfterNotificationPrompt = false;
            launchBubble();
        }
    }

    private View createContentView() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setBackgroundColor(colorBg);
        applySystemBarInsets(scrollView);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                PermissionUtils.dp(this, 22),
                PermissionUtils.dp(this, 24),
                PermissionUtils.dp(this, 22),
                PermissionUtils.dp(this, 28)
        );
        scrollView.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        TextView title = text("화면 액션 버블", 30, colorText, true);
        content.addView(title);

        TextView subtitle = text("탭하면 선택한 동작, 길게 누른 뒤 위/아래로 모드 변경", 15, colorMuted, false);
        subtitle.setPadding(0, PermissionUtils.dp(this, 6), 0, PermissionUtils.dp(this, 24));
        content.addView(subtitle);

        content.addView(sectionLabel("상태"));
        LinearLayout statusPanel = panel();
        content.addView(statusPanel);

        overlayStatus = statusPill();
        accessibilityStatus = statusPill();
        notificationStatus = statusPill();

        statusPanel.addView(row("오버레이", "화면 위에 버블 표시", overlayStatus, smallButton("설정", view -> openOverlaySettings())));
        statusPanel.addView(separator());
        statusPanel.addView(row("접근성", "번역 자동 선택 및 스크린샷 실행", accessibilityStatus, smallButton("설정", view -> openAccessibilitySettings())));
        statusPanel.addView(separator());
        statusPanel.addView(row("알림", "버블 서비스 유지", notificationStatus, smallButton("요청", view -> requestNotificationPermission())));

        addTopMargin(content, sectionLabel("버블 동작"), 22);
        LinearLayout actionPanel = panel();
        actionPanel.setPadding(
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14),
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14)
        );
        content.addView(actionPanel);

        LinearLayout actionTextGroup = new LinearLayout(this);
        actionTextGroup.setOrientation(LinearLayout.VERTICAL);
        actionPanel.addView(actionTextGroup);

        actionTextGroup.addView(text("탭 동작", 16, colorText, true));
        actionStatus = text("", 13, colorMuted, false);
        actionStatus.setPadding(0, PermissionUtils.dp(this, 4), 0, 0);
        actionTextGroup.addView(actionStatus);

        LinearLayout actionButtons = new LinearLayout(this);
        actionButtons.setOrientation(LinearLayout.HORIZONTAL);
        actionButtons.setPadding(0, PermissionUtils.dp(this, 12), 0, 0);
        actionPanel.addView(actionButtons);

        translateActionButton = optionButton("번역", view -> onBubbleActionChanged(PermissionUtils.BUBBLE_ACTION_TRANSLATE));
        screenshotActionButton = optionButton("스크린샷", view -> onBubbleActionChanged(PermissionUtils.BUBBLE_ACTION_SCREENSHOT));
        actionButtons.addView(translateActionButton, new LinearLayout.LayoutParams(
                0,
                PermissionUtils.dp(this, 42),
                1f
        ));
        LinearLayout.LayoutParams screenshotParams = new LinearLayout.LayoutParams(
                0,
                PermissionUtils.dp(this, 42),
                1f
        );
        screenshotParams.leftMargin = PermissionUtils.dp(this, 8);
        actionButtons.addView(screenshotActionButton, screenshotParams);

        addTopMargin(content, sectionLabel("번역 방식"), 18);
        LinearLayout modePanel = panel();
        modePanel.setPadding(
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14),
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14)
        );
        content.addView(modePanel);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modePanel.addView(modeRow);

        LinearLayout modeTextGroup = new LinearLayout(this);
        modeTextGroup.setOrientation(LinearLayout.VERTICAL);
        modeTextGroup.setPadding(0, 0, PermissionUtils.dp(this, 12), 0);
        modeRow.addView(modeTextGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));

        modeTextGroup.addView(text("홈 버튼 방식", 16, colorText, true));
        modeStatus = text("", 13, colorMuted, false);
        modeStatus.setPadding(0, PermissionUtils.dp(this, 4), 0, 0);
        modeTextGroup.addView(modeStatus);

        modeSwitch = new Switch(this);
        modeSwitch.setOnCheckedChangeListener(this::onModeChanged);
        modeRow.addView(modeSwitch);

        addTopMargin(content, sectionLabel("버블 모양"), 18);
        content.addView(createAppearancePanel());

        toggleButton = mainButton("버블 시작", true, view -> onToggleBubble());
        addTopMargin(content, toggleButton, 24);

        testButton = mainButton("번역 테스트", false, view -> runActionTest());
        addTopMargin(content, testButton, 10);

        TextView tileHint = text("빠른 설정 패널에 '화면 액션 버블' 타일을 추가하면 앱을 열지 않고 켜고 끌 수 있습니다.", 12, colorMuted, false);
        tileHint.setGravity(Gravity.CENTER);
        addTopMargin(content, tileHint, 18);

        TextView iconCredit = text(getString(R.string.icon_credit), 11, colorMuted, false);
        iconCredit.setGravity(Gravity.CENTER);
        iconCredit.setAlpha(0.72f);
        addTopMargin(content, iconCredit, 10);

        updateStatuses();
        scrollView.post(scrollView::requestApplyInsets);
        return scrollView;
    }

    private View createAppearancePanel() {
        LinearLayout appearancePanel = panel();
        appearancePanel.setPadding(
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14),
                PermissionUtils.dp(this, 16),
                PermissionUtils.dp(this, 14)
        );

        appearancePanel.addView(text("크기", 16, colorText, true));
        LinearLayout sizeButtons = new LinearLayout(this);
        sizeButtons.setOrientation(LinearLayout.HORIZONTAL);
        sizeButtons.setPadding(0, PermissionUtils.dp(this, 10), 0, PermissionUtils.dp(this, 16));
        appearancePanel.addView(sizeButtons);

        sizeSmallButton = optionButton("작게", view -> onBubbleSizeChanged(PermissionUtils.BUBBLE_SIZE_SMALL_DP));
        sizeMediumButton = optionButton("보통", view -> onBubbleSizeChanged(PermissionUtils.BUBBLE_SIZE_MEDIUM_DP));
        sizeLargeButton = optionButton("크게", view -> onBubbleSizeChanged(PermissionUtils.BUBBLE_SIZE_LARGE_DP));
        Button[] sizeOptions = {sizeSmallButton, sizeMediumButton, sizeLargeButton};
        for (int i = 0; i < sizeOptions.length; i += 1) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0,
                    PermissionUtils.dp(this, 42),
                    1f
            );
            if (i > 0) {
                params.leftMargin = PermissionUtils.dp(this, 8);
            }
            sizeButtons.addView(sizeOptions[i], params);
        }

        appearancePanel.addView(separator());

        TextView opacityTitle = text("대기 중 불투명도", 16, colorText, true);
        opacityTitle.setPadding(0, PermissionUtils.dp(this, 14), 0, 0);
        appearancePanel.addView(opacityTitle);
        opacityStatus = text("", 13, colorMuted, false);
        opacityStatus.setPadding(0, PermissionUtils.dp(this, 4), 0, PermissionUtils.dp(this, 6));
        appearancePanel.addView(opacityStatus);

        SeekBar opacitySeekBar = new SeekBar(this);
        opacitySeekBar.setMax((PermissionUtils.MAX_IDLE_OPACITY_PERCENT
                - PermissionUtils.MIN_IDLE_OPACITY_PERCENT) / OPACITY_STEP_PERCENT);
        opacitySeekBar.setProgress((PermissionUtils.bubbleIdleOpacityPercent(this)
                - PermissionUtils.MIN_IDLE_OPACITY_PERCENT) / OPACITY_STEP_PERCENT);
        opacitySeekBar.setContentDescription("대기 중 불투명도");
        opacitySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) {
                    return;
                }
                PermissionUtils.setBubbleIdleOpacityPercent(
                        MainActivity.this,
                        PermissionUtils.MIN_IDLE_OPACITY_PERCENT + progress * OPACITY_STEP_PERCENT
                );
                updateAppearanceStatuses();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                BubbleService.applySettings();
            }
        });
        appearancePanel.addView(opacitySeekBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        View opacitySeparator = separator();
        ((LinearLayout.LayoutParams) opacitySeparator.getLayoutParams()).topMargin =
                PermissionUtils.dp(this, 14);
        appearancePanel.addView(opacitySeparator);

        LinearLayout snapRow = new LinearLayout(this);
        snapRow.setGravity(Gravity.CENTER_VERTICAL);
        snapRow.setOrientation(LinearLayout.HORIZONTAL);
        snapRow.setPadding(0, PermissionUtils.dp(this, 14), 0, 0);
        appearancePanel.addView(snapRow);

        LinearLayout snapTextGroup = new LinearLayout(this);
        snapTextGroup.setOrientation(LinearLayout.VERTICAL);
        snapTextGroup.setPadding(0, 0, PermissionUtils.dp(this, 12), 0);
        snapRow.addView(snapTextGroup, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        snapTextGroup.addView(text("가장자리에 붙이기", 16, colorText, true));
        TextView snapDetail = text("드래그를 놓으면 가까운 화면 옆면으로 이동", 13, colorMuted, false);
        snapDetail.setPadding(0, PermissionUtils.dp(this, 4), 0, 0);
        snapTextGroup.addView(snapDetail);

        Switch snapSwitch = new Switch(this);
        snapSwitch.setChecked(PermissionUtils.snapToEdge(this));
        snapSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            buttonView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            PermissionUtils.setSnapToEdge(this, isChecked);
            BubbleService.applySettings();
        });
        snapRow.addView(snapSwitch);
        return appearancePanel;
    }

    private void onBubbleSizeChanged(int sizeDp) {
        PermissionUtils.setBubbleSizeDp(this, sizeDp);
        BubbleService.applySettings();
        updateAppearanceStatuses();
    }

    private void updateAppearanceStatuses() {
        int sizeDp = PermissionUtils.bubbleSizeDp(this);
        styleOptionButton(sizeSmallButton, sizeDp == PermissionUtils.BUBBLE_SIZE_SMALL_DP);
        styleOptionButton(sizeMediumButton, sizeDp == PermissionUtils.BUBBLE_SIZE_MEDIUM_DP);
        styleOptionButton(sizeLargeButton, sizeDp == PermissionUtils.BUBBLE_SIZE_LARGE_DP);

        int opacity = PermissionUtils.bubbleIdleOpacityPercent(this);
        opacityStatus.setText(opacity >= PermissionUtils.MAX_IDLE_OPACITY_PERCENT
                ? "항상 선명하게 표시"
                : "사용하지 않을 때 " + opacity + "%로 흐려짐");
    }

    private void onModeChanged(CompoundButton buttonView, boolean isChecked) {
        buttonView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        PermissionUtils.setUseHomeLongPress(this, isChecked);
        updateStatuses();
    }

    private void onBubbleActionChanged(String action) {
        PermissionUtils.setBubbleAction(this, action);
        BubbleService.onBubbleActionChanged(this);
        updateStatuses();
    }

    private void updateStatuses() {
        boolean overlayAllowed = PermissionUtils.canDrawOverlays(this);
        boolean accessibilityEnabled = PermissionUtils.isAccessibilityEnabled(this);
        boolean notificationsAllowed = PermissionUtils.canPostNotifications(this);
        boolean useHomeLongPress = PermissionUtils.useHomeLongPress(this);
        boolean bubbleRunning = BubbleService.isRunning();
        boolean automationActive = PermissionUtils.isAutomationActive(this);
        boolean screenshotAction = PermissionUtils.useScreenshotAction(this);

        if (bubbleRunning && !bubbleStopRequested && !automationActive) {
            PermissionUtils.setAutomationActive(this, true);
            automationActive = true;
        }
        if (!bubbleRunning && automationActive && !bubbleStartRequested) {
            PermissionUtils.setAutomationActive(this, false);
            automationActive = false;
        }
        if (bubbleRunning && automationActive) {
            bubbleStartRequested = false;
        }
        if (!bubbleRunning && !automationActive) {
            bubbleStopRequested = false;
        }
        boolean bubbleEnabled = automationActive
                && (bubbleRunning || bubbleStartRequested)
                && !bubbleStopRequested;

        setStatus(overlayStatus, overlayAllowed ? "허용됨" : "필요", overlayAllowed, false);
        setStatus(accessibilityStatus, accessibilityEnabled ? "켜짐" : "필요", accessibilityEnabled, false);
        setStatus(notificationStatus, notificationsAllowed ? "허용됨" : "필요", notificationsAllowed, false);

        actionStatus.setText(screenshotAction
                ? "버블을 숨긴 뒤 시스템 스크린샷 실행"
                : "Assistant 번역 버튼 자동 실행");
        styleOptionButton(translateActionButton, !screenshotAction);
        styleOptionButton(screenshotActionButton, screenshotAction);

        modeSwitch.setOnCheckedChangeListener(null);
        modeSwitch.setChecked(useHomeLongPress);
        modeSwitch.setOnCheckedChangeListener(this::onModeChanged);
        modeSwitch.setEnabled(!screenshotAction);
        modeSwitch.setAlpha(screenshotAction ? 0.45f : 1f);
        modeStatus.setText(screenshotAction
                ? "스크린샷 모드에서는 사용하지 않음"
                : (useHomeLongPress
                        ? "갤럭시에서 안정적인 실행 방식"
                        : "Assistant 실행 요청 방식"));

        // One button that always does something: start, stop, or lead to the missing permission.
        bubbleActive = bubbleEnabled;
        toggleButton.setText(bubbleEnabled ? "버블 중지" : "버블 시작");
        styleMainButton(toggleButton, !bubbleEnabled);
        testButton.setText(screenshotAction ? "스크린샷 테스트" : "번역 테스트");
        updateAppearanceStatuses();
    }

    private void runActionTest() {
        if (PermissionUtils.useScreenshotAction(this)) {
            if (!ScreenshotController.requestImmediateScreenshot()) {
                Toast.makeText(this, "접근성 서비스를 켜 주세요.", Toast.LENGTH_LONG).show();
            }
            return;
        }
        AssistantTranslateController.requestTranslation(this);
    }

    private void onToggleBubble() {
        if (bubbleActive) {
            shutdownAutomation();
        } else {
            startBubble();
        }
    }

    private void startBubble() {
        if (!PermissionUtils.canDrawOverlays(this)) {
            Toast.makeText(this, "먼저 '다른 앱 위에 표시'를 허용해 주세요.", Toast.LENGTH_LONG).show();
            openOverlaySettings();
            return;
        }
        if (!PermissionUtils.isAccessibilityEnabled(this)) {
            // Both the translate tap and the screenshot depend on the accessibility service.
            openAccessibilitySettings();
            return;
        }
        if (!PermissionUtils.canPostNotifications(this)
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            startAfterNotificationPrompt = true;
            requestNotificationPermission();
            return;
        }
        launchBubble();
    }

    private void launchBubble() {
        try {
            bubbleStartRequested = true;
            bubbleStopRequested = false;
            PermissionUtils.setAutomationActive(this, true);
            BubbleService.start(this);
            updateStatuses();
            // Step out of the way so the bubble can be used on whatever was open before.
            moveTaskToBack(true);
        } catch (RuntimeException error) {
            bubbleStartRequested = false;
            bubbleStopRequested = false;
            PermissionUtils.setAutomationActive(this, false);
            AssistantTranslateController.resetAll();
            AssistantTranslateAccessibilityService.stopConnectedWork();
            Toast.makeText(this, "버블을 시작하지 못했습니다.", Toast.LENGTH_LONG).show();
        }
    }

    private void shutdownAutomation() {
        bubbleStartRequested = false;
        bubbleStopRequested = true;
        stopService(new Intent(this, BubbleService.class));
        PermissionUtils.setAutomationActive(this, false);
        AssistantTranslateController.resetAll();
        AssistantTranslateAccessibilityService.stopConnectedWork();
        updateStatuses();
    }

    private void openOverlaySettings() {
        Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
        );
        startActivity(intent);
    }

    private void openAccessibilitySettings() {
        Toast.makeText(this, "목록에서 '화면 액션 버블 자동 실행'을 켜 주세요.", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
        } else {
            updateStatuses();
        }
    }

    private void configureWindow() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
        }
        window.setStatusBarColor(colorBg);
        window.setNavigationBarColor(colorBg);

        // Dark icons on a light background, light icons in dark mode.
        int flags = nightMode
                ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        window.getDecorView().setSystemUiVisibility(flags);
    }

    private void resolvePalette() {
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        nightMode = uiMode == Configuration.UI_MODE_NIGHT_YES;
        if (!nightMode) {
            return;
        }
        colorBg = 0xFF0F1216;
        colorSurface = 0xFF1A1E25;
        colorChip = 0xFF272C35;
        colorText = 0xFFF1F3F6;
        colorMuted = 0xFF9AA3B2;
        colorLine = 0xFF2A2F38;
        colorAccent = 0xFF3F7FE8;
        colorGoodBg = 0xFF16352A;
        colorGoodText = 0xFF6FD6A2;
        colorNeedBg = 0xFF3D2F10;
        colorNeedText = 0xFFF1BE55;
        colorOffBg = 0xFF272C35;
        colorOffText = 0xFFAEB6C2;
    }

    private void applySystemBarInsets(View view) {
        view.setOnApplyWindowInsetsListener((target, insets) -> {
            int topInset;
            int bottomInset;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                topInset = bars.top;
                bottomInset = bars.bottom;
            } else {
                topInset = insets.getSystemWindowInsetTop();
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            target.setPadding(0, topInset, 0, bottomInset);
            return insets;
        });
    }

    private LinearLayout panel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(
                PermissionUtils.dp(this, 14),
                PermissionUtils.dp(this, 6),
                PermissionUtils.dp(this, 14),
                PermissionUtils.dp(this, 6)
        );
        panel.setBackground(rounded(colorSurface, 8));
        panel.setElevation(PermissionUtils.dp(this, 1));
        return panel;
    }

    private LinearLayout row(String title, String detail, TextView status, Button action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, PermissionUtils.dp(this, 11), 0, PermissionUtils.dp(this, 11));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(0, 0, PermissionUtils.dp(this, 12), 0);
        row.addView(labels, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));

        labels.addView(text(title, 15, colorText, true));
        TextView detailView = text(detail, 12, colorMuted, false);
        detailView.setPadding(0, PermissionUtils.dp(this, 2), 0, 0);
        labels.addView(detailView);

        row.addView(status);

        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                PermissionUtils.dp(this, 62),
                PermissionUtils.dp(this, 36)
        );
        actionParams.leftMargin = PermissionUtils.dp(this, 8);
        row.addView(action, actionParams);
        return row;
    }

    private View separator() {
        View view = new View(this);
        view.setBackgroundColor(colorLine);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
        ));
        return view;
    }

    private TextView sectionLabel(String value) {
        TextView label = text(value, 12, colorMuted, true);
        label.setPadding(0, 0, 0, PermissionUtils.dp(this, 8));
        return label;
    }

    private TextView statusPill() {
        TextView view = text("", 12, colorGoodText, true);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(PermissionUtils.dp(this, 58));
        view.setPadding(
                PermissionUtils.dp(this, 9),
                PermissionUtils.dp(this, 5),
                PermissionUtils.dp(this, 9),
                PermissionUtils.dp(this, 5)
        );
        return view;
    }

    private void setStatus(TextView view, String value, boolean active, boolean offState) {
        view.setText(value);
        int bg = active ? colorGoodBg : (offState ? colorOffBg : colorNeedBg);
        int fg = active ? colorGoodText : (offState ? colorOffText : colorNeedText);
        view.setTextColor(fg);
        view.setBackground(rounded(bg, 8));
    }

    private Button smallButton(String label, View.OnClickListener listener) {
        Button button = baseButton(label, listener);
        button.setTextColor(colorText);
        button.setTextSize(13);
        button.setBackground(rounded(colorChip, 8));
        return button;
    }

    private Button optionButton(String label, View.OnClickListener listener) {
        Button button = baseButton(label, listener);
        button.setTextSize(14);
        button.setMinHeight(PermissionUtils.dp(this, 42));
        return button;
    }

    private void styleOptionButton(Button button, boolean selected) {
        button.setTextColor(selected ? Color.WHITE : colorText);
        button.setBackground(rounded(selected ? colorAccent : colorChip, 8));
        button.setElevation(selected ? PermissionUtils.dp(this, 1) : 0);
    }

    private Button mainButton(String label, boolean primary, View.OnClickListener listener) {
        Button button = baseButton(label, listener);
        button.setTextSize(15);
        button.setMinHeight(PermissionUtils.dp(this, 48));
        styleMainButton(button, primary);
        return button;
    }

    private void styleMainButton(Button button, boolean primary) {
        button.setTextColor(primary ? Color.WHITE : colorText);
        button.setBackground(rounded(primary ? colorAccent : colorSurface, 8));
        button.setElevation(primary ? PermissionUtils.dp(this, 2) : 0);
    }

    private Button baseButton(String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(
                PermissionUtils.dp(this, 10),
                0,
                PermissionUtils.dp(this, 10),
                0
        );
        button.setOnClickListener(view -> {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            listener.onClick(view);
        });
        return button;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(sp);
        textView.setTextColor(color);
        textView.setIncludeFontPadding(true);
        if (bold) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return textView;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(PermissionUtils.dp(this, radiusDp));
        return drawable;
    }

    private void addTopMargin(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = PermissionUtils.dp(this, topDp);
        parent.addView(child, params);
    }
}
