package no.nav.foreldrepenger.vtp.server.api.scenario;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import no.nav.vtp.person.Person;
import no.nav.vtp.person.PersonRepository;
import no.nav.vtp.person.arbeidsforhold.Arbeidsavtale;
import no.nav.vtp.person.arbeidsforhold.Arbeidsforhold;
import no.nav.vtp.person.arbeidsforhold.Organisasjon;
import no.nav.vtp.person.arbeidsforhold.PrivatArbeidsgiver;
import no.nav.vtp.person.personopplysninger.Adresser;
import no.nav.vtp.person.personopplysninger.Familierelasjon;
import no.nav.vtp.person.personopplysninger.GeografiskTilknytning;
import no.nav.vtp.person.personopplysninger.Personstatus;
import no.nav.vtp.person.personopplysninger.Rolle;
import no.nav.vtp.person.personopplysninger.Sivilstand;
import no.nav.vtp.person.personopplysninger.Statsborgerskap;

/**
 * Oppsummering av personer i VTP sitt minne, gruppert per testscenario (familie). Nyeste scenario først.
 */
public final class PersonOversikt {

    private static final Set<Rolle> IKKE_INNLOGGBARE = Set.of(Rolle.BARN, Rolle.PRIVATE_ARBEIDSGIVER);

    public record RelasjonDto(String relasjon, String fnr, String navn) {
    }

    public record ArbeidsforholdDto(String arbeidsgiver, String arbeidsgiverIdent, String type, LocalDate fom, LocalDate tom,
                                    Integer stillingsprosent, String gjeldendePermisjon) {
    }

    public record NæringDto(String orgnummer, String navn, String næring) {
    }

    public record YtelseDto(String type, LocalDate fom, LocalDate tom) {
    }

    public record MedlemskapsunntakDto(String land, String dekning, LocalDate fom, LocalDate tom) {
    }

    public record PersonOppsummeringDto(String fnr, String aktørId, String navn, String kjønn, LocalDate fødselsdato,
                                        LocalDate dødsdato, String rolle, String adressebeskyttelse, boolean erSkjermet,
                                        String sivilstand, String personstatus, String bostedsland, List<String> statsborgerskap,
                                        List<ArbeidsforholdDto> arbeidsforhold, List<NæringDto> næringer, List<YtelseDto> ytelser,
                                        List<MedlemskapsunntakDto> medlemskapsunntak, List<RelasjonDto> relasjoner) {
    }

    public record ScenarioDto(List<PersonOppsummeringDto> innloggbare, List<PersonOppsummeringDto> øvrige) {
    }

    private PersonOversikt() {
    }

    public static List<PersonOppsummeringDto> allePersoner() {
        return allePersoner(PersonRepository.allePersonerNyesteFørst());
    }

    public static List<PersonOppsummeringDto> allePersoner(List<Person> personerNyesteFørst) {
        var oppslag = oppslag(personerNyesteFørst);
        return personerNyesteFørst.stream().map(p -> tilDto(p, oppslag)).toList();
    }

    public static List<ScenarioDto> scenarioer() {
        return scenarioer(PersonRepository.allePersonerNyesteFørst());
    }

    /**
     * Grupperer personer som henger sammen via familierelasjoner. Rekkefølgen følger første (nyeste) person i hver gruppe.
     */
    public static List<ScenarioDto> scenarioer(List<Person> personerNyesteFørst) {
        var oppslag = oppslag(personerNyesteFørst);
        var forelder = new HashMap<String, String>();
        personerNyesteFørst.forEach(p -> forelder.put(fnr(p), fnr(p)));
        for (var p : personerNyesteFørst) {
            for (var r : relasjoner(p)) {
                var relatert = r.relatertTilId() == null ? null : r.relatertTilId().value();
                if (relatert != null && oppslag.containsKey(relatert)) {
                    union(forelder, fnr(p), relatert);
                }
            }
        }
        var grupper = new LinkedHashMap<String, List<Person>>();
        for (var p : personerNyesteFørst) {
            grupper.computeIfAbsent(finn(forelder, fnr(p)), k -> new ArrayList<>()).add(p);
        }
        return grupper.values().stream()
                .map(g -> g.reversed()) // innenfor et scenario: opprettelsesrekkefølge (typisk søker først)
                .map(g -> new ScenarioDto(
                        g.stream().filter(PersonOversikt::erInnloggbar).map(p -> tilDto(p, oppslag)).toList(),
                        g.stream().filter(p -> !erInnloggbar(p)).map(p -> tilDto(p, oppslag)).toList()))
                .toList();
    }

    static boolean erInnloggbar(Person person) {
        return !IKKE_INNLOGGBARE.contains(person.personopplysninger().rolle());
    }

