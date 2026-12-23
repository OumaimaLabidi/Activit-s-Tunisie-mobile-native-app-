package com.example.activitestunisie.ui.organisateur;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.databinding.ItemOrgActiviteBinding;
import com.example.activitestunisie.util.FormatUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrgActiviteAdapter extends RecyclerView.Adapter<OrgActiviteAdapter.ViewHolder> {
    private final Context context;
    private final List<Activite> activites = new ArrayList<>();
    private final OnOrgActiviteActionListener listener;

    public interface OnOrgActiviteActionListener {
        void onEditClick(Activite activite);
        void onParticipantsClick(Activite activite);
        void onSetStatutClick(Activite activite, String statutAction);
    }

    public OrgActiviteAdapter(Context context, OnOrgActiviteActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setActivites(List<Activite> list) {
        this.activites.clear();
        if (list != null) {
            this.activites.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOrgActiviteBinding binding = ItemOrgActiviteBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Activite a = activites.get(position);

        holder.binding.tvOrgTitre.setText(a.getTitre());
        holder.binding.tvOrgCategorie.setText(a.getCategorie() != null ? a.getCategorie() : "");
        holder.binding.tvOrgDate.setText(FormatUtils.formatDateDisplay(a.getDateDebut()));
        holder.binding.tvOrgPrix.setText(FormatUtils.formatPrix(a.getPrix()));

        // Status badge
        String st = a.getStatutAffiche() != null ? a.getStatutAffiche() : a.getStatut();
        int colorRes = R.color.status_brouillon;
        if ("publiee".equalsIgnoreCase(st)) colorRes = R.color.status_publiee;
        else if ("complete".equalsIgnoreCase(st)) colorRes = R.color.status_complete;
        else if ("terminee".equalsIgnoreCase(st)) colorRes = R.color.status_terminee;
        else if ("annulee".equalsIgnoreCase(st)) colorRes = R.color.status_annulee;

        holder.binding.tvOrgStatutBadge.setText(st != null ? st.toUpperCase() : "BROUILLON");
        holder.binding.tvOrgStatutBadge.setBackgroundTintList(ContextCompat.getColorStateList(context, colorRes));

        // Capacity
        holder.binding.tvOrgPlacesInfo.setText(String.format(Locale.getDefault(), "%d / %d réservées (%d restantes)", a.getPlacesReservees(), a.getCapacite(), a.getPlacesRestantes()));
        int fillRate = a.getCapacite() > 0 ? (int) Math.round((a.getPlacesReservees() * 100.0) / a.getCapacite()) : 0;
        holder.binding.tvOrgFillRate.setText(fillRate + "%");
        holder.binding.pbOrgCapacity.setProgress(Math.min(100, fillRate));

        // Options Popup Menu
        holder.binding.btnOrgMenu.setOnClickListener(v -> showPopupMenu(v, a));
    }

    private void showPopupMenu(View view, Activite a) {
        PopupMenu popup = new PopupMenu(context, view);
        String currentStatut = a.getStatutAffiche() != null ? a.getStatutAffiche() : a.getStatut();

        if ("brouillon".equalsIgnoreCase(currentStatut)) {
            popup.getMenu().add("Modifier");
            popup.getMenu().add("Publier");
            popup.getMenu().add("Participants");
        } else if ("publiee".equalsIgnoreCase(currentStatut) || "complete".equalsIgnoreCase(currentStatut)) {
            popup.getMenu().add("Modifier");
            if (a.getPlacesReservees() == 0) {
                popup.getMenu().add("Dépublier");
            }
            popup.getMenu().add("Annuler l'activité");
            popup.getMenu().add("Participants");
        } else {
            popup.getMenu().add("Participants");
        }

        popup.setOnMenuItemClickListener(item -> {
            CharSequence titleChar = item.getTitle();
            if (titleChar == null) return false;
            String title = titleChar.toString();
            switch (title) {
                case "Modifier":
                    if (listener != null) listener.onEditClick(a);
                    break;
                case "Participants":
                    if (listener != null) listener.onParticipantsClick(a);
                    break;
                case "Publier":
                    if (listener != null) listener.onSetStatutClick(a, "publier");
                    break;
                case "Dépublier":
                    if (listener != null) listener.onSetStatutClick(a, "depublier");
                    break;
                case "Annuler l'activité":
                    if (listener != null) listener.onSetStatutClick(a, "annuler");
                    break;
            }
            return true;
        });
        popup.show();
    }

    @Override
    public int getItemCount() {
        return activites.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemOrgActiviteBinding binding;
        ViewHolder(ItemOrgActiviteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
