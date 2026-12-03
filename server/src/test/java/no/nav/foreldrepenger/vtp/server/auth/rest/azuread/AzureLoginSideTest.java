package no.nav.foreldrepenger.vtp.server.auth.rest.azuread;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import no.nav.vtp.ansatt.NavAnsatt;
import no.nav.vtp.ansatt.NavGruppe;

class AzureLoginSideTest {

    @Test
    void oversetterKjenteGrupperOgFallbackForUkjente() {
        assertThat(AnsattRettigheter.forGruppe("0000-GA-fpsak-beslutter").kortnavn()).isEqualTo("Beslutter");
        assertThat(AnsattRettigheter.forGruppe("0000-ga-strengt_fortrolig_adresse").kortnavn()).isEqualTo("Kode 6");
        assertThat(AnsattRettigheter.forGruppe("0000-GA-noe-nytt").kortnavn()).isEqualTo("0000-GA-noe-nytt");
    }

    @Test
    void viserRettigheterSortertOgEscaper() {
        var beslutter = new NavAnsatt("B123456", UUID.randomUUID(), "Birger <Beslutter>", "Birger", "Beslutter", "b@example.com", "4867",
                List.of(new NavGruppe(UUID.randomUUID(), "0000-GA-fpsak-beslutter"), new NavGruppe(UUID.randomUUID(), "0000-GA-fpsak-saksbehandler")));
        var saksbehandler = new NavAnsatt("A123456", UUID.randomUUID(), "Sara", "Sara", "Saksbehandler", "s@example.com", "4867",
                List.of(new NavGruppe(UUID.randomUUID(), "0000-GA-fpsak-saksbehandler")));

        var html = AzureLoginSide.html(URI.create("http://localhost/callback?state=abc"), List.of(beslutter, saksbehandler));

        assertThat(html).contains("Birger &lt;Beslutter&gt;").doesNotContain("Birger <Beslutter>");
        assertThat(html).contains("<a class=\"kort klikkbar\" href=\"http://localhost/callback?state=abc&amp;code=B123456\">");
        assertThat(html).contains("<main class=\"bred\">").contains("class=\"rutenett\"");
        assertThat(html).contains("Kan godkjenne vedtak i totrinnskontroll");
        assertThat(html.indexOf("A123456")).isLessThan(html.indexOf("B123456"));
        assertThat(html.indexOf(">Saksbehandler<", html.indexOf("B123456"))).isLessThan(html.indexOf(">Beslutter<", html.indexOf("B123456")));
    }
}
