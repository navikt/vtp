package no.nav.foreldrepenger.vtp.server.auth.rest.idporten;

import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.person;
import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.relasjon;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt;
import no.nav.vtp.person.Person;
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

class IdportenLoginSideTest {

    private static final URI LOCATION = URI.create("http://localhost:9100/oauth2/callback?state=s1&nonce=n1");

    @Test
    void listerPersonerMedInnloggingslenkeOgManueltSkjema() {
        var mor = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 6, 1), Adressebeskyttelse.STRENGT_FORTROLIG,
                relasjon(Relasjon.BARN, "33333333333"), relasjon(Relasjon.SAMBOER, "99999999999"));
        var barn = person("33333333333", "Barn", Rolle.BARN, Kjønn.K, LocalDate.of(2024, 1, 1), Adressebeskyttelse.UGRADERT);

        var html = IdportenLoginSide.html(LOCATION, "s1", "n1", PersonOversikt.scenarioer(List.of(mor, barn)),
                LocalDate.of(2026, 12, 3));

        assertThat(html).contains("href=\"http://localhost:9100/oauth2/callback?state=s1&amp;nonce=n1&amp;code=11111111111\"");
        assertThat(html).contains("Mor Testesen").contains("36 år").contains("Kode 6");
        assertThat(html).doesNotContain("BARN: Barn Testesen").contains("SAMBOER: 99999999999");
        assertThat(html).contains("action=\"http://localhost:9100/oauth2/callback\"")
                .contains("name=\"state\" value=\"s1\"")
                .contains("name=\"nonce\" value=\"n1\"")
                .doesNotContain("nounce");
        assertThat(html).contains("Øvrige i scenarioet");
    }

    @Test
    void viserArbeidNæringYtelserOgAvvik() {
        var idag = LocalDate.of(2026, 12, 3);
        var basis = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 6, 1), Adressebeskyttelse.UGRADERT);
        var po = new Personopplysninger(basis.personopplysninger().identifikator(), basis.personopplysninger().uuid(), Rolle.MOR,
                basis.personopplysninger().navn(), LocalDate.of(1990, 6, 1), null, null, Kjønn.K,
                new GeografiskTilknytning("SWE", GeografiskTilknytning.GeografiskTilknytningType.LAND), List.of(),
                List.of(new Statsborgerskap("NOR"), new Statsborgerskap("SWE")),
                List.of(new Sivilstand(Sivilstand.Type.GIFT, LocalDate.of(2015, 1, 1), null)),
                List.of(new Personstatus(Personstatus.Type.UTVA, LocalDate.of(2025, 1, 1), null)),
                List.of(), new Adresser(List.of(), Adressebeskyttelse.UGRADERT), false);
        var arbeid = new Arbeidsforhold(new Organisasjon(new Orgnummer("999999999"), "1", new Organisasjon.Detaljer("Bedrift AS", null)),
                LocalDate.of(2020, 1, 1), null, Arbeidsforholdstype.ORDINÆRT_ARBEIDSFORHOLD,
                List.of(new Arbeidsavtale(null, 80, null, null, LocalDate.of(2020, 1, 1), null)), List.of(), 1L);
        var frilans = new Arbeidsforhold(new Organisasjon(new Orgnummer("888888888"), "2", null),
                LocalDate.of(2018, 1, 1), LocalDate.of(2019, 1, 1), Arbeidsforholdstype.FRILANSER_OPPDRAGSTAKER_MED_MER,
                List.of(), List.of(), 2L);
        var mor = new Person(po, List.of(arbeid, frilans), List.of(),
                List.of(new Ytelse(YtelseType.SYKEPENGER, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 1), 1000, 100)), List.of(),
                List.of(new RegistrertNæringsvirksomhet("777777777", "Mors Enkeltpersonforetak", "ENK", null, null, "Frisør")));
        var barn = person("33333333333", "Barn", Rolle.BARN, Kjønn.K, LocalDate.of(2026, 9, 3), Adressebeskyttelse.UGRADERT);
        var ufødt = person("44444444444", "Ufødt", Rolle.BARN, Kjønn.M, LocalDate.of(2027, 2, 1), Adressebeskyttelse.UGRADERT);

        var html = IdportenLoginSide.html(LOCATION, "s1", "n1",
                List.of(new PersonOversikt.ScenarioDto(PersonOversikt.allePersoner(List.of(mor)),
                        PersonOversikt.allePersoner(List.of(barn, ufødt)))), idag);

        assertThat(html).contains("Bedrift AS 80 %")
                .contains("Frilans: 888888888 (avsluttet 2019-01-01)")
                .contains("Selvstendig næringsdrivende: Mors Enkeltpersonforetak")
                .contains("Sykepenger 2026-01-01–2026-03-01")
                .contains("Utvandret").contains("Bosatt i SWE").contains("Statsborger SWE").doesNotContain("Statsborger NOR")
                .contains("gift")
                .contains("født 2026-09-03 (3 mnd)")
                .contains("ufødt, termin 2027-02-01")
                .doesNotContain("Ingen arbeidsforhold");
    }

    @Test
    void viserTomTilstand() {
        var html = IdportenLoginSide.html(LOCATION, null, null, List.of(), LocalDate.now());
        assertThat(html).contains("Ingen personer i VTP ennå").doesNotContain("name=\"state\"");
    }
}
