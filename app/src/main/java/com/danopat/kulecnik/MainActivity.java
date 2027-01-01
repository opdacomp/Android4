package com.danopat.kulecnik;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // --- NASTAVENÍ VZHLEDU RÁMEČKŮ A PÍSMA ---
    private static final String COLOR_BORDER_ACTIVE = "#FFCA28";   // Žlutý rámeček aktivního hráče
    private static final String COLOR_BORDER_INACTIVE = "#2196F3"; // Modrý rámeček neaktivního hráče
    private static final String COLOR_BORDER_INNINGS = "#2196F3";  // Modrý rámeček náběhů
    private static final String COLOR_BORDER_BUTTON = "#FFFFFF";   // Bílý rámeček kolem tlačítek
    private static final String COLOR_BORDER_BAR_ITEM = "#2196F3"; // Modrý rámeček pro displeje Čas, Sazba, Cena
    private static final String COLOR_MENU_BG = "#050050";         // Tmavé pozadí tlačítka Menu

    private static final int STROKE_WIDTH_PLAYER_DP = 3;   // Oba hráči 3 dp
    private static final int STROKE_WIDTH_INNINGS_DP = 2;  // Náběhy 2 dp
    private static final int STROKE_WIDTH_BUTTON_DP = 2;   // Kulatá tlačítka 2 dp
    private static final int STROKE_WIDTH_BAR_ITEM_DP = 1; // Menu, 000, Konec hry, Čas, Sazba, Cena 1 dp

    private static final int CORNER_RADIUS_PLAYER_DP = 16;   // Zaoblení rohů hráčů
    private static final int CORNER_RADIUS_INNINGS_DP = 8;   // Menší rohy u náběhů
    private static final int CORNER_RADIUS_BAR_ITEM_DP = 10; // Stejné rohy pro Menu, 000, Konec hry, Čas, Sazba, Cena

    private static final float LABEL_TEXT_SIZE_DP = 24f;   // Velikost písma popisků (Hráč 1, Hráč 2, Náběhy)
    private static final float BAR_TEXT_SIZE_DP = 20f;     // Velikost písma ve spodní liště (Čas, Sazba, Cena, Konec hry, 000, Menu)

    private int score1 = 0, score2 = 0, innings = 1, activePlayer = 1;
    private boolean isMinusMode = false, isGameOver = false, wasScoreReset = false, isControlsLocked = false;
    private long elapsedHalfSeconds = 0;

    private int hourlyRate, maxInnings, maxScore;
    private String savedPassword;
    private SharedPreferences prefs;

    private TextView tvPlayer1Label, tvPlayer2Label, tvInningsLabel, tvScore1, tvScore2, tvInnings;
    private TextView tvTime, tvRate, tvPrice;
    private Button btnAdd1, btnAdd2, btnAdd10, btnAdd20, btnMinus, btnAddCustom, btnSwitchPlayer, btnReset;
    private Button btnSettings, btnGameOver;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isGameOver) {
                elapsedHalfSeconds++;
                updateTimeAndPrice();
                timerHandler.postDelayed(this, 500);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("kulecnik_prefs", MODE_PRIVATE);
        hourlyRate = prefs.getInt("hourly_rate", 100);
        maxInnings = prefs.getInt("max_innings", 99);
        maxScore = prefs.getInt("max_score", 999);
        savedPassword = prefs.getString("app_password", "1234");

        initViews();

        ImageView splash = findViewById(R.id.splashImage);
        LinearLayout mainLayout = findViewById(R.id.mainLayout);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            splash.setVisibility(View.GONE);
            mainLayout.setVisibility(View.VISIBLE);
            timerHandler.postDelayed(timerRunnable, 500);
        }, 3000);

        updateUI();
    }

    private void initViews() {
        tvPlayer1Label = findViewById(R.id.tvPlayer1Label);
        tvPlayer2Label = findViewById(R.id.tvPlayer2Label);
        tvInningsLabel = findViewById(R.id.tvInningsLabel);
        tvScore1 = findViewById(R.id.tvScore1);
        tvScore2 = findViewById(R.id.tvScore2);
        tvInnings = findViewById(R.id.tvInnings);
        tvTime = findViewById(R.id.tvTime);
        tvRate = findViewById(R.id.tvRate);
        tvPrice = findViewById(R.id.tvPrice);

        btnSwitchPlayer = findViewById(R.id.btnSwitchPlayer);
        btnAdd1 = findViewById(R.id.btnAdd1);
        btnAdd2 = findViewById(R.id.btnAdd2);
        btnAdd10 = findViewById(R.id.btnAdd10);
        btnAdd20 = findViewById(R.id.btnAdd20);
        btnMinus = findViewById(R.id.btnMinus);
        btnAddCustom = findViewById(R.id.btnAddCustom);
        btnReset = findViewById(R.id.btnReset);
        btnSettings = findViewById(R.id.btnSettings);
        btnGameOver = findViewById(R.id.btnGameOver);

        // Stejná velikost písma 24 dp pro Hráč 1, Hráč 2 i Náběhy
        tvPlayer1Label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, LABEL_TEXT_SIZE_DP);
        tvPlayer2Label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, LABEL_TEXT_SIZE_DP);
        if (tvInningsLabel != null) {
            tvInningsLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, LABEL_TEXT_SIZE_DP);
        }

        // Stejná velikost písma 20 dp pro displeje a tlačítka ve spodní liště
        tvTime.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);
        tvRate.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);
        tvPrice.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);
        btnGameOver.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);
        btnReset.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);
        btnSettings.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BAR_TEXT_SIZE_DP);

        // Zvětšení znaků + a - na 1,5násobek (50 sp)
        btnMinus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 50f);
        btnAddCustom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 50f);

        btnSwitchPlayer.setOnClickListener(v -> {
            if (isMinusMode) {
                innings = Math.max(1, innings - 1);
                isMinusMode = false;
                isControlsLocked = false;
            } else {
                boolean limitReached = (innings >= maxInnings) || (score1 >= maxScore) || (score2 >= maxScore);
                if (activePlayer == 1) {
                    activePlayer = 2;
                } else if (!limitReached) {
                    activePlayer = 1;
                    innings++;
                } else {
                    // Pokus o přepnutí z hráče 2 na hráče 1 po dosažení limitu uzamkne tlačítka
                    isControlsLocked = true;
                }
            }
            updateUI();
        });

        btnAdd1.setOnClickListener(v -> addPoints(1));
        btnAdd2.setOnClickListener(v -> addPoints(2));
        btnAdd10.setOnClickListener(v -> addPoints(10));
        btnAdd20.setOnClickListener(v -> addPoints(20));

        btnMinus.setOnClickListener(v -> {
            isMinusMode = !isMinusMode;
            updateUI();
        });

        btnAddCustom.setOnClickListener(v -> promptCustomPoints());

        btnReset.setOnClickListener(v -> confirmReset());
        btnGameOver.setOnClickListener(v -> confirmGameOver());
        btnSettings.setOnClickListener(v -> showSettingsMenu());
    }

    private void promptCustomPoints() {
        promptNumber("Přičíst body (0–" + maxScore + ")", 0, 0, maxScore, true, val -> {
            if (activePlayer == 1) {
                score1 = Math.max(0, Math.min(maxScore, score1 + val));
            } else {
                score2 = Math.max(0, Math.min(maxScore, score2 + val));
            }
            updateUI();
        });
    }

    private void addPoints(int value) {
        int delta = isMinusMode ? -value : value;
        if (activePlayer == 1) {
            score1 = Math.max(0, Math.min(maxScore, score1 + delta));
        } else {
            score2 = Math.max(0, Math.min(maxScore, score2 + delta));
        }
        if (isMinusMode) {
            isMinusMode = false;
            isControlsLocked = false;
        }
        updateUI();
    }

    private void updateUI() {
        tvScore1.setText(String.valueOf(score1));
        tvScore2.setText(String.valueOf(score2));
        tvInnings.setText(String.valueOf(innings));
        tvRate.setText(hourlyRate + " Kč/h");

        boolean limitReached = (innings >= maxInnings) || (score1 >= maxScore) || (score2 >= maxScore);
        if (!limitReached) {
            isControlsLocked = false;
        }
        boolean buttonsEnabled = !isControlsLocked || isMinusMode;

        int bgColor = limitReached ? Color.parseColor("#B71C1C") : Color.parseColor("#050C17");
        int boxFill = Color.parseColor("#050C17");
        int inningsStroke = Color.parseColor(COLOR_BORDER_INNINGS);

        // Rámečky kolem skóre (aktivní žlutý, neaktivní modrý, oba 3 dp) a náběhů (modrý, 2 dp, menší rohy)
        int stroke1 = Color.parseColor(activePlayer == 1 ? COLOR_BORDER_ACTIVE : COLOR_BORDER_INACTIVE);
        int stroke2 = Color.parseColor(activePlayer == 2 ? COLOR_BORDER_ACTIVE : COLOR_BORDER_INACTIVE);

        tvScore1.setBackground(createBoxBackground(bgColor, stroke1, STROKE_WIDTH_PLAYER_DP, CORNER_RADIUS_PLAYER_DP));
        tvScore2.setBackground(createBoxBackground(bgColor, stroke2, STROKE_WIDTH_PLAYER_DP, CORNER_RADIUS_PLAYER_DP));
        tvInnings.setBackground(createBoxBackground(boxFill, inningsStroke, STROKE_WIDTH_INNINGS_DP, CORNER_RADIUS_INNINGS_DP));

        // Displeje Čas, Cena, Sazba: modrý rámeček 1 dp, rohy 10 dp
        int barStroke = Color.parseColor(COLOR_BORDER_BAR_ITEM);
        tvTime.setBackground(createBoxBackground(boxFill, barStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));
        tvPrice.setBackground(createBoxBackground(boxFill, barStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));
        tvRate.setBackground(createBoxBackground(boxFill, barStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));

        // Tlačítka Konec hry, 000 a Menu: bílý rámeček 1 dp, rohy 10 dp
        int whiteStroke = Color.parseColor(COLOR_BORDER_BUTTON);
        int gameOverFill = Color.parseColor("#1565C0");
        int resetFill = Color.parseColor("#1C1C1C");
        int menuDarkFill = Color.parseColor(COLOR_MENU_BG);

        btnGameOver.setBackground(createBoxBackground(gameOverFill, whiteStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));
        btnReset.setBackground(createBoxBackground(resetFill, whiteStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));
        btnSettings.setBackground(createBoxBackground(menuDarkFill, whiteStroke, STROKE_WIDTH_BAR_ITEM_DP, CORNER_RADIUS_BAR_ITEM_DP));

        // Zvýraznění barvy a tučnosti aktivního hráče (velikost zůstává 24 dp)
        if (activePlayer == 1) {
            tvPlayer1Label.setTextColor(Color.parseColor("#FFD54F"));
            tvPlayer1Label.setTypeface(null, Typeface.BOLD);

            tvPlayer2Label.setTextColor(Color.parseColor("#90A4AE"));
            tvPlayer2Label.setTypeface(null, Typeface.NORMAL);
        } else {
            tvPlayer1Label.setTextColor(Color.parseColor("#90A4AE"));
            tvPlayer1Label.setTypeface(null, Typeface.NORMAL);

            tvPlayer2Label.setTextColor(Color.parseColor("#FFD54F"));
            tvPlayer2Label.setTypeface(null, Typeface.BOLD);
        }

        // Kulatá tlačítka s rámečkem 2 dp
        int disabledBg = Color.parseColor("#616161");
        int disabledText = Color.parseColor("#BDBDBD");

        int switchBg = buttonsEnabled ? Color.parseColor("#1565C0") : disabledBg;
        int btnColor = buttonsEnabled ? (isMinusMode ? Color.parseColor("#D32F2F") : Color.parseColor("#2E7D32")) : disabledBg;
        int btnTextColor = buttonsEnabled ? Color.WHITE : disabledText;
        String prefix = isMinusMode ? "-" : "";

        btnSwitchPlayer.setEnabled(buttonsEnabled);
        btnSwitchPlayer.setBackground(createCircleBackground(switchBg, whiteStroke, STROKE_WIDTH_BUTTON_DP));
        btnSwitchPlayer.setTextColor(btnTextColor);

        Button[] addButtons = {btnAdd1, btnAdd2, btnAdd10, btnAdd20};
        String[] addValues = {"1", "2", "10", "20"};
        for (int i = 0; i < addButtons.length; i++) {
            addButtons[i].setEnabled(buttonsEnabled);
            addButtons[i].setBackground(createCircleBackground(btnColor, whiteStroke, STROKE_WIDTH_BUTTON_DP));
            addButtons[i].setTextColor(btnTextColor);
            addButtons[i].setText(prefix + addValues[i]);
        }

        int minusColor = isMinusMode ? Color.parseColor("#FFA000") : Color.parseColor("#6A1B9A");
        btnMinus.setBackground(createCircleBackground(minusColor, whiteStroke, STROKE_WIDTH_BUTTON_DP));

        boolean customEnabled = buttonsEnabled && !isMinusMode;
        int customBg = customEnabled ? Color.parseColor("#1B5E20") : disabledBg;
        int customTextColor = customEnabled ? Color.WHITE : disabledText;
        btnAddCustom.setEnabled(customEnabled);
        btnAddCustom.setBackground(createCircleBackground(customBg, whiteStroke, STROKE_WIDTH_BUTTON_DP));
        btnAddCustom.setTextColor(customTextColor);
        btnAddCustom.setText("+");

        updateTimeAndPrice();
    }

    private GradientDrawable createBoxBackground(int fillColor, int strokeColor, int strokeWidthDp, int cornerRadiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        float density = getResources().getDisplayMetrics().density;
        drawable.setStroke(Math.max(1, Math.round(strokeWidthDp * density)), strokeColor);
        drawable.setCornerRadius(cornerRadiusDp * density);
        return drawable;
    }

    private GradientDrawable createCircleBackground(int fillColor, int strokeColor, int strokeWidthDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(fillColor);
        float density = getResources().getDisplayMetrics().density;
        drawable.setStroke(Math.max(1, Math.round(strokeWidthDp * density)), strokeColor);
        return drawable;
    }

    // --- POMOCNÉ METODY PRO SJEDNOCENÉ ZAOBLENÉ DIALOGY A VLASTNÍ KLÁVESNICI ---

    private LinearLayout createDialogContainer() {
        float density = getResources().getDisplayMetrics().density;
        int padH = (int) (24 * density);
        int padV = (int) (20 * density);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(padH, padV, padH, padV);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        container.setBackground(createBoxBackground(
                Color.parseColor("#050C17"),
                Color.parseColor(COLOR_BORDER_INACTIVE),
                1,
                20
        ));
        return container;
    }

    private TextView createDialogTitle(String text) {
        float density = getResources().getDisplayMetrics().density;
        TextView tvTitle = new TextView(this);
        tvTitle.setText(text);
        tvTitle.setTextColor(Color.parseColor("#FFD54F"));
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setSingleLine(true);
        tvTitle.setPadding(0, 0, 0, (int) (14 * density));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.CENTER_HORIZONTAL;
        tvTitle.setLayoutParams(params);
        return tvTitle;
    }

    private Button createDialogButton(String text, int fillColor) {
        float density = getResources().getDisplayMetrics().density;
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setSingleLine(true);
        btn.setAllCaps(false);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        btn.setMinHeight(0);
        btn.setMinimumHeight(0);
        btn.setPadding((int) (20 * density), (int) (10 * density), (int) (20 * density), (int) (10 * density));
        btn.setBackground(createBoxBackground(
                fillColor,
                Color.parseColor(COLOR_BORDER_BUTTON),
                1,
                CORNER_RADIUS_BAR_ITEM_DP
        ));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btn.setLayoutParams(params);
        return btn;
    }

    private EditText createDialogInput(String hint, int inputType, int maxDigits) {
        float density = getResources().getDisplayMetrics().density;
        EditText input = new EditText(this);
        if (hint != null) input.setHint(hint);
        input.setHintTextColor(Color.parseColor("#90A4AE"));
        input.setTextColor(Color.WHITE);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        input.setGravity(Gravity.CENTER);
        input.setSingleLine(true);
        input.setInputType(inputType);
        input.setShowSoftInputOnFocus(false); // Potlačení systémové klávesnice
        input.setPadding((int) (16 * density), (int) (12 * density), (int) (16 * density), (int) (12 * density));
        input.setBackground(createBoxBackground(
                Color.parseColor("#0A192F"),
                Color.parseColor(COLOR_BORDER_INACTIVE),
                1,
                CORNER_RADIUS_BAR_ITEM_DP
        ));

        int width = ViewGroup.LayoutParams.WRAP_CONTENT;
        if (maxDigits > 0) {
            input.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            input.setFilters(new InputFilter[]{
                    new InputFilter.LengthFilter(maxDigits)
            });
            StringBuilder sample = new StringBuilder();
            for (int i = 0; i < maxDigits; i++) {
                sample.append("8");
            }
            float textWidth = input.getPaint().measureText(sample.toString());
            width = (int) Math.ceil(textWidth) + (int) (40 * density);
        } else if (hint != null) {
            float hintWidth = input.getPaint().measureText(hint);
            width = (int) Math.ceil(hintWidth) + (int) (48 * density);
        } else {
            input.setMinEms(6);
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                width,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.bottomMargin = (int) (12 * density);
        input.setLayoutParams(params);
        return input;
    }

    // Sdílená vestavěná číselná klávesnice pro všechna vstupní pole
    private LinearLayout createNumericKeyboard(EditText[] inputs, Runnable onEnter, Runnable onCancel) {
        float density = getResources().getDisplayMetrics().density;
        int keyHeight = (int) (40 * density);
        int keyMargin = (int) (5 * density);
        int kbPadding = (int) (10 * density);

        final EditText[] activeInput = new EditText[]{inputs[0]};

        // Zvýraznění aktivního vstupního pole
        Runnable updateFocusBorder = () -> {
            for (EditText ed : inputs) {
                boolean isFocused = (ed == activeInput[0]);
                ed.setBackground(createBoxBackground(
                        Color.parseColor("#0A192F"),
                        Color.parseColor(isFocused ? COLOR_BORDER_ACTIVE : COLOR_BORDER_INACTIVE),
                        isFocused ? 2 : 1,
                        CORNER_RADIUS_BAR_ITEM_DP
                ));
            }
        };

        for (EditText ed : inputs) {
            ed.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    activeInput[0] = ed;
                    updateFocusBorder.run();
                }
            });
            ed.setOnClickListener(v -> {
                activeInput[0] = ed;
                ed.requestFocus();
                updateFocusBorder.run();
            });
        }
        inputs[0].requestFocus();
        updateFocusBorder.run();

        // Celá klávesnice v rámečku s kulatými rohy tloušťky 1 dp
        LinearLayout kbContainer = new LinearLayout(this);
        kbContainer.setOrientation(LinearLayout.VERTICAL);
        kbContainer.setGravity(Gravity.CENTER_HORIZONTAL);
        kbContainer.setPadding(kbPadding, kbPadding, kbPadding, kbPadding);
        kbContainer.setBackground(createBoxBackground(
                Color.parseColor("#0A192F"),
                Color.parseColor(COLOR_BORDER_INACTIVE),
                1,
                14
        ));
        LinearLayout.LayoutParams kbParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        kbParams.gravity = Gravity.CENTER_HORIZONTAL;
        kbParams.topMargin = (int) (4 * density);
        kbContainer.setLayoutParams(kbParams);

        String[][] rows = {
                {"1", "2", "3", "4", "5"},
                {"6", "7", "8", "9", "0"},
                {"Potvrď", "Smaž", "Zrušit"}
        };

        for (int r = 0; r < rows.length; r++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (r < rows.length - 1) {
                rowParams.bottomMargin = (int) (6 * density);
            }
            rowLayout.setLayoutParams(rowParams);

            String[] keys = rows[r];
            for (int c = 0; c < keys.length; c++) {
                final String label = keys[c];
                Button keyBtn = new Button(this);
                keyBtn.setText(label);
                keyBtn.setTextColor(Color.WHITE);
                keyBtn.setAllCaps(false);
                keyBtn.setSingleLine(true);
                keyBtn.setTypeface(null, Typeface.BOLD);
                keyBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, r < 2 ? 28 : 24);
                keyBtn.setIncludeFontPadding(false);
                keyBtn.setGravity(Gravity.CENTER);
                keyBtn.setMinWidth(0);
                keyBtn.setMinimumWidth(0);
                keyBtn.setMinHeight(0);
                keyBtn.setMinimumHeight(0);
                keyBtn.setPadding((int) (8 * density), 0, (int) (8 * density), 0);

                int fillColor = Color.parseColor("#1565C0");
                if ("Potvrď".equals(label)) {
                    fillColor = Color.parseColor("#2E7D32");
                } else if ("Smaž".equals(label)) {
                    fillColor = Color.parseColor("#6A1B9A");
                } else if ("Zrušit".equals(label)) {
                    fillColor = Color.parseColor("#B71C1C");
                }

                keyBtn.setBackground(createBoxBackground(
                        fillColor,
                        Color.parseColor(COLOR_BORDER_BUTTON),
                        1,
                        8
                ));

                LinearLayout.LayoutParams btnParams;
                if (r < 2) {
                    int numWidth = (int) (64 * density);
                    btnParams = new LinearLayout.LayoutParams(numWidth, keyHeight);
                } else {
                    btnParams = new LinearLayout.LayoutParams(0, keyHeight, 1f);
                }

                if (c < keys.length - 1) {
                    btnParams.rightMargin = keyMargin;
                }
                keyBtn.setLayoutParams(btnParams);

                keyBtn.setOnClickListener(v -> {
                    EditText target = activeInput[0];
                    if ("Potvrď".equals(label)) {
                        int currentIdx = -1;
                        for (int idx = 0; idx < inputs.length; idx++) {
                            if (inputs[idx] == target) {
                                currentIdx = idx;
                                break;
                            }
                        }
                        if (currentIdx >= 0 && currentIdx < inputs.length - 1) {
                            inputs[currentIdx + 1].requestFocus();
                            activeInput[0] = inputs[currentIdx + 1];
                            updateFocusBorder.run();
                        } else if (onEnter != null) {
                            onEnter.run();
                        }
                    } else if ("Smaž".equals(label)) {
                        Editable text = target.getText();
                        int len = text.length();
                        if (len > 0) {
                            text.delete(len - 1, len);
                        }
                    } else if ("Zrušit".equals(label)) {
                        if (onCancel != null) {
                            onCancel.run();
                        }
                    } else {
                        target.getText().append(label);
                    }
                });

                rowLayout.addView(keyBtn);
            }
            kbContainer.addView(rowLayout);
        }

        return kbContainer;
    }

    private Dialog showCustomDialog(View view, boolean cancelable) {
        return showCustomDialog(view, cancelable, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private Dialog showCustomDialog(View view, boolean cancelable, int widthPx, int heightPx) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(view);
        dialog.setCancelable(cancelable);
        dialog.setCanceledOnTouchOutside(cancelable);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(widthPx, heightPx);
            dialog.getWindow().setGravity(Gravity.CENTER);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        dialog.show();
        return dialog;
    }

    private void showConfirmDialog(String title, String message, String positiveText, int positiveColor, Runnable onConfirm) {
        float density = getResources().getDisplayMetrics().density;
        LinearLayout container = createDialogContainer();

        TextView tvTitle = createDialogTitle(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        tvTitle.setPadding(0, 0, 0, (int) (12 * density));
        container.addView(tvTitle);

        TextView tvMsg = new TextView(this);
        tvMsg.setText(message);
        tvMsg.setTextColor(Color.WHITE);
        tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setPadding(0, 0, 0, (int) (20 * density));
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        msgParams.gravity = Gravity.CENTER_HORIZONTAL;
        tvMsg.setLayoutParams(msgParams);
        container.addView(tvMsg);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);
        btnRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        Button btnCancel = createDialogButton("Zrušit", Color.parseColor("#1C1C1C"));
        LinearLayout.LayoutParams cancelParams = (LinearLayout.LayoutParams) btnCancel.getLayoutParams();
        cancelParams.rightMargin = (int) (16 * density);
        btnCancel.setLayoutParams(cancelParams);

        Button btnOk = createDialogButton(positiveText, positiveColor);

        btnRow.addView(btnCancel);
        btnRow.addView(btnOk);
        container.addView(btnRow);

        Dialog dialog = showCustomDialog(container, true);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnOk.setOnClickListener(v -> {
            dialog.dismiss();
            onConfirm.run();
        });
    }

    private void updateTimeAndPrice() {
        long seconds = elapsedHalfSeconds / 2;
        String sep = (elapsedHalfSeconds % 2 == 0) ? ":" : " ";
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        tvTime.setText(String.format(Locale.getDefault(), "Čas: %d%s%02d", h, sep, m));

        int price = (int) Math.round((seconds / 3600.0) * hourlyRate);
        tvPrice.setText("Cena: " + price + " Kč");
    }

    // Kompletní reset při stisku "Nová hra" na obrazovce Konec hry
    private void resetGame() {
        score1 = 0; score2 = 0; innings = 1; activePlayer = 1;
        elapsedHalfSeconds = 0; isMinusMode = false; isGameOver = false;
        wasScoreReset = false; isControlsLocked = false;
        timerHandler.removeCallbacks(timerRunnable);
        timerHandler.postDelayed(timerRunnable, 500);
        updateUI();
    }

    // Reset pouze skóre a náběhů při stisku tlačítka "000" (čas a cena běží dál)
    private void resetScoreAndInnings() {
        score1 = 0;
        score2 = 0;
        innings = 1;
        activePlayer = 1;
        isMinusMode = false;
        wasScoreReset = true;
        isControlsLocked = false;
        updateUI();
    }

    private void confirmReset() {
        showConfirmDialog(
                "Vynulovat hru",
                "Opravdu chcete vynulovat skóre a náběhy?",
                "Ano",
                Color.parseColor("#D32F2F"),
                this::resetScoreAndInnings
        );
    }

    private void confirmGameOver() {
        showConfirmDialog(
                "Ukončit hru",
                "Opravdu chcete ukončit hru a zobrazit vyúčtování?",
                "Ano",
                Color.parseColor("#1565C0"),
                this::showGameOverSummary
        );
    }

    private void confirmExitApp() {
        showConfirmDialog(
                "Ukončit aplikaci",
                "Opravdu chcete ukončit aplikaci?",
                "Ano",
                Color.parseColor("#D32F2F"),
                this::finishAffinity
        );
    }

    private void showGameOverSummary() {
        isGameOver = true;
        long seconds = elapsedHalfSeconds / 2;
        String timeStr = String.format(Locale.getDefault(), "%d:%02d", seconds / 3600, (seconds % 3600) / 60);
        int price = (int) Math.round((seconds / 3600.0) * hourlyRate);

        SpannableStringBuilder message = new SpannableStringBuilder();

        // Skóre zobrazíme jen tehdy, pokud nedošlo k vynulování přes "000"
        if (!wasScoreReset) {
            String s1 = String.valueOf(score1);
            String s2 = String.valueOf(score2);
            String scoreLine = "Skóre: " + s1 + " : " + s2;

            message.append(scoreLine);

            // Zvětšení celého řádku se skóre 2x
            message.setSpan(new RelativeSizeSpan(2.0f), 0, scoreLine.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            // Žlutá barva a tučné písmo pro skóre hráče 1
            int startS1 = "Skóre: ".length();
            int endS1 = startS1 + s1.length();
            message.setSpan(new ForegroundColorSpan(Color.parseColor("#FFCA28")), startS1, endS1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            message.setSpan(new StyleSpan(Typeface.BOLD), startS1, endS1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            // Žlutá barva a tučné písmo pro skóre hráče 2
            int startS2 = endS1 + " : ".length();
            int endS2 = startS2 + s2.length();
            message.setSpan(new ForegroundColorSpan(Color.parseColor("#FFCA28")), startS2, endS2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            message.setSpan(new StyleSpan(Typeface.BOLD), startS2, endS2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            message.append("\n");
        }

        // Náběhy zobrazíme jen tehdy, pokud nedošlo k vynulování přes "000"
        int startStats = message.length();
        if (!wasScoreReset) {
            String inningsStr = String.valueOf(innings);
            message.append("Náběhy: ");
            int startInningsNum = message.length();
            message.append(inningsStr);
            int endInningsNum = message.length();
            message.append("     ");

            message.setSpan(new RelativeSizeSpan(1.5f), startInningsNum, endInningsNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            message.setSpan(new ForegroundColorSpan(Color.parseColor("#FFCA28")), startInningsNum, endInningsNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            message.setSpan(new StyleSpan(Typeface.BOLD), startInningsNum, endInningsNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        // Čas hry se zobrazí vždy; pokud je samostatně (po "000"), zvětší se na 2.0x místo 1.5x
        message.append("Čas hry: ");
        int startTimeNum = message.length();
        message.append(timeStr);
        int endTimeNum = message.length();
        int endStats = message.length();

        float statsScale = wasScoreReset ? 2.0f : 1.5f;
        message.setSpan(new RelativeSizeSpan(statsScale), startStats, endStats, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        message.setSpan(new RelativeSizeSpan(1.5f), startTimeNum, endTimeNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.setSpan(new ForegroundColorSpan(Color.parseColor("#FFCA28")), startTimeNum, endTimeNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.setSpan(new StyleSpan(Typeface.BOLD), startTimeNum, endTimeNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        message.append("\n\n");

        // Řádek s cenou: "Cena: " 2x větší, "<číslo> Kč" 3x větší a červené (#FF0000)
        String priceLabel = "Cena: ";
        String priceValueAndUnit = price + " Kč";

        int startPriceLabel = message.length();
        message.append(priceLabel);
        int endPriceLabel = message.length();
        message.setSpan(new RelativeSizeSpan(2.0f), startPriceLabel, endPriceLabel, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        int startPriceValue = message.length();
        message.append(priceValueAndUnit);
        int endPriceValue = message.length();
        message.setSpan(new RelativeSizeSpan(3.0f), startPriceValue, endPriceValue, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.setSpan(new ForegroundColorSpan(Color.parseColor("#FF0000")), startPriceValue, endPriceValue, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.setSpan(new StyleSpan(Typeface.BOLD), startPriceValue, endPriceValue, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        float density = getResources().getDisplayMetrics().density;
        LinearLayout container = createDialogContainer();

        // Vítěze přidáme do dialogu jen tehdy, pokud nedošlo k vynulování přes "000"
        if (!wasScoreReset) {
            String winner = score1 > score2 ? "Vítěz: Hráč 1" : (score2 > score1 ? "Vítěz: Hráč 2" : "Remíza");

            // Nadpis dialogu (Vítěz) zvětšený 3x, "Hráč 1" nebo "Hráč 2" zeleně (#00FF00)
            SpannableString styledWinner = new SpannableString(winner);
            styledWinner.setSpan(new RelativeSizeSpan(3.0f), 0, winner.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            int playerIdx = winner.indexOf("Hráč ");
            if (playerIdx >= 0) {
                styledWinner.setSpan(new ForegroundColorSpan(Color.parseColor("#00FF00")), playerIdx, winner.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                styledWinner.setSpan(new StyleSpan(Typeface.BOLD), playerIdx, winner.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }

            TextView tvTitle = new TextView(this);
            tvTitle.setText(styledWinner);
            tvTitle.setTextColor(Color.WHITE);
            tvTitle.setGravity(Gravity.CENTER);
            tvTitle.setPadding(0, 0, 0, (int) (12 * density));
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            titleParams.gravity = Gravity.CENTER_HORIZONTAL;
            tvTitle.setLayoutParams(titleParams);
            container.addView(tvTitle);
        }

        TextView tvMsg = new TextView(this);
        tvMsg.setText(message);
        tvMsg.setTextColor(Color.WHITE);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setPadding(0, 0, 0, (int) (20 * density));
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        msgParams.gravity = Gravity.CENTER_HORIZONTAL;
        tvMsg.setLayoutParams(msgParams);
        container.addView(tvMsg);

        Button btnNewGame = createDialogButton("Nová hra", Color.parseColor("#1565C0"));
        btnNewGame.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        LinearLayout.LayoutParams btnParams = (LinearLayout.LayoutParams) btnNewGame.getLayoutParams();
        btnParams.gravity = Gravity.CENTER_HORIZONTAL;
        btnNewGame.setLayoutParams(btnParams);
        container.addView(btnNewGame);

        Dialog dialog = showCustomDialog(container, false);

        btnNewGame.setOnClickListener(v -> {
            dialog.dismiss();
            resetGame();
        });
    }

    private void showSettingsMenu() {
        float density = getResources().getDisplayMetrics().density;
        LinearLayout container = createDialogContainer();

        TextView tvTitle = createDialogTitle("Menu");
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        tvTitle.setPadding(0, 0, 0, (int) (16 * density));
        container.addView(tvTitle);

        LinearLayout buttonsWrapper = new LinearLayout(this);
        buttonsWrapper.setOrientation(LinearLayout.VERTICAL);
        buttonsWrapper.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        container.addView(buttonsWrapper);

        String[] labels = {
                "Nastavení sazby",
                "Maximum náběhů",
                "Maximální skóre",
                "Změna hesla",
                "O aplikaci",
                "Ukončit aplikaci"
        };

        Dialog dialog = showCustomDialog(container, true);

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            boolean isAbout = (i == 4);
            boolean isExit = (i == 5);

            int btnColor = Color.parseColor(COLOR_MENU_BG);
            if (isAbout) {
                btnColor = Color.parseColor("#2E7D32");
            } else if (isExit) {
                btnColor = Color.parseColor("#B71C1C");
            }

            Button itemBtn = createDialogButton(labels[i], btnColor);
            if (isExit) {
                itemBtn.setTextColor(Color.parseColor("#FFCC80"));
            }
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (i < labels.length - 1) {
                itemParams.bottomMargin = (int) (10 * density);
            }
            itemBtn.setLayoutParams(itemParams);
            itemBtn.setOnClickListener(v -> {
                dialog.dismiss();
                switch (index) {
                    case 0: promptPasswordThenRate(); break;
                    case 1: promptNumber("Maximum náběhů (1–99)", maxInnings, 1, 99, val -> {
                        maxInnings = val; prefs.edit().putInt("max_innings", val).apply(); updateUI();
                    }); break;
                    case 2: promptNumber("Maximální skóre (1–999)", maxScore, 1, 999, val -> {
                        maxScore = val; prefs.edit().putInt("max_score", val).apply(); updateUI();
                    }); break;
                    case 3: promptChangePassword(); break;
                    case 4: showAboutDialog(); break;
                    case 5: confirmExitApp(); break;
                }
            });
            buttonsWrapper.addView(itemBtn);
        }
    }

    private String loadAssetText(String fileName) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = getAssets().open(fileName);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (!first) {
                    sb.append("\n");
                }
                sb.append(line);
                first = false;
            }
        } catch (Exception e) {
            return "Soubor " + fileName + " nebyl nalezen v adresáři assets.";
        }
        return sb.toString();
    }

    private void showAboutDialog() {
        try {
            float density = getResources().getDisplayMetrics().density;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int padH = (int) (24 * density);
            int padV = (int) (20 * density);

            String infoText = loadAssetText("info.txt");

            LinearLayout container = new LinearLayout(this);
            container.setOrientation(LinearLayout.VERTICAL);
            container.setGravity(Gravity.CENTER_HORIZONTAL);
            container.setPadding(padH, padV, padH, padV);
            container.setBackground(createBoxBackground(
                    Color.parseColor("#E0E0E0"),
                    Color.parseColor("#424242"),
                    1,
                    20
            ));

            TextView tvTitle = createDialogTitle("O aplikaci");
            tvTitle.setTextColor(Color.parseColor("#0D47A1"));
            tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
            tvTitle.setPadding(0, 0, 0, (int) (12 * density));
            container.addView(tvTitle);

            TextView tvInfo = new TextView(this);
            tvInfo.setText(infoText);
            tvInfo.setTextColor(Color.parseColor("#111111"));
            tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
            tvInfo.setGravity(Gravity.CENTER);

            // Výpočet šířky podle nejdelšího řádku textu s limitem podle šířky displeje
            float maxLineWidth = 0f;
            for (String line : infoText.split("\n")) {
                float w = tvInfo.getPaint().measureText(line);
                if (w > maxLineWidth) {
                    maxLineWidth = w;
                }
            }
            float titleWidth = tvTitle.getPaint().measureText("O aplikaci");
            float contentWidth = Math.max(maxLineWidth, titleWidth);
            int maxInnerWidth = Math.max((int) (160 * density), (int) (screenW * 0.90f) - 2 * padH);
            int targetInnerWidth = Math.min((int) Math.ceil(contentWidth) + (int) (12 * density), maxInnerWidth);

            tvInfo.setLayoutParams(new FrameLayout.LayoutParams(
                    targetInnerWidth,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            // Odhad výšky textu pro bezpečné omezení výšky ScrollView na obrazovce
            int widthSpec = View.MeasureSpec.makeMeasureSpec(targetInnerWidth, View.MeasureSpec.EXACTLY);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            tvInfo.measure(widthSpec, heightSpec);
            int measuredTextHeight = tvInfo.getMeasuredHeight();

            int maxScrollHeight = Math.max((int) (100 * density), (int) (screenH * 0.65f));
            int targetScrollHeight = Math.min(measuredTextHeight, maxScrollHeight);

            ScrollView scrollView = new ScrollView(this);
            LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                    targetInnerWidth,
                    targetScrollHeight
            );
            scrollParams.gravity = Gravity.CENTER_HORIZONTAL;
            scrollParams.bottomMargin = (int) (16 * density);
            scrollView.setLayoutParams(scrollParams);
            scrollView.addView(tvInfo);
            container.addView(scrollView);

            Button btnClose = createDialogButton("Zavřít", Color.parseColor("#1565C0"));
            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            btnParams.gravity = Gravity.CENTER_HORIZONTAL;
            btnClose.setLayoutParams(btnParams);
            container.addView(btnClose);

            Dialog dialog = new Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setContentView(container, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            dialog.setCancelable(true);
            dialog.setCanceledOnTouchOutside(true);
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                dialog.getWindow().setLayout(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                dialog.getWindow().setGravity(Gravity.CENTER);
                dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            }

            btnClose.setOnClickListener(v -> dialog.dismiss());
            dialog.show();
        } catch (Throwable t) {
            Toast.makeText(this, "Chyba: " + t.getClass().getSimpleName() + " - " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void promptPasswordThenRate() {
        LinearLayout container = createDialogContainer();

        container.addView(createDialogTitle("Zadejte heslo"));

        EditText input = createDialogInput("Heslo", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, 0);
        container.addView(input);

        final Dialog[] dialogRef = new Dialog[1];
        LinearLayout keyboard = createNumericKeyboard(
                new EditText[]{input},
                () -> {
                    dialogRef[0].dismiss();
                    if (input.getText().toString().equals(savedPassword)) {
                        promptNumber("Nová sazba (Kč/hod)", hourlyRate, 0, 9999, val -> {
                            hourlyRate = val; prefs.edit().putInt("hourly_rate", val).apply(); updateUI();
                        });
                    } else {
                        Toast.makeText(this, "Nesprávné heslo!", Toast.LENGTH_SHORT).show();
                    }
                },
                () -> dialogRef[0].dismiss()
        );
        container.addView(keyboard);

        dialogRef[0] = showCustomDialog(container, true);
    }

    private void promptChangePassword() {
        LinearLayout container = createDialogContainer();

        container.addView(createDialogTitle("Změna hesla (výchozí: 1234)"));

        int passInputType = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        EditText oldP = createDialogInput("Původní heslo", passInputType, 0);
        EditText newP1 = createDialogInput("Nové heslo", passInputType, 0);
        EditText newP2 = createDialogInput("Potvrzení nového hesla", passInputType, 0);

        int unifiedWidth = newP2.getLayoutParams().width;
        ((LinearLayout.LayoutParams) oldP.getLayoutParams()).width = unifiedWidth;
        ((LinearLayout.LayoutParams) newP1.getLayoutParams()).width = unifiedWidth;

        container.addView(oldP);
        container.addView(newP1);
        container.addView(newP2);

        final Dialog[] dialogRef = new Dialog[1];
        LinearLayout keyboard = createNumericKeyboard(
                new EditText[]{oldP, newP1, newP2},
                () -> {
                    String oldPassStr = oldP.getText().toString();
                    String newPass1Str = newP1.getText().toString();
                    String newPass2Str = newP2.getText().toString();

                    if (!oldPassStr.equals(savedPassword)) {
                        Toast.makeText(this, "Původní heslo nesouhlasí!", Toast.LENGTH_SHORT).show();
                    } else if (newPass1Str.isEmpty()) {
                        Toast.makeText(this, "Zadejte nové heslo!", Toast.LENGTH_SHORT).show();
                    } else if (!newPass1Str.equals(newPass2Str)) {
                        Toast.makeText(this, "Nová hesla se neshodují!", Toast.LENGTH_SHORT).show();
                    } else {
                        savedPassword = newPass1Str;
                        prefs.edit().putString("app_password", savedPassword).apply();
                        Toast.makeText(this, "Heslo změněno", Toast.LENGTH_SHORT).show();
                        dialogRef[0].dismiss();
                    }
                },
                () -> dialogRef[0].dismiss()
        );
        container.addView(keyboard);

        dialogRef[0] = showCustomDialog(container, true);
    }

    private interface IntCallback { void onResult(int val); }

    private void promptNumber(String title, int current, int min, int max, IntCallback cb) {
        promptNumber(title, current, min, max, false, cb);
    }

    private void promptNumber(String title, int current, int min, int max, boolean clearInitially, IntCallback cb) {
        LinearLayout container = createDialogContainer();

        container.addView(createDialogTitle(title));

        int maxDigits = String.valueOf(max).length();
        EditText input = createDialogInput(null, InputType.TYPE_CLASS_NUMBER, maxDigits);
        input.setCursorVisible(true);
        if (!clearInitially) {
            input.setText(String.valueOf(current));
            input.setSelection(input.getText().length());
        }
        container.addView(input);

        final Dialog[] dialogRef = new Dialog[1];
        LinearLayout keyboard = createNumericKeyboard(
                new EditText[]{input},
                () -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        Toast.makeText(this, "Zadejte číslo!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        int val = Integer.parseInt(raw);
                        if (val >= min && val <= max) {
                            dialogRef[0].dismiss();
                            cb.onResult(val);
                        } else {
                            Toast.makeText(this, "Hodnota mimo rozsah!", Toast.LENGTH_SHORT).show();
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Neplatné číslo!", Toast.LENGTH_SHORT).show();
                    }
                },
                () -> dialogRef[0].dismiss()
        );
        container.addView(keyboard);

        dialogRef[0] = showCustomDialog(container, true);
    }
}
