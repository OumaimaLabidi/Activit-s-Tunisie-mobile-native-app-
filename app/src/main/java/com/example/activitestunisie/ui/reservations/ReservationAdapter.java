package com.example.activitestunisie.ui.reservations;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Reservation;
import com.example.activitestunisie.databinding.ItemReservationBinding;
import com.example.activitestunisie.util.FormatUtils;
import java.util.ArrayList;
import java.util.List;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.ViewHolder> {
    private final Context context;
    private final List<Reservation> reservations = new ArrayList<>();
    private final OnReservationClickListener listener;

    public interface OnReservationClickListener {
        void onItemClick(Reservation reservation);
        void onCancelClick(Reservation reservation);
    }

    public ReservationAdapter(Context context, OnReservationClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setReservations(List<Reservation> list) {
        this.reservations.clear();
        if (list != null) {
            this.reservations.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemReservationBinding binding = ItemReservationBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reservation r = reservations.get(position);

        holder.binding.tvResaTitre.setText(r.getTitre());
        holder.binding.tvResaOrganisateur.setText(r.getOrganisateur() != null ? r.getOrganisateur() : "Organisateur");

        String dateStr = FormatUtils.formatDateDisplay(r.getDateDebut());
        String heureStr = FormatUtils.formatHeureDisplay(r.getHeureDebut());
        holder.binding.tvResaDateTime.setText(dateStr + " à " + heureStr);

        holder.binding.tvResaPlaces.setText(r.getNbPlaces() + " place(s) réservée(s)");
        holder.binding.tvResaPrix.setText(FormatUtils.formatPrix(r.getPrix() * r.getNbPlaces()));

        // Reservation status badge
        boolean isConfirmee = "confirmee".equalsIgnoreCase(r.getStatut());
        holder.binding.tvResaStatus.setText(isConfirmee ? "Confirmée" : "Annulée");
        holder.binding.tvResaStatus.setBackgroundTintList(ContextCompat.getColorStateList(context,
                isConfirmee ? R.color.status_publiee : R.color.status_annulee));

        // Payment status badge
        String stPaiement = r.getStatutPaiement();
        if ("paye".equalsIgnoreCase(stPaiement)) {
            holder.binding.tvPaiementStatus.setVisibility(View.VISIBLE);
            holder.binding.tvPaiementStatus.setText("Payé");
            holder.binding.tvPaiementStatus.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.status_publiee));
        } else if ("en_attente".equalsIgnoreCase(stPaiement)) {
            holder.binding.tvPaiementStatus.setVisibility(View.VISIBLE);
            holder.binding.tvPaiementStatus.setText("Paiement sur place");
            holder.binding.tvPaiementStatus.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.status_complete));
        } else {
            holder.binding.tvPaiementStatus.setVisibility(View.GONE);
        }

        // Countdown & Cancel Button
        long startTimestamp = FormatUtils.getStartTimestamp(r.getDateDebut(), r.getHeureDebut());
        long now = System.currentTimeMillis();
        long diff = startTimestamp - now;

        if (isConfirmee && diff > 0) {
            holder.binding.tvResaCountdown.setVisibility(View.VISIBLE);
            holder.binding.tvResaCountdown.setText("Début dans : " + FormatUtils.formatCountdown(diff));
        } else {
            holder.binding.tvResaCountdown.setVisibility(View.GONE);
        }

        if (isConfirmee && diff > 0) {
            holder.binding.btnCancelResa.setVisibility(View.VISIBLE);
            // Rule #7: Grise l'annulation si < 24h
            if (diff < 24 * 3600 * 1000L) {
                holder.binding.btnCancelResa.setEnabled(false);
                holder.binding.btnCancelResa.setText("Annulation impossible (< 24h)");
            } else {
                holder.binding.btnCancelResa.setEnabled(true);
                holder.binding.btnCancelResa.setText(R.string.btn_cancel_reservation);
            }
        } else {
            holder.binding.btnCancelResa.setVisibility(View.GONE);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(r);
        });

        holder.binding.btnCancelResa.setOnClickListener(v -> {
            if (listener != null) listener.onCancelClick(r);
        });
    }

    @Override
    public int getItemCount() {
        return reservations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemReservationBinding binding;
        ViewHolder(ItemReservationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
