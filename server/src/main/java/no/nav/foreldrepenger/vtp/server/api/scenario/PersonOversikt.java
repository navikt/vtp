package no.nav.foreldrepenger.vtp.server.api.scenario;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import no.nav.vtp.person.personopplysninger.Adressebeskyttelse;
import no.nav.vtp.person.personopplysninger.Adresser;
import no.nav.vtp.person.personopplysninger.Familierelasjon;
import no.nav.vtp.person.personopplysninger.GeografiskTilknytning;
import no.nav.vtp.person.personopplysninger.Landkode;
import no.nav.vtp.person.personopplysninger.Personstatus;
import no.nav.vtp.person.personopplysninger.Rolle;
import no.nav.vtp.person.personopplysninger.Sivilstand;
import no.nav.vtp.person.personopplysninger.Statsborgerskap;

/**
 * Oppsummering av personer i VTP sitt minne, gruppert per testscenario (familie). Nyeste scenario først.
 * Tekstene lages her slik at innloggingssiden og fp-frontend viser det samme uten egen formateringslogikk.
 */
public final class PersonOversikt {

    private static final Set<Rolle> IKKE_INNLOGGBARE = Set.of(Rolle.BARN, Rolle.PRIVATE_ARBEIDSGIVER);
    private static final DateTimeFormatter DATO = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Map<String, String> PERSONSTATUS = Map.of(
            "UTVA", "Utvandret",
            "DØD", "Død",
            "FOSV", "Forsvunnet",
            "UTPE", "Utgått person",
            "UREG", "Uregistrert",
            "ADNR", "D-nummer",
            "ABNR", "Aktivt BNR",
            "UTAN", "Uten fast bopel",
            "FØDR", "Fødselsregistrert",
            "UFUL", "Ufullstendig fødselsnr");

    /** Avvik er det som skiller personen fra en "vanlig" bosatt norsk statsborger, og bør fremheves. */
    public record MerkelappDto(String tekst, boolean avvik) {
    }

    /** Beskrivelse er f.eks. "MOR · K · født 01.06.1990 (36 år) · gift". */
    public record PersonOppsummeringDto(String fnr, String aktørId, String navn, String beskrivelse, List<MerkelappDto> merkelapper) {
    }

    public record ScenarioDto(List<PersonOppsummeringDto> innloggbare, List<PersonOppsummeringDto> øvrige) {
    }

    private PersonOversikt() {
    }

    public static List<ScenarioDto> scenarioer() {
        return scenarioer(PersonRepository.allePersonerNyesteFørst(), LocalDate.now());
    }

    /**
     * Grupperer personer som henger sammen via familierelasjoner. Rekkefølgen følger første (nyeste) person i hver gruppe.
     */
    public static List<ScenarioDto> scenarioer(List<Person> personerNyesteFørst, LocalDate idag) {
        var oppslag = personerNyesteFørst.stream().collect(Collectors.toMap(PersonOversikt::fnr, p -> p, (a, b) -> a));
        var forelder = new HashMap<String, String>();
        personerNyesteFørst.forEach(p -> forelder.put(fnr(p), fnr(p)));
        for (var p : personerNyesteFørst) {
            for (var r : relasjoner(p)) {
                if (r.relatertTilId() != null && oppslag.containsKey(r.relatertTilId().value())) {
                    union(forelder, fnr(p), r.relatertTilId().value());
                }
            }
        }
        var grupper = new LinkedHashMap<String, List<Person>>();
        for (var p : personerNyesteFørst) {
            grupper.computeIfAbsent(finn(forelder, fnr(p)), k -> new ArrayList<>()).add(p);
        }
        return grupper.values().stream()
                .map(List::reversed) // innenfor et scenario: opprettelsesrekkefølge (typisk søker først)
                .map(g -> {
                    var iScenarioet = g.stream().map(PersonOversikt::fnr).collect(Collectors.toSet());
                    Function<Person, PersonOppsummeringDto> tilDto = p -> tilDto(p, oppslag, iScenarioet, idag);
                    return new ScenarioDto(
                            g.stream().filter(PersonOversikt::erInnloggbar).map(tilDto).toList(),
                            g.stream().filter(p -> !erInnloggbar(p)).map(tilDto).toList());
                })
                .toList();
    }

