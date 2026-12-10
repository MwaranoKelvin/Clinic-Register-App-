package com.example.clinicregister;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.VH> {

    public interface OnPatientClick { void onClick(Patient p); }

    private final List<Patient> allItems = new ArrayList<>();
    private final List<Patient> displayedItems = new ArrayList<>();
    private final OnPatientClick listener;
    private String currentQuery = "";

    public PatientAdapter(OnPatientClick listener) { this.listener = listener; }

    public void setItems(List<Patient> newItems) {
        allItems.clear();
        allItems.addAll(newItems);
        filter(currentQuery);
    }

    public void filter(String query) {
        currentQuery = query == null ? "" : query.trim().toLowerCase();
        displayedItems.clear();
        if (currentQuery.isEmpty()) {
            displayedItems.addAll(allItems);
        } else {
            for (Patient p : allItems) {
                boolean matchId = p.getPatientId() != null && p.getPatientId().toLowerCase().contains(currentQuery);
                boolean matchName = p.getFullName() != null && p.getFullName().toLowerCase().contains(currentQuery);
                boolean matchPhone = p.getPhone() != null && p.getPhone().toLowerCase().contains(currentQuery);
                boolean matchWard = p.getWard() != null && p.getWard().toLowerCase().contains(currentQuery);
                if (matchId || matchName || matchPhone || matchWard) {
                    displayedItems.add(p);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Patient p = displayedItems.get(position);
        h.tvTitle.setText(p.getPatientId() + " - " + p.getFullName());
        h.tvDetails.setText(p.getGender() + ", " + p.getAge() + " yrs | " + p.getPhone()
                + " | " + p.getWard());
        h.tvStatus.setText(p.isAdmitted() ? "Admitted" : "Not admitted");
        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override public int getItemCount() { return displayedItems.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDetails, tvStatus;
        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}
