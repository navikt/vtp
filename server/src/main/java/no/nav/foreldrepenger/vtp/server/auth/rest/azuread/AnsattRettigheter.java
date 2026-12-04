package no.nav.foreldrepenger.vtp.server.auth.rest.azuread;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import no.nav.vtp.ansatt.NavGruppe;

/**
 * Oversetter AD-grupper til lesbare rettigheter som vises på innloggingssiden for saksbehandlere.
 */
public final class AnsattRettigheter {

    public enum Type { ROLLE, TILGANG }

    public record Rettighet(String gruppe, String kortnavn, String beskrivelse, Type type, int sortering) {
    }

    private static final Map<String, Rettighet> RETTIGHETER = Map.of(
            "0000-ga-fpsak-saksbehandler", new Rettighet("0000-GA-fpsak-saksbehandler", "Saksbehandler",
                    "Kan behandle saker og løse aksjonspunkter", Type.ROLLE, 1),
            "0000-ga-fpsak-beslutter", new Rettighet("0000-GA-fpsak-beslutter", "Beslutter",
                    "Kan godkjenne vedtak i totrinnskontroll", Type.ROLLE, 2),
            "0000-ga-fpsak-manuelt-overstyrer", new Rettighet("0000-GA-fpsak-manuelt-overstyrer", "Overstyrer",
                    "Kan overstyre vilkår, beregning og uttak", Type.ROLLE, 3),
            "0000-ga-fpsak-oppgavestyrer", new Rettighet("0000-GA-fpsak-Oppgavestyrer", "Oppgavestyrer",
                    "Avdelingsleder i LOS – kan fordele og reservere oppgaver", Type.ROLLE, 4),
            "0000-ga-fpsak-veileder", new Rettighet("0000-GA-fpsak-veileder", "Veileder",
                    "Kun lesetilgang til saker", Type.ROLLE, 5),
            "0000-ga-fpsak-drift", new Rettighet("0000-GA-fpsak-drift", "Drift",
                    "Tilgang til forvaltnings- og driftsfunksjoner", Type.ROLLE, 6),
            "0000-ga-strengt_fortrolig_adresse", new Rettighet("0000-GA-Strengt_Fortrolig_Adresse", "Kode 6",
                    "Tilgang til personer med strengt fortrolig adresse", Type.TILGANG, 10),
            "0000-ga-fortrolig_adresse", new Rettighet("0000-GA-Fortrolig_Adresse", "Kode 7",
                    "Tilgang til personer med fortrolig adresse", Type.TILGANG, 11),
            "0000-ga-egne_ansatte", new Rettighet("0000-GA-Egne_ansatte", "Egne ansatte",
                    "Tilgang til skjermede personer (NAV-ansatte)", Type.TILGANG, 12)
    );

    private AnsattRettigheter() {
    }

    public static Rettighet forGruppe(String gruppenavn) {
        if (gruppenavn == null) {
            return new Rettighet("ukjent", "Ukjent gruppe", "Gruppen finnes ikke i VTP_GRUPPER", Type.TILGANG, 99);
        }
        var kjent = RETTIGHETER.get(gruppenavn.toLowerCase(Locale.ROOT));
        return kjent != null ? kjent : new Rettighet(gruppenavn, gruppenavn, "Ukjent gruppe – ingen beskrivelse i VTP", Type.TILGANG, 99);
    }

    public static List<Rettighet> forGrupper(List<NavGruppe> grupper) {
        if (grupper == null) {
            return List.of();
        }
        return grupper.stream()
                .map(g -> forGruppe(g == null ? null : g.name()))
                .sorted(Comparator.comparingInt(Rettighet::sortering).thenComparing(Rettighet::kortnavn))
                .toList();
    }
}