    static boolean erInnloggbar(Person person) {
        return !IKKE_INNLOGGBARE.contains(person.personopplysninger().rolle());
    }

    private static PersonOppsummeringDto tilDto(Person person, Map<String, Person> oppslag, Set<String> iScenarioet, LocalDate idag) {
        return new PersonOppsummeringDto(fnr(person), "99" + fnr(person), navn(person), beskrivelse(person, idag),
                erInnloggbar(person) ? merkelapper(person, oppslag, iScenarioet, idag) : List.of());
    }

    private static String beskrivelse(Person person, LocalDate idag) {
        var po = person.personopplysninger();
        var deler = new ArrayList<String>();
        Optional.ofNullable(po.rolle()).map(Enum::name).ifPresent(deler::add);
        Optional.ofNullable(po.kjønn()).map(Enum::name).ifPresent(deler::add);
        var fd = po.fødselsdato();
        if (fd != null && fd.isAfter(idag)) {
            deler.add("ufødt, termin " + dato(fd));
        } else if (fd != null) {
            deler.add("født %s (%s)".formatted(dato(fd), alder(fd, idag)));
        }
        gjeldende(po.sivilstand(), Sivilstand::fom, Sivilstand::tom)
                .map(s -> s.sivilstand().name())
                .filter(s -> !"UOPPGITT".equals(s))
                .ifPresent(s -> deler.add(lesbar(s)));
        return String.join(" · ", deler);
    }

    /**
     * Avvik først (kode 6/7, skjermet, død, utland, MEDL), deretter arbeid/inntekt og relasjoner som peker ut av scenarioet.
     * Relasjoner innad i scenarioet er implisitt gjennom grupperingen.
     */
    private static List<MerkelappDto> merkelapper(Person person, Map<String, Person> oppslag, Set<String> iScenarioet, LocalDate idag) {
        var po = person.personopplysninger();
        var lapper = new ArrayList<MerkelappDto>();
        var beskyttelse = Optional.ofNullable(po.adresser()).map(Adresser::adressebeskyttelse).orElse(null);
        if (beskyttelse == Adressebeskyttelse.STRENGT_FORTROLIG) {
            lapper.add(avvik("Kode 6"));
        } else if (beskyttelse == Adressebeskyttelse.FORTROLIG) {
            lapper.add(avvik("Kode 7"));
        }
        if (po.erSkjermet()) {
            lapper.add(avvik("Skjermet / egen ansatt"));
        }
        if (po.dødsdato() != null) {
            lapper.add(avvik("Død " + dato(po.dødsdato())));
        }
        gjeldende(po.personstatus(), Personstatus::fom, Personstatus::tom)
                .map(s -> s.personstatus().name())
                .filter(s -> !"BOSA".equals(s) && !("DØD".equals(s) && po.dødsdato() != null))
                .ifPresent(s -> lapper.add(avvik(PERSONSTATUS.getOrDefault(s, "Personstatus " + s))));
        Optional.ofNullable(po.geografiskTilknytning())
                .filter(g -> g.type() == GeografiskTilknytning.GeografiskTilknytningType.LAND)
                .map(GeografiskTilknytning::land)
                .filter(land -> !Landkode.NORGE.equals(land))
                .ifPresent(land -> lapper.add(avvik("Bosatt i " + land)));
        liste(po.statsborgerskap()).stream().map(Statsborgerskap::land)
                .filter(land -> land != null && !Landkode.NORGE.equals(land)).distinct()
                .forEach(land -> lapper.add(avvik("Statsborger " + land)));
        liste(po.medlemskap()).forEach(m -> lapper.add(avvik("MEDL-unntak %s %s".formatted(tekst(m.land()), periode(m.fom(), m.tom())).strip())));

        liste(person.arbeidsforhold()).forEach(a -> lapper.add(vanlig(arbeidsforhold(a, oppslag, idag))));
        liste(person.registrerteNæringsvirksomheter()).forEach(n ->
                lapper.add(vanlig("Selvstendig næringsdrivende: " + tekst(n.navn() != null ? n.navn() : n.organisasjonsnummer()))));
        if (liste(person.arbeidsforhold()).isEmpty() && liste(person.registrerteNæringsvirksomheter()).isEmpty()) {
            lapper.add(vanlig("Ingen arbeidsforhold"));
        }
        liste(person.ytelser()).forEach(y -> lapper.add(vanlig("%s %s".formatted(ytelse(y.ytelse()), periode(y.fom(), y.tom())).strip())));

        relasjoner(person).stream()
                .filter(r -> r.relatertTilId() != null && !iScenarioet.contains(r.relatertTilId().value()))
                .forEach(r -> {
                    var fnr = r.relatertTilId().value();
                    var navn = Optional.ofNullable(oppslag.get(fnr)).map(PersonOversikt::navn).orElse(fnr);
                    lapper.add(vanlig(r.relasjon().name() + ": " + navn));
                });
        return lapper;
    }

