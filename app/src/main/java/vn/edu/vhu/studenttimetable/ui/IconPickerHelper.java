package vn.edu.vhu.studenttimetable.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.model.Subject;

/**
 * Bộ chọn Icon phân theo 4 nhóm: Biểu cảm, Con vật, Hoa lá, Đồ vật.
 * Dùng LinearLayout theo hàng 5 cột để hiển thị ổn định trên mọi phiên bản Android.
 */
public class IconPickerHelper {

    public interface OnIconSelectedListener {
        void onIconSelected(String iconCode);
    }

    private static final int COLUMNS = 5;

    private static final String[] CATEGORY_LABELS = {
            "😊 Biểu cảm",
            "🐾 Con vật",
            "🌸 Hoa lá",
            "🎒 Đồ vật"
    };

    private static final String[][] CATEGORY_ICONS = {
            // 0: Biểu cảm
            {"happy", "laugh", "love_face", "cool", "sad", "cry", "angry", "surprised", "sleepy", "dizzy"},
            // 1: Con vật
            {"cat", "bear", "dog", "rabbit", "panda", "fox", "owl", "dolphin", "butterfly", "unicorn"},
            // 2: Hoa lá & Thiên nhiên
            {"flower", "sunflower", "rose", "clover", "leaf", "rainbow", "sun", "moon"},
            // 3: Đồ vật & Học tập
            {
                    "book", "laptop", "flask", "music", "palette", "globe",
                    "abacus", "ball", "star", "atom", "dna", "ruler",
                    "pencil", "microscope", "graduation", "brain", "chart", "history",
                    "rocket", "heart", "coffee"
            }
    };

    private final Context context;
    private final LinearLayout container;
    private final OnIconSelectedListener listener;

    private final List<TextView> categoryChips = new ArrayList<>();
    private LinearLayout rowsContainer;

    private int currentCategoryIndex = 0;
    private String selectedIconCode = "none";

    public IconPickerHelper(Context context, LinearLayout container, OnIconSelectedListener listener) {
        this.context = context;
        this.container = container;
        this.listener = listener;
        setupUI();
    }

    public void setSelectedIconCode(String iconCode) {
        this.selectedIconCode = (iconCode == null || iconCode.trim().isEmpty()) ? "none" : iconCode;
        if (!"none".equalsIgnoreCase(this.selectedIconCode)) {
            for (int c = 0; c < CATEGORY_ICONS.length; c++) {
                for (String code : CATEGORY_ICONS[c]) {
                    if (code.equalsIgnoreCase(this.selectedIconCode)) {
                        currentCategoryIndex = c;
                        break;
                    }
                }
            }
        }
        updateCategoryChipsUI();
        renderCategoryIcons();
    }

    private void setupUI() {
        if (container == null) return;
        container.removeAllViews();
        container.setOrientation(LinearLayout.VERTICAL);

        // 1. Horizontal Category Tabs
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(HorizontalScrollView.OVER_SCROLL_NEVER);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        scroll.setLayoutParams(scrollLp);

        LinearLayout chipRow = new LinearLayout(context);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(chipRow);

        categoryChips.clear();
        int chipPadH = dpToPx(13);
        int chipPadV = dpToPx(7);
        int chipMarginEnd = dpToPx(8);

        for (int i = 0; i < CATEGORY_LABELS.length; i++) {
            final int catIdx = i;
            TextView chip = new TextView(context);
            chip.setText(CATEGORY_LABELS[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setPadding(chipPadH, chipPadV, chipPadH, chipPadV);
            chip.setClickable(true);
            chip.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (i < CATEGORY_LABELS.length - 1) {
                lp.setMarginEnd(chipMarginEnd);
            }
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                currentCategoryIndex = catIdx;
                updateCategoryChipsUI();
                renderCategoryIcons();
            });

            categoryChips.add(chip);
            chipRow.addView(chip);
        }

        container.addView(scroll);

        // 2. Rows container (5-column rows using LinearLayout weights)
        rowsContainer = new LinearLayout(context);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowsLp.topMargin = dpToPx(10);
        rowsContainer.setLayoutParams(rowsLp);
        container.addView(rowsContainer);

        updateCategoryChipsUI();
        renderCategoryIcons();
    }

    private void updateCategoryChipsUI() {
        for (int i = 0; i < categoryChips.size(); i++) {
            TextView chip = categoryChips.get(i);
            boolean active = (i == currentCategoryIndex);
            chip.setBackgroundResource(active ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
            chip.setTextColor(ContextCompat.getColor(
                    context,
                    active ? R.color.white : R.color.text_secondary
            ));
        }
    }

    private void renderCategoryIcons() {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();

        String[] catIcons = CATEGORY_ICONS[currentCategoryIndex];
        String[] displayCodes = new String[catIcons.length + 1];
        displayCodes[0] = "none";
        System.arraycopy(catIcons, 0, displayCodes, 1, catIcons.length);

        int tileHeight = dpToPx(56);
        int imgSize = dpToPx(38);
        int gap = dpToPx(4);

        int total = displayCodes.length;
        int rowCount = (total + COLUMNS - 1) / COLUMNS;

        for (int r = 0; r < rowCount; r++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setWeightSum(COLUMNS);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (r > 0) {
                rowLp.topMargin = dpToPx(8);
            }
            row.setLayoutParams(rowLp);

            for (int c = 0; c < COLUMNS; c++) {
                int idx = r * COLUMNS + c;
                LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, tileHeight, 1f);
                cellLp.setMargins(c == 0 ? 0 : gap, 0, c == COLUMNS - 1 ? 0 : gap, 0);

                if (idx < total) {
                    final String code = displayCodes[idx];
                    FrameLayout tile = new FrameLayout(context);
                    tile.setLayoutParams(cellLp);
                    boolean isSelected = code.equalsIgnoreCase(selectedIconCode);
                    tile.setBackgroundResource(isSelected ? R.drawable.bg_icon_item_selected : R.drawable.bg_icon_item);
                    tile.setClickable(true);
                    tile.setFocusable(true);

                    if ("none".equals(code)) {
                        TextView tvNone = new TextView(context);
                        tvNone.setText("Aa");
                        tvNone.setTextColor(ContextCompat.getColor(context, R.color.primary_blue));
                        tvNone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
                        tvNone.setTypeface(null, Typeface.BOLD);
                        FrameLayout.LayoutParams tvLp = new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER
                        );
                        tile.addView(tvNone, tvLp);
                    } else {
                        ImageView iv = new ImageView(context);
                        iv.setImageResource(Subject.getIconDrawableRes(code));
                        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(imgSize, imgSize, Gravity.CENTER);
                        tile.addView(iv, ivLp);
                    }

                    tile.setOnClickListener(v -> {
                        selectedIconCode = code;
                        renderCategoryIcons();
                        if (listener != null) {
                            listener.onIconSelected(code);
                        }
                    });
                    row.addView(tile);
                } else {
                    // Ô trống giữ đều lưới 5 cột
                    View spacer = new View(context);
                    spacer.setLayoutParams(cellLp);
                    row.addView(spacer);
                }
            }

            rowsContainer.addView(row);
        }
    }

    private int dpToPx(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                context.getResources().getDisplayMetrics()
        );
    }
}
