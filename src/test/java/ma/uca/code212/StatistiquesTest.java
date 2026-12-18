package ma.uca.code212;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class StatistiquesTest {
    private final Statistiques stats = new Statistiques();
    @Test void sommeEtListeVide() {
        var d = LocalDateTime.of(2026, 12, 15, 9, 0);
        var r = new Reservation(1, "CAM-01", "A", d, d.plusMinutes(90));
        assertEquals(90, stats.minutesReservees(List.of(r)));
        assertEquals(0, stats.minutesReservees(List.of()));
    }
    @Test void niveauxEtLimites() {
        assertThrows(IllegalArgumentException.class, () -> stats.niveauOccupation(-1));
        assertEquals("LIBRE", stats.niveauOccupation(0));
        assertEquals("FAIBLE", stats.niveauOccupation(59));
        assertEquals("MOYEN", stats.niveauOccupation(60));
        assertEquals("MOYEN", stats.niveauOccupation(239));
        assertEquals("FORT", stats.niveauOccupation(240));
    }

    @Test void aggregationEtCasLimites() {
        var d = LocalDateTime.of(2026, 12, 15, 9, 0);
        var r1 = new Reservation(1, "CAM-01", "A", d, d.plusMinutes(90));
        var r2 = new Reservation(2, "VR-01", "B", d, d.plusMinutes(30));
        var rs = List.of(r1, r2);
        assertEquals(90, stats.minutesParMateriel(rs, "CAM-01"));
        assertEquals(0, stats.minutesParMateriel(rs, "3D-01"));
        assertEquals(90, stats.dureeMaximale(rs));
        assertEquals(0, stats.dureeMaximale(List.of()));
        assertEquals(60.0, stats.dureeMoyenne(rs), 0.001);
        assertEquals(0.0, stats.dureeMoyenne(List.of()), 0.001);
        assertEquals(2, stats.nombreMateriels(rs));
        assertEquals(0, stats.nombreMateriels(List.of()));
    }
}