    private static String arbeidsforhold(Arbeidsforhold a, Map<String, Person> oppslag, LocalDate idag) {
        var ident = a.arbeidsgiver() == null ? null : a.arbeidsgiver().identifikator();
        var arbeidsgiver = switch (a.arbeidsgiver()) {
            case Organisasjon o when o.informasjon() != null && o.informasjon().navn() != null -> o.informasjon().navn();
            case PrivatArbeidsgiver p -> Optional.ofNullable(oppslag.get(p.identifikator())).map(PersonOversikt::navn).orElse(ident);
            case null, default -> ident;
        };
        var prefiks = switch (a.arbeidsforholdstype() == null ? "" : a.arbeidsforholdstype().name()) {
            case "FRILANSER_OPPDRAGSTAKER_MED_MER" -> "Frilans: ";
            case "MARITIMT_ARBEIDSFORHOLD" -> "Maritimt: ";
            case "FORENKLET_OPPGJØRSORDNING" -> "Forenklet oppgjør: ";
            default -> "";
        };
        var sb = new StringBuilder(prefiks).append(tekst(arbeidsgiver));
        liste(a.arbeidsavtaler()).stream()
                .max(Comparator.comparing(Arbeidsavtale::fom, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(Arbeidsavtale::stillingsprosent)
                .ifPresent(prosent -> sb.append(' ').append(prosent).append(" %"));
        if (a.ansettelsesperiodeTom() != null && a.ansettelsesperiodeTom().isBefore(idag)) {
            sb.append(" (avsluttet ").append(dato(a.ansettelsesperiodeTom())).append(')');
        } else if (a.ansettelsesperiodeFom() != null && a.ansettelsesperiodeFom().isAfter(idag)) {
            sb.append(" (starter ").append(dato(a.ansettelsesperiodeFom())).append(')');
        }
        liste(a.permisjoner()).stream()
                .filter(p -> (p.fom() == null || !p.fom().isAfter(idag)) && (p.tom() == null || !p.tom().isBefore(idag)))
                .findFirst()
                .ifPresent(p -> sb.append(" – ").append(lesbar(p.permisjonstype().name())));
        return sb.toString();
    }

    private static String ytelse(Enum<?> type) {
        if (type == null) {
            return "Ytelse";
        }
        var t = lesbar(type.name());
        return type.name().length() <= 3 ? type.name() : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private static String alder(LocalDate fødselsdato, LocalDate idag) {
        var periode = Period.between(fødselsdato, idag);
        if (periode.getYears() >= 2) {
            return periode.getYears() + " år";
        }
        var måneder = periode.toTotalMonths();
        return måneder > 0 ? måneder + " mnd" : periode.getDays() + " dager";
    }

    private static MerkelappDto avvik(String tekst) {
        return new MerkelappDto(tekst, true);
    }

    private static MerkelappDto vanlig(String tekst) {
        return new MerkelappDto(tekst, false);
    }

    private static String dato(LocalDate dato) {
        return dato == null ? "" : DATO.format(dato);
    }

    private static String periode(LocalDate fom, LocalDate tom) {
        return fom == null && tom == null ? "" : dato(fom) + "–" + dato(tom);
    }

    private static String lesbar(String verdi) {
        return verdi.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static String tekst(String verdi) {
        return verdi == null ? "ukjent" : verdi;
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

    private static List<Familierelasjon> relasjoner(Person person) {
        return liste(person.personopplysninger().familierelasjoner());
    }

    private static String fnr(Person person) {
        return person.personopplysninger().identifikator().value();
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
