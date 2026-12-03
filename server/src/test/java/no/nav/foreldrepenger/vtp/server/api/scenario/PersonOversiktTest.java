package no.nav.foreldrepenger.vtp.server.api.scenario;

import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.person;
import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.relasjon;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.MerkelappDto;
import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.PersonOppsummeringDto;
import no.nav.vtp.person.Person;
import no.nav.vtp.person.PersonRepository;
import no.nav.vtp.person.arbeidsforhold.Arbeidsavtale;
import no.nav.vtp.person.arbeidsforhold.Arbeidsforhold;
import no.nav.vtp.person.arbeidsforhold.Arbeidsforholdstype;
import no.nav.vtp.person.arbeidsforhold.Organisasjon;
import no.nav.vtp.person.ident.Orgnummer;
import no.nav.vtp.person.næring.RegistrertNæringsvirksomhet;
import no.nav.vtp.person.personopplysninger.Adressebeskyttelse;
import no.nav.vtp.person.personopplysninger.Adresser;
import no.nav.vtp.person.personopplysninger.Familierelasjon.Relasjon;
import no.nav.vtp.person.personopplysninger.GeografiskTilknytning;
import no.nav.vtp.person.personopplysninger.Kjønn;
import no.nav.vtp.person.personopplysninger.Personopplysninger;
import no.nav.vtp.person.personopplysninger.Personstatus;
import no.nav.vtp.person.personopplysninger.Rolle;
import no.nav.vtp.person.personopplysninger.Sivilstand;
import no.nav.vtp.person.personopplysninger.Statsborgerskap;
import no.nav.vtp.person.ytelse.Ytelse;
import no.nav.vtp.person.ytelse.YtelseType;

class PersonOversiktTest {

    private static final LocalDate IDAG = LocalDate.of(2026, 12, 3);

