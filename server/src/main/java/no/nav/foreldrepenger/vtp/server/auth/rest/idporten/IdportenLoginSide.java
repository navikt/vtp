package no.nav.foreldrepenger.vtp.server.auth.rest.idporten;

import static no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml.escape;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.ws.rs.core.UriBuilder;
import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.PersonOppsummeringDto;
import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.ScenarioDto;
import no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml;

final class IdportenLoginSide {

    private IdportenLoginSide() {
    }

    static String html(URI location, String state, String nonce, List<ScenarioDto> scenarioer) {
        var innhold = new StringBuilder()
                .append("<h1>Logg inn som testperson</h1>\n")
                .append("<p class=\"ingress\">Personene under finnes i VTP sitt minne (opprettet av autotest). Nyeste testscenario vises øverst. Klikk på et navn for å logge inn.</p>\n")
                .append(manueltSkjema(location, state, nonce));
        if (scenarioer.isEmpty()) {
            innhold.append("<div class=\"tom\">Ingen personer i VTP ennå – kjør en autotest eller opprett et testscenario først.</div>\n");
        } else {
            scenarioer.forEach(s -> innhold.append(kort(location, s)).append('\n'));
        }
        return LoginSideHtml.side("Logg inn – ID-porten (VTP)", innhold.toString());
    }

    private static String manueltSkjema(URI location, String state, String nonce) {
        var action = UriBuilder.fromUri(location).replaceQuery(null).build();
        return """
                <form class="manuell" action="%s" method="get">
                  <label for="code"><strong>Fødselsnummer:</strong></label>
                  %s%s<input type="text" id="code" name="code" inputmode="numeric" autocomplete="off" />
                  <input type="submit" value="Token, takk!" />
                </form>
                """.formatted(escape(action), skjultFelt("state", state), skjultFelt("nonce", nonce));
    }

    private static String skjultFelt(String navn, String verdi) {
        if (verdi == null || verdi.isBlank()) {
            return "";
        }
        return "<input type=\"hidden\" name=\"%s\" value=\"%s\" />".formatted(navn, escape(verdi));
    }

    private static String kort(URI location, ScenarioDto scenario) {
        var personer = scenario.innloggbare().isEmpty() ? scenario.øvrige() : scenario.innloggbare();
        var øvrige = scenario.innloggbare().isEmpty() ? List.<PersonOppsummeringDto>of() : scenario.øvrige();
        var rader = personer.stream().map(p -> personRad(location, p)).collect(Collectors.joining("\n"));
        var øvrigeHtml = øvrige.isEmpty() ? "" : "<div class=\"meta\">Øvrige i scenarioet: %s</div>".formatted(
                øvrige.stream()
                        .map(p -> "<a href=\"%s\">%s</a> (%s)".formatted(escape(lenke(location, p.fnr())), escape(visningsnavn(p)),
                                escape(p.beskrivelse())))
                        .collect(Collectors.joining(", ")));
        return """
                <div class="kort">
                %s
                %s
                </div>""".formatted(rader, øvrigeHtml);
    }

    private static String personRad(URI location, PersonOppsummeringDto p) {
        var meta = "Fnr <code>%s</code>".formatted(escape(p.fnr())) + (p.beskrivelse().isEmpty() ? "" : " · " + escape(p.beskrivelse()));
        var merkelapper = p.merkelapper().stream()
                .map(m -> "<li class=\"merkelapp%s\">%s</li>".formatted(m.avvik() ? " advarsel" : "", escape(m.tekst())))
                .collect(Collectors.joining());
        return """
                <div class="person">
                  <h2><a class="logginn" href="%s">%s</a></h2>
                  <div class="meta">%s</div>
                  <ul class="merkelapper">%s</ul>
                </div>""".formatted(escape(lenke(location, p.fnr())), escape(visningsnavn(p)), meta, merkelapper);
    }

    private static String visningsnavn(PersonOppsummeringDto p) {
        return p.navn() == null || p.navn().isBlank() ? p.fnr() : p.navn();
    }

    private static URI lenke(URI location, String fnr) {
        return UriBuilder.fromUri(location).queryParam("code", fnr).build();
    }
}
