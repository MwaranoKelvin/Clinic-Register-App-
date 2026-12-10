package com.example.clinicregister;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AdapterView;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String COLLECTION = "patients";
    private static final String ALL_WARDS = "All wards";

    private EditText etId, etName, etAge, etPhone, etSearch;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spWard, spFilterWard;
    private SwitchCompat swAdmitted, swAdmittedOnly;
    private TextView tvCount;
    private ArrayAdapter<CharSequence> wardAdapter;
    private PatientAdapter adapter;

    private FirebaseFirestore db;
    private ListenerRegistration registration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = FirebaseFirestore.getInstance();

        etId = findViewById(R.id.etId);
        etName = findViewById(R.id.etName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        etSearch = findViewById(R.id.etSearch);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        spWard = findViewById(R.id.spWard);
        spFilterWard = findViewById(R.id.spFilterWard);
        swAdmitted = findViewById(R.id.swAdmitted);
        swAdmittedOnly = findViewById(R.id.swAdmittedOnly);
        tvCount = findViewById(R.id.tvCount);

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        wardAdapter = ArrayAdapter.createFromResource(this, R.array.wards,
                android.R.layout.simple_spinner_item);
        wardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spWard.setAdapter(wardAdapter);

        List<String> filterItems = new ArrayList<>();
        filterItems.add(ALL_WARDS);
        filterItems.addAll(Arrays.asList(getResources().getStringArray(R.array.wards)));
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, filterItems);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilterWard.setAdapter(filterAdapter);

        RecyclerView rv = findViewById(R.id.rvPatients);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        adapter = new PatientAdapter(this::fillForm);   // tap a row -> fill the form
        rv.setAdapter(adapter);

        ((Button) findViewById(R.id.btnCreate)).setOnClickListener(v -> createPatient());
        ((Button) findViewById(R.id.btnSearch)).setOnClickListener(v -> searchPatient());
        ((Button) findViewById(R.id.btnUpdate)).setOnClickListener(v -> updatePatient());
        ((Button) findViewById(R.id.btnDelete)).setOnClickListener(v -> confirmDelete());
        ((Button) findViewById(R.id.btnClear)).setOnClickListener(v -> clearForm());

        // Filters re-create the real-time listener (bonus tasks)
        spFilterWard.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { listen(); }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        swAdmittedOnly.setOnCheckedChangeListener((b, checked) -> listen());
    }

    // ---------------- READ (real time) ----------------
    private void listen() {
        if (registration != null) registration.remove();
        Query q = db.collection(COLLECTION);
        String ward = spFilterWard.getSelectedItem().toString();
        if (!ward.equals(ALL_WARDS)) q = q.whereEqualTo("ward", ward);
        if (swAdmittedOnly.isChecked()) q = q.whereEqualTo("admitted", true);

        registration = q.addSnapshotListener((snap, e) -> {
            if (e != null) { toast("Listen failed: " + e.getMessage()); return; }
            if (snap == null) return;
            List<Patient> list = new ArrayList<>();
            for (DocumentSnapshot d : snap.getDocuments()) {
                Patient p = d.toObject(Patient.class);
                if (p != null) { p.setPatientId(d.getId()); list.add(p); }
            }
            // sorted on the phone: avoids needing a composite index
            Collections.sort(list, (a, b) -> a.getPatientId().compareTo(b.getPatientId()));
            adapter.setItems(list);
            tvCount.setText("Patients: " + list.size());
        });
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (registration != null) registration.remove();
    }

    // ---------------- CREATE ----------------
    private void createPatient() {
        if (!validId() | !validName() | !validGender() | !validAge() | !validPhone()) return;
        final String id = etId.getText().toString().trim();
        final DocumentReference ref = db.collection(COLLECTION).document(id);

        ref.get().addOnSuccessListener(doc -> {
            if (doc.exists()) {                     // never overwrite an existing ID
                etId.setError("Patient ID already exists");
                toast("Patient " + id + " already registered");
                return;
            }
            Patient p = new Patient(id,
                    etName.getText().toString().trim(),
                    selectedGender(),
                    Integer.parseInt(etAge.getText().toString().trim()),
                    etPhone.getText().toString().trim(),
                    spWard.getSelectedItem().toString(),
                    swAdmitted.isChecked());
            ref.set(p)
               .addOnSuccessListener(x -> { toast("Patient registered"); clearForm(); })
               .addOnFailureListener(e -> toast("Save failed: " + e.getMessage()));
        }).addOnFailureListener(e -> toast("Check failed: " + e.getMessage()));
    }

    // ---------------- SEARCH by ID ----------------
    private void searchPatient() {
        if (!validId()) return;
        String id = etId.getText().toString().trim();
        db.collection(COLLECTION).document(id).get().addOnSuccessListener(doc -> {
            if (!doc.exists()) { toast("No patient with ID " + id); return; }
            Patient p = doc.toObject(Patient.class);
            if (p != null) { p.setPatientId(doc.getId()); fillForm(p); }
        }).addOnFailureListener(e -> toast("Search failed: " + e.getMessage()));
    }

    // ---------------- UPDATE (phone, ward, admitted only) ----------------
    private void updatePatient() {
        if (!validId() || !validPhone()) return;
        final String id = etId.getText().toString().trim();
        Map<String, Object> changes = new HashMap<>();
        changes.put("phone", etPhone.getText().toString().trim());
        changes.put("ward", spWard.getSelectedItem().toString());
        changes.put("admitted", swAdmitted.isChecked());

        db.collection(COLLECTION).document(id).update(changes)
          .addOnSuccessListener(x -> {
              toast("Patient updated");
              clearForm();
          })
          .addOnFailureListener(e -> toast("Update failed: " + e.getMessage()));
    }

    // ---------------- DELETE with confirmation ----------------
    private void confirmDelete() {
        if (!validId()) return;
        final String id = etId.getText().toString().trim();
        new AlertDialog.Builder(this)
                .setTitle("Delete patient")
                .setMessage("Permanently delete patient " + id + "?")
                .setPositiveButton("Delete", (d, w) ->
                    db.collection(COLLECTION).document(id).get().addOnSuccessListener(doc -> {
                        if (!doc.exists()) { toast("No patient with ID " + id); return; }
                        doc.getReference().delete()
                           .addOnSuccessListener(x -> { toast("Patient deleted"); clearForm(); })
                           .addOnFailureListener(e -> toast("Delete failed: " + e.getMessage()));
                    }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------- Validation ----------------
    private boolean validId() {
        String s = etId.getText().toString().trim();
        if (!s.matches("^P\\d{4}$")) {
            etId.setError("Format: P followed by 4 digits, e.g. P0001");
            return false;
        }
        return true;
    }

    private boolean validName() {
        String s = etName.getText().toString().trim();
        if (s.length() < 3) { etName.setError("Required, at least 3 characters"); return false; }
        return true;
    }

    private boolean validGender() {
        if (rgGender.getCheckedRadioButtonId() == -1) {
            rbMale.setError("Select a gender");
            toast("Select a gender");
            return false;
        }
        rbMale.setError(null);
        return true;
    }

    private boolean validAge() {
        String s = etAge.getText().toString().trim();
        try {
            int a = Integer.parseInt(s);
            if (a < 0 || a > 120) throw new NumberFormatException();
            return true;
        } catch (NumberFormatException ex) {
            etAge.setError("Age must be a whole number from 0 to 120");
            return false;
        }
    }

    private boolean validPhone() {
        String s = etPhone.getText().toString().trim();
        if (!s.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("10 digits starting with 07 or 01");
            return false;
        }
        return true;
    }

    // ---------------- Helpers ----------------
    private String selectedGender() {
        return rgGender.getCheckedRadioButtonId() == R.id.rbFemale ? "Female" : "Male";
    }

    private void fillForm(Patient p) {
        etId.setText(p.getPatientId());
        etName.setText(p.getFullName());
        etAge.setText(String.valueOf(p.getAge()));
        etPhone.setText(p.getPhone());
        if ("Female".equals(p.getGender())) rbFemale.setChecked(true); else rbMale.setChecked(true);
        int pos = wardAdapter.getPosition(p.getWard());
        if (pos >= 0) spWard.setSelection(pos);
        swAdmitted.setChecked(p.isAdmitted());
    }

    private void clearForm() {
        etId.setText(""); etName.setText(""); etAge.setText(""); etPhone.setText("");
        rgGender.clearCheck(); spWard.setSelection(0); swAdmitted.setChecked(false);
        etId.setError(null); etName.setError(null); etAge.setError(null);
        etPhone.setError(null); rbMale.setError(null);
        etId.requestFocus();
    }

    private void toast(@NonNull String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