    @Test
    void grupperFamilieOgSkillerUtBarn() {
        var mor = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 1, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.EKTE, "22222222222"), relasjon(Relasjon.BARN, "33333333333"), relasjon(Relasjon.SAMBOER, "99999999999"));
        var far = person("22222222222", "Far", Rolle.FAR, Kjønn.M, LocalDate.of(1989, 1, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.EKTE, "11111111111"));
        var barn = person("33333333333", "Barn", Rolle.BARN, Kjønn.K, LocalDate.of(2026, 9, 3), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.MOR, "11111111111"));
        var annen = person("44444444444", "Annen", Rolle.MOR, Kjønn.K, LocalDate.of(1995, 1, 1), Adressebeskyttelse.FORTROLIG);

        var scenarioer = PersonOversikt.scenarioer(List.of(annen, barn, far, mor), IDAG);

        assertThat(scenarioer).hasSize(2);
        assertThat(scenarioer.get(0).innloggbare()).extracting(PersonOppsummeringDto::fnr).containsExactly("44444444444");
        assertThat(scenarioer.get(0).innloggbare().getFirst().merkelapper()).contains(new MerkelappDto("Kode 7", true));
        assertThat(scenarioer.get(1).innloggbare()).extracting(PersonOppsummeringDto::fnr).containsExactly("11111111111", "22222222222");
        assertThat(scenarioer.get(1).øvrige()).extracting(PersonOppsummeringDto::beskrivelse)
                .containsExactly("BARN · K · født 03.09.2026 (3 mnd)");

        var morDto = scenarioer.get(1).innloggbare().getFirst();
        assertThat(morDto.navn()).isEqualTo("Mor Testesen");
        assertThat(morDto.aktørId()).isEqualTo("9911111111111");
        assertThat(morDto.beskrivelse()).isEqualTo("MOR · K · født 01.01.1990 (36 år)");
        // Relasjoner innad i scenarioet er implisitte, bare relasjoner ut av scenarioet vises
        assertThat(morDto.merkelapper()).extracting(MerkelappDto::tekst)
                .containsExactly("Ingen arbeidsforhold", "SAMBOER: 99999999999");
    }

    @Test
    void lagerMerkelapperForArbeidNæringYtelserOgAvvik() {
        var basis = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 6, 1), Adressebeskyttelse.UGRADERT);
        var po = new Personopplysninger(basis.personopplysninger().identifikator(), basis.personopplysninger().uuid(), Rolle.MOR,
                basis.personopplysninger().navn(), LocalDate.of(1990, 6, 1), null, null, Kjønn.K,
                new GeografiskTilknytning("SWE", GeografiskTilknytning.GeografiskTilknytningType.LAND), List.of(),
                List.of(new Statsborgerskap("NOR"), new Statsborgerskap("SWE")),
                List.of(new Sivilstand(Sivilstand.Type.GIFT, LocalDate.of(2015, 1, 1), null)),
                List.of(new Personstatus(Personstatus.Type.UTVA, LocalDate.of(2025, 1, 1), null)),
                List.of(), new Adresser(List.of(), Adressebeskyttelse.STRENGT_FORTROLIG), false);
        var arbeid = new Arbeidsforhold(new Organisasjon(new Orgnummer("999999999"), "1", new Organisasjon.Detaljer("Bedrift AS", null)),
                LocalDate.of(2020, 1, 1), null, Arbeidsforholdstype.ORDINÆRT_ARBEIDSFORHOLD,
                List.of(new Arbeidsavtale(null, 80, null, null, LocalDate.of(2020, 1, 1), null)), List.of(), 1L);
        var frilans = new Arbeidsforhold(new Organisasjon(new Orgnummer("888888888"), "2", null),
                LocalDate.of(2018, 1, 1), LocalDate.of(2019, 1, 1), Arbeidsforholdstype.FRILANSER_OPPDRAGSTAKER_MED_MER,
                List.of(), List.of(), 2L);
        var mor = new Person(po, List.of(arbeid, frilans), List.of(),
                List.of(new Ytelse(YtelseType.SYKEPENGER, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 1), 1000, 100)), List.of(),
                List.of(new RegistrertNæringsvirksomhet("777777777", "Mors Enkeltpersonforetak", "ENK", null, null, "Frisør")));

        var dto = PersonOversikt.scenarioer(List.of(mor), IDAG).getFirst().innloggbare().getFirst();

        assertThat(dto.beskrivelse()).isEqualTo("MOR · K · født 01.06.1990 (36 år) · gift");
        assertThat(dto.merkelapper()).containsExactly(
                new MerkelappDto("Kode 6", true),
                new MerkelappDto("Utvandret", true),
                new MerkelappDto("Bosatt i SWE", true),
                new MerkelappDto("Statsborger SWE", true),
                new MerkelappDto("Bedrift AS 80 %", false),
                new MerkelappDto("Frilans: 888888888 (avsluttet 01.01.2019)", false),
                new MerkelappDto("Selvstendig næringsdrivende: Mors Enkeltpersonforetak", false),
                new MerkelappDto("Sykepenger 01.01.2026–01.03.2026", false));
    }

    @Test
    void ufødtBarnFårTermin() {
        var mor = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 6, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.BARN, "44444444444"));
        var ufødt = person("44444444444", "Ufødt", Rolle.BARN, Kjønn.M, LocalDate.of(2027, 2, 1), Adressebeskyttelse.UGRADERT);

        var scenario = PersonOversikt.scenarioer(List.of(ufødt, mor), IDAG).getFirst();

        assertThat(scenario.øvrige().getFirst().beskrivelse()).isEqualTo("BARN · M · ufødt, termin 01.02.2027");
        assertThat(scenario.øvrige().getFirst().merkelapper()).isEmpty();
    }

    @Test
    void repositoryReturnererNyesteFørstOgOppdateringBeholderRekkefølge() {
        var eldst = person("55555555551", "Eldst", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 1, 1), Adressebeskyttelse.UGRADERT);
        var nyest = person("55555555552", "Nyest", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 1, 1), Adressebeskyttelse.UGRADERT);
        PersonRepository.leggTilPerson(eldst);
        PersonRepository.leggTilPerson(nyest);
        PersonRepository.leggTilPerson(eldst);

        var identer = PersonRepository.allePersonerNyesteFørst().stream()
                .map(p -> p.personopplysninger().identifikator().value())
                .filter(f -> f.startsWith("5555555555"))
                .toList();
        assertThat(identer).containsExactly("55555555552", "55555555551");
    }
}