    private static PersonOppsummeringDto tilDto(Person person, Map<String, Person> oppslag) {
        var po = person.personopplysninger();
        var relasjoner = relasjoner(person).stream()
                .filter(r -> r.relatertTilId() != null)
                .map(r -> new RelasjonDto(navnPå(r.relasjon()), r.relatertTilId().value(),
                        Optional.ofNullable(oppslag.get(r.relatertTilId().value())).map(PersonOversikt::navn).orElse(null)))
                .toList();
        return new PersonOppsummeringDto(
                fnr(person),
                po.identifikator() == null ? null : "99" + po.identifikator().value(),
                navn(person),
                navnPå(po.kjønn()),
                po.fødselsdato(),
                po.dødsdato(),
                navnPå(po.rolle()),
                Optional.ofNullable(po.adresser()).map(Adresser::adressebeskyttelse).map(Enum::name).orElse(null),
                po.erSkjermet(),
                gjeldende(po.sivilstand(), Sivilstand::fom, Sivilstand::tom).map(s -> navnPå(s.sivilstand())).orElse(null),
                gjeldende(po.personstatus(), Personstatus::fom, Personstatus::tom).map(s -> navnPå(s.personstatus())).orElse(null),
                Optional.ofNullable(po.geografiskTilknytning())
                        .filter(g -> g.type() == GeografiskTilknytning.GeografiskTilknytningType.LAND)
                        .map(GeografiskTilknytning::land).orElse(null),
                liste(po.statsborgerskap()).stream().map(Statsborgerskap::land).filter(Objects::nonNull).distinct().toList(),
                liste(person.arbeidsforhold()).stream().map(a -> tilDto(a, oppslag)).toList(),
                liste(person.registrerteNæringsvirksomheter()).stream()
                        .map(n -> new NæringDto(n.organisasjonsnummer(), n.navn(), n.næringskodeBeskrivelse())).toList(),
                liste(person.ytelser()).stream().map(y -> new YtelseDto(navnPå(y.ytelse()), y.fom(), y.tom())).toList(),
                liste(po.medlemskap()).stream()
                        .map(m -> new MedlemskapsunntakDto(m.land(), navnPå(m.trygdedekning()), m.fom(), m.tom())).toList(),
                relasjoner);
    }

    private static ArbeidsforholdDto tilDto(Arbeidsforhold a, Map<String, Person> oppslag) {
        var ident = a.arbeidsgiver() == null ? null : a.arbeidsgiver().identifikator();
        var arbeidsgiverNavn = switch (a.arbeidsgiver()) {
            case Organisasjon o when o.informasjon() != null && o.informasjon().navn() != null -> o.informasjon().navn();
            case PrivatArbeidsgiver p -> Optional.ofNullable(oppslag.get(p.identifikator())).map(PersonOversikt::navn).orElse(ident);
            case null, default -> ident;
        };
        var stillingsprosent = liste(a.arbeidsavtaler()).stream()
                .max(Comparator.comparing(Arbeidsavtale::fom, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(Arbeidsavtale::stillingsprosent)
                .orElse(null);
        var idag = LocalDate.now();
        var permisjon = liste(a.permisjoner()).stream()
                .filter(p -> (p.fom() == null || !p.fom().isAfter(idag)) && (p.tom() == null || !p.tom().isBefore(idag)))
                .map(p -> navnPå(p.permisjonstype()))
                .findFirst()
                .orElse(null);
        return new ArbeidsforholdDto(arbeidsgiverNavn, ident, navnPå(a.arbeidsforholdstype()), a.ansettelsesperiodeFom(),
                a.ansettelsesperiodeTom(), stillingsprosent, permisjon);
    }

    /**
     * Periode uten tom-dato, ellers den med senest fom.
     */
    private static <T> Optional<T> gjeldende(List<T> perioder, Function<T, LocalDate> fom, Function<T, LocalDate> tom) {
        var alle = liste(perioder);
        return alle.stream().filter(p -> tom.apply(p) == null).findFirst()
                .or(() -> alle.stream().max(Comparator.comparing(fom, Comparator.nullsFirst(Comparator.naturalOrder()))));
    }

    private static <T> List<T> liste(List<T> liste) {
        return liste == null ? List.of() : liste;
    }

    static String navn(Person person) {
        var navn = person.personopplysninger().navn();
        if (navn == null) {
            return null;
        }
        return Stream.of(navn.fornavn(), navn.mellomnavn(), navn.etternavn())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
    }

    private static Map<String, Person> oppslag(List<Person> personer) {
        return personer.stream().collect(Collectors.toMap(PersonOversikt::fnr, p -> p, (a, b) -> a));
    }

    private static List<Familierelasjon> relasjoner(Person person) {
        return Optional.ofNullable(person.personopplysninger().familierelasjoner()).orElse(List.of());
    }

    private static String fnr(Person person) {
        return person.personopplysninger().identifikator().value();
    }

    private static String navnPå(Enum<?> verdi) {
        return verdi == null ? null : verdi.name();
    }

    private static String finn(Map<String, String> forelder, String x) {
        var rot = x;
        while (!forelder.get(rot).equals(rot)) {
            rot = forelder.get(rot);
        }
        forelder.put(x, rot);
        return rot;
    }

    private static void union(Map<String, String> forelder, String a, String b) {
        var ra = finn(forelder, a);
        var rb = finn(forelder, b);
        if (!ra.equals(rb)) {
            forelder.put(rb, ra);
        }
    }
}
