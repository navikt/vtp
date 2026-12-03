package no.nav.vtp.person;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import no.nav.vtp.person.arbeidsforhold.Organisasjon;
import no.nav.vtp.person.ident.Orgnummer;
import no.nav.vtp.person.ident.PersonIdent;
import no.nav.vtp.person.næring.RegistrertNæringsvirksomhet;
import no.nav.vtp.person.personopplysninger.Familierelasjon;

public class PersonRepository {

    private static final Map<String, Person> PERSONER = new ConcurrentHashMap<>();
    private static final Map<String, Long> REGISTRERINGSREKKEFØLGE = new ConcurrentHashMap<>();
    private static final AtomicLong SEKVENS = new AtomicLong();

    public static Set<String> alleIdenter() {
        return PERSONER.keySet();
    }

    /**
     * Alle personer sortert med sist registrerte først. Oppdateringer av en eksisterende person endrer ikke rekkefølgen.
     */
    public static List<Person> allePersonerNyesteFørst() {
        return PERSONER.values().stream()
                .sorted(Comparator.comparingLong(PersonRepository::registreringsrekkefølge).reversed())
                .toList();
    }

    public static long registreringsrekkefølge(Person person) {
        return REGISTRERINGSREKKEFØLGE.getOrDefault(person.personopplysninger().identifikator().value(), 0L);
    }

    public static void leggTilPerson(Person person) {
        var ident = person.personopplysninger().identifikator().value();
        REGISTRERINGSREKKEFØLGE.computeIfAbsent(ident, i -> SEKVENS.incrementAndGet());
        PERSONER.put(ident, person);
    }

    public static void leggTilPersoner(List<Person> personer) {
        personer.forEach(PersonRepository::leggTilPerson);
    }

    public static Person hentPerson(String ident) {
        if (ident == null) {
            return null;
        }
        if (ident.length() == 13) { // Aktørid
            var fnr = ident.replaceFirst("99", "");
            return PERSONER.get(fnr);
        }
        return PERSONER.get(ident);
    }

    public static PersonIdent hentBarnForPerson(String ident) {
        var barn = hentPerson(ident).personopplysninger().familierelasjoner().stream()
                .filter(r -> r.relasjon() == Familierelasjon.Relasjon.BARN)
                .map(Familierelasjon::relatertTilId)
                .toList();
        if (barn.size() > 1) {
            throw new IllegalStateException("Person %s har %d barn — ytelsevedtak støtter kun én pleietrengende. Bruk et testscenario med kun ett barn.".formatted(ident, barn.size()));
        }
        return barn.stream().findFirst().orElseThrow();
    }

    public static Optional<Person> hentPerson(UUID uuid) {
        return PERSONER.values().stream().filter(p -> p.personopplysninger().uuid().equals(uuid)).findFirst();
    }

    public static Optional<Organisasjon> hentInformasjonOmArbeidsforhold(Orgnummer orgnummer) {
        var organisasjon = alleRegistrerteOrganisasjoner().stream()
                .filter(o -> o.orgnummer().equals(orgnummer))
                .findFirst();
        if (organisasjon.isPresent()) {
            return organisasjon;
        }
        return hentRegistrertNæringsvirksomhet(orgnummer.value())
                .map(virksomhet -> new Organisasjon(
                        orgnummer,
                        null,
                        new Organisasjon.Detaljer(virksomhet.navn(), null)));
    }

    public static Optional<RegistrertNæringsvirksomhet> hentRegistrertNæringsvirksomhet(String organisasjonsnummer) {
        if (organisasjonsnummer == null) {
            return Optional.empty();
        }
        return PERSONER.values().stream()
                .flatMap(person -> person.registrerteNæringsvirksomheter().stream())
                .filter(virksomhet -> organisasjonsnummer.equals(virksomhet.organisasjonsnummer()))
                .findFirst();
    }

    // TODO: Flytt ut?
    public static Set<Organisasjon> alleRegistrerteOrganisasjoner() {
        var alleOrgnummereFraRegistrerteArbeidsforhold = PERSONER.values().stream()
                .flatMap(p -> p.arbeidsforhold().stream())
                .filter(a -> a.arbeidsgiver() instanceof Organisasjon)
                .map(a -> ((Organisasjon) a.arbeidsgiver()))
                .collect(Collectors.toSet());
        var alleOrgnummerFraInntektopplysninger = PERSONER.values().stream()
                .flatMap(p -> p.inntekt().stream())
                .filter(a -> a.arbeidsgiver() instanceof Organisasjon)
                .map(a -> ((Organisasjon) a.arbeidsgiver()))
                .collect(Collectors.toSet());
        return Stream.concat(alleOrgnummereFraRegistrerteArbeidsforhold.stream(), alleOrgnummerFraInntektopplysninger.stream())
                .collect(Collectors.toSet());
    }
}
