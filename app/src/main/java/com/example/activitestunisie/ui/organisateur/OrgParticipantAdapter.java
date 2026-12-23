package com.example.activitestunisie.ui.organisateur;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.OrgParticipant;
import com.example.activitestunisie.databinding.ItemOrgParticipantBinding;
import com.example.activitestunisie.util.FormatUtils;
import java.util.ArrayList;
import java.util.List;

public class OrgParticipantAdapter extends RecyclerView.Adapter<OrgParticipantAdapter.ViewHolder> {
    private final Context context;
    private final List<OrgParticipant> participants = new ArrayList<>();
    private final boolean isPaidActivity;
    private final OnPaiementChangeListener listener;

    public interface OnPaiementChangeListener {
        void onPaiementChange(OrgParticipant participant, String newStatut);
    }

    public OrgParticipantAdapter(Context context, boolean isPaidActivity, OnPaiementChangeListener listener) {
        this.context = context;
        this.isPaidActivity = isPaidActivity;
        this.listener = listener;
    }

    public void setParticipants(List<OrgParticipant> list) {
        this.participants.clear();
        if (list != null) {
            this.participants.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOrgParticipantBinding binding = ItemOrgParticipantBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrgParticipant p = participants.get(position);

        holder.binding.tvPartName.setText(p.getNomComplet());
        holder.binding.tvPartEmail.setText(p.getEmail());
        holder.binding.tvPartPhone.setText(p.getTelephone());
        holder.binding.tvPartPlaces.setText(p.getNbPlaces() + " place(s)");
        holder.binding.tvPartDate.setText("Inscrit le : " + FormatUtils.formatDateDisplay(p.getDateInscription()));

        // Payment status
        if (isPaidActivity) {
            holder.binding.layoutPaiementToggle.setVisibility(View.VISIBLE);
            if ("paye".equalsIgnoreCase(p.getStatutPaiement())) {
                holder.binding.togglePaiement.check(R.id.btnPaiementPaye);
            } else {
                holder.binding.togglePaiement.check(R.id.btnPaiementEnAttente);
            }

            holder.binding.togglePaiement.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
                if (!isChecked) return;
                String targetStatut = checkedId == R.id.btnPaiementPaye ? "paye" : "en_attente";
                if (!targetStatut.equalsIgnoreCase(p.getStatutPaiement()) && listener != null) {
                    listener.onPaiementChange(p, targetStatut);
                }
            });
        } else {
            holder.binding.layoutPaiementToggle.setVisibility(View.GONE);
        }

        // Call Intent
        holder.binding.btnCallPart.setOnClickListener(v -> {
            if (p.getTelephone() != null && !p.getTelephone().isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + p.getTelephone()));
                context.startActivity(intent);
            }
        });

        // Email Intent
        holder.binding.btnEmailPart.setOnClickListener(v -> {
            if (p.getEmail() != null && !p.getEmail().isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + p.getEmail()));
                context.startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return participants.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemOrgParticipantBinding binding;
        ViewHolder(ItemOrgParticipantBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
