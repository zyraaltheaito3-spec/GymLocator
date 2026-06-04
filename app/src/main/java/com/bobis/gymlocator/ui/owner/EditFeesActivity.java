package com.bobis.gymlocator.ui.owner;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.viewmodel.OwnerViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class EditFeesActivity extends AppCompatActivity {

    public static final String EXTRA_GYM_ID = "gymId";
    public static final String EXTRA_DAILY = "daily";
    public static final String EXTRA_MONTHLY = "monthly";
    public static final String EXTRA_ANNUAL = "annual";

    private OwnerViewModel vm;
    private String gymId;
    private TextInputEditText dailyInput, monthlyInput, annualInput;
    private MaterialButton saveBtn;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_fees);

        Toolbar tb = findViewById(R.id.feesToolbar);
        tb.setNavigationOnClickListener(v -> finish());

        vm = new ViewModelProvider(this).get(OwnerViewModel.class);

        gymId = getIntent().getStringExtra(EXTRA_GYM_ID);
        if (gymId == null) { finish(); return; }

        dailyInput = findViewById(R.id.dailyInput);
        monthlyInput = findViewById(R.id.monthlyInput);
        annualInput = findViewById(R.id.annualInput);
        saveBtn = findViewById(R.id.saveFeesButton);

        dailyInput.setText(formatVal(getIntent().getDoubleExtra(EXTRA_DAILY, 0)));
        monthlyInput.setText(formatVal(getIntent().getDoubleExtra(EXTRA_MONTHLY, 0)));
        annualInput.setText(formatVal(getIntent().getDoubleExtra(EXTRA_ANNUAL, 0)));

        saveBtn.setOnClickListener(v -> save());
    }

    private String formatVal(double v) { return v <= 0 ? "" : String.valueOf((long) v); }

    private void save() {
        double daily = parse(dailyInput.getText().toString());
        double monthly = parse(monthlyInput.getText().toString());
        double annual = parse(annualInput.getText().toString());
        saveBtn.setEnabled(false);
        saveBtn.setText("Saving…");
        vm.updateFees(gymId, daily, monthly, annual)
                .addOnSuccessListener(x -> {
                    Toast.makeText(this, "Fees updated", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    saveBtn.setEnabled(true);
                    saveBtn.setText(R.string.save);
                    Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private double parse(String s) {
        if (TextUtils.isEmpty(s)) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }
}
