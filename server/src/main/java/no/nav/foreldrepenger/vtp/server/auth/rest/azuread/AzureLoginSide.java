package no.nav.foreldrepenger.vtp.server.auth.rest.azuread;

import static no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml.escape;
import static no.nav.foreldrepenger.vtp.server.auth.rest.Oauth2RequestParameterNames.CODE;

import java.net.URI;
import java.util.Collection;
import java.util.Comparator;
import java.util.stream.Collectors;

import jakarta.ws.rs.core.UriBuilder;
import no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml;
import no.nav.vtp.ansatt.NavAnsatt;

final class AzureLoginSide {

    private AzureLoginSide() {
    }

    static String html(URI location, Collection<NavAnsatt> ansatte) {
        var innhold = new StringBuilder()
                .append("<h1>Velg saksbehandler</h1>\n")
                .append("<p class=\"ingress\">Klikk på et navn for å logge inn. Rettighetene kommer fra AD-gruppene i <code>VTP_GRUPPER</code>/<code>VTP_ANSATTE</code>.</p>\n");
        if (ansatte.isEmpty()) {
            innhold.append("<div class=\"tom\">Ingen ansatte er konfigurert i VTP. Sett <code>VTP_ANSATTE</code> og <code>VTP_GRUPPER</code>.</div>\n");
        } else {
            innhold.append(ansatte.stream()
                    .sorted(Comparator.comparing(NavAnsatt::ident, String.CASE_INSENSITIVE_ORDER))
                    .map(a -> kort(location, a))
                    .collect(Collectors.joining("\n")));
        }
        return LoginSideHtml.side("Velg saksbehandler", innhold.toString());
    }

    private static String kort(URI location, NavAnsatt ansatt) {
        var lenke = UriBuilder.fromUri(location).queryParam(CODE, ansatt.ident()).build();
        var rettigheter = AnsattRettigheter.forGrupper(ansatt.groups());
        var merkelapper = rettigheter.stream()
                .map(r -> "<li class=\"merkelapp%s\" title=\"%s\">%s</li>".formatted(
                        r.type() == AnsattRettigheter.Type.TILGANG ? " advarsel" : "",
                        escape(r.gruppe()), escape(r.kortnavn())))
                .collect(Collectors.joining());
        var beskrivelser = rettigheter.stream()
                .map(r -> "<li><strong>%s:</strong> %s</li>".formatted(escape(r.kortnavn()), escape(r.beskrivelse())))
                .collect(Collectors.joining());
        return """
                <div class="kort">
                  <h2><a class="logginn" href="%s">%s</a></h2>
                  <div class="meta">Ident <code>%s</code> · Enhet <code>%s</code></div>
                  <ul class="merkelapper">%s</ul>
                  <ul class="meta">%s</ul>
                </div>""".formatted(escape(lenke), escape(ansatt.displayName()), escape(ansatt.ident()),
                escape(ansatt.streetAddress()), merkelapper, beskrivelser);
    }
}
