package ma.uca.code212;

import java.time.Duration;
import java.util.List;

public final class Statistiques {
    public long minutesReservees(List<Reservation> reservations) {
        long total = 0;
        for (Reservation reservation : reservations) {
            long minutes = Duration.between(reservation.debut(), reservation.fin()).toMinutes();
            total = Math.addExact(total, minutes);
        }
        return total;
    }

    public String niveauOccupation(long minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Durée négative");
        }
        if (minutes == 0) {
            return "LIBRE";
        }
        if (minutes < 60) {
            return "FAIBLE";
        }
        if (minutes < 240) {
            return "MOYEN";
        }
        return "FORT";
    }

    public long minutesParMateriel(List<Reservation> reservations, String materiel) {
        long minutes = 0;
        for (Reservation reservation : reservations) {
            if (reservation.materiel().equals(materiel)) {
                long duree = Duration.between(reservation.debut(), reservation.fin()).toMinutes();
                minutes = Math.addExact(minutes, duree);
            }
        }
        return minutes;
    }

    public long dureeMaximale(List<Reservation> reservations) {
        long maximum = 0;
        for (Reservation reservation : reservations) {
            long duree = Duration.between(reservation.debut(), reservation.fin()).toMinutes();
            if (duree > maximum) {
                maximum = duree;
            }
        }
        return maximum;
    }

    public double dureeMoyenne(List<Reservation> reservations) {
        if (reservations.isEmpty()) {
            return 0;
        }
        int nombre = reservations.size();
        long minutes = minutesReservees(reservations);
        return (double) minutes / nombre;
    }

    public int nombreMateriels(List<Reservation> reservations) {
        var materiels = new java.util.HashSet<String>();
        for (Reservation reservation : reservations) {
            materiels.add(reservation.materiel());
        }
        return materiels.size();
    }
}
