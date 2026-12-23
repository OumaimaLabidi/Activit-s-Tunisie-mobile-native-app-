package com.example.activitestunisie.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {
    public static String formatPrix(double prix) {
        if (prix <= 0) {
            return "Gratuit";
        }
        if (prix == (long) prix) {
            return String.format(Locale.getDefault(), "%d DT", (long) prix);
        } else {
            return String.format(Locale.getDefault(), "%.2f DT", prix);
        }
    }

    public static String formatDuree(double dureeHeures) {
        if (dureeHeures >= 720) {
            int mois = (int) Math.round(dureeHeures / 720.0);
            return mois + " mois";
        } else if (dureeHeures >= 24) {
            int jours = (int) Math.round(dureeHeures / 24.0);
            return jours + (jours > 1 ? " jours" : " jour");
        } else {
            if (dureeHeures == (long) dureeHeures) {
                long h = (long) dureeHeures;
                return h + (h > 1 ? " heures" : " heure");
            } else {
                return String.format(Locale.getDefault(), "%.1f heures", dureeHeures);
            }
        }
    }

    public static String formatDateDisplay(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date d = in.parse(dateStr);
            return d != null ? out.format(d) : dateStr;
        } catch (ParseException e) {
            return dateStr;
        }
    }

    public static String formatHeureDisplay(String heureStr) {
        if (heureStr == null || heureStr.isEmpty()) return "";
        try {
            SimpleDateFormat in = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            SimpleDateFormat out = new SimpleDateFormat("HH:mm", Locale.getDefault());
            Date d = in.parse(heureStr);
            return d != null ? out.format(d) : heureStr;
        } catch (ParseException e) {
            try {
                SimpleDateFormat in2 = new SimpleDateFormat("HH:mm", Locale.getDefault());
                Date d = in2.parse(heureStr);
                return d != null ? in2.format(d) : heureStr;
            } catch (Exception ex) {
                return heureStr;
            }
        }
    }

    public static long getStartTimestamp(String dateDebut, String heureDebut) {
        if (dateDebut == null || dateDebut.isEmpty()) return 0;
        String timeStr = heureDebut != null && !heureDebut.isEmpty() ? heureDebut : "00:00:00";
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date d = sdf.parse(dateDebut + " " + timeStr);
            return d != null ? d.getTime() : 0;
        } catch (ParseException e) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
                Date d = sdf.parse(dateDebut + " " + timeStr);
                return d != null ? d.getTime() : 0;
            } catch (ParseException ex) {
                return 0;
            }
        }
    }

    public static String formatCountdown(long millisLeft) {
        if (millisLeft <= 0) return "En cours / Passée";
        long seconds = millisLeft / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (days > 0) {
            return String.format(Locale.getDefault(), "%d j %02d h %02d min %02d s", days, hours, minutes, secs);
        } else {
            return String.format(Locale.getDefault(), "%02d h %02d min %02d s", hours, minutes, secs);
        }
    }
}
