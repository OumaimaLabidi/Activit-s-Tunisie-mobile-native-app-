package com.example.activitestunisie.ui.catalogue;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.databinding.ItemActiviteBinding;
import com.example.activitestunisie.util.FormatUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ActiviteAdapter extends RecyclerView.Adapter<ActiviteAdapter.ViewHolder> {
    private final Context context;
    private final List<Activite> activites = new ArrayList<>();
    private final OnActiviteClickListener listener;

    public interface OnActiviteClickListener {
        void onActiviteClick(Activite activite);
        void onFavoriteClick(Activite activite);
    }

    public ActiviteAdapter(Context context, OnActiviteClickListener listener) {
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
        ItemActiviteBinding binding = ItemActiviteBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Activite a = activites.get(position);

        holder.binding.tvTitre.setText(a.getTitre());
        holder.binding.tvCategoryBadge.setText(a.getCategorie() != null ? a.getCategorie() : "Activité");
        holder.binding.tvFormatBadge.setText(a.getFormat() != null ? a.getFormat().replace("_", " ") : "Présentiel");

        holder.binding.tvOrganisateur.setText(a.getOrganisateur() != null ? a.getOrganisateur() : "Organisateur");
        holder.binding.ivVerified.setVisibility(a.isOrganisateurVerifie() ? View.VISIBLE : View.GONE);

        String dateStr = FormatUtils.formatDateDisplay(a.getDateDebut());
        String heureStr = FormatUtils.formatHeureDisplay(a.getHeureDebut());
        String dureeStr = FormatUtils.formatDuree(a.getDureeHeures());
        holder.binding.tvDateTime.setText(String.format("%s à %s (%s)", dateStr, heureStr, dureeStr));

        String lieu = (a.getGouvernorat() != null ? a.getGouvernorat() : "") +
                (a.getDelegation() != null && !a.getDelegation().isEmpty() ? ", " + a.getDelegation() : "");
        if (a.getAdresse() != null && !a.getAdresse().isEmpty()) {
            lieu += " - " + a.getAdresse();
        }
        holder.binding.tvLocation.setText(lieu.isEmpty() ? "En ligne" : lieu);

        // Distance if GPS
        if (a.getDistanceKm() != null) {
            holder.binding.tvDistance.setVisibility(View.VISIBLE);
            holder.binding.tvDistance.setText(String.format(Locale.getDefault(), "à %.1f km", a.getDistanceKm()));
        } else {
            holder.binding.tvDistance.setVisibility(View.GONE);
        }

        // Price
        holder.binding.tvPrix.setText(FormatUtils.formatPrix(a.getPrix()));

        // Capacity
        holder.binding.tvCapacityLabel.setText(String.format(Locale.getDefault(), "%d / %d places réservées", a.getPlacesReservees(), a.getCapacite()));
        if (a.getCapacite() > 0) {
            int progress = (int) Math.round((a.getPlacesReservees() * 100.0) / a.getCapacite());
            holder.binding.pbCapacity.setProgress(Math.min(100, progress));
        }

        // Favorite icon
        holder.binding.btnFavorite.setImageResource(a.isFavori() ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);

        // Glide Image
        if (a.getImage() != null && !a.getImage().trim().isEmpty()) {
            Glide.with(context)
                    .load(a.getImage())
                    .placeholder(R.drawable.bg_placeholder_gradient)
                    .error(R.drawable.bg_placeholder_gradient)
                    .into(holder.binding.ivActiviteImage);
        } else {
            holder.binding.ivActiviteImage.setImageResource(R.drawable.bg_placeholder_gradient);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onActiviteClick(a);
        });

        holder.binding.btnFavorite.setOnClickListener(v -> {
            if (listener != null) listener.onFavoriteClick(a);
        });
    }

    @Override
    public int getItemCount() {
        return activites.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemActiviteBinding binding;
        ViewHolder(ItemActiviteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
