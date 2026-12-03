package no.nav.foreldrepenger.vtp.server.auth.rest.idporten;

import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.person;
import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.relasjon;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt;
import no.nav.vtp.person.personopplysninger.Adressebeskyttelse;
import no.nav.vtp.person.personopplysninger.Familierelasjon.Relasjon;
import no.nav.vtp.person.personopplysninger.Kjønn;
import no.nav.vtp.person.personopplysninger.Rolle;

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
    void viserTomTilstand() {
        var html = IdportenLoginSide.html(LOCATION, null, null, List.of(), LocalDate.now());
        assertThat(html).contains("Ingen personer i VTP ennå").doesNotContain("name=\"state\"");
    }
}
