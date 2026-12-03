package no.nav.foreldrepenger.vtp.server.auth.rest.idporten;

import static no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml.escape;

import java.net.URI;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.ws.rs.core.UriBuilder;
import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.PersonOppsummeringDto;
import no.nav.foreldrepenger.vtp.server.api.scenario.PersonOversikt.ScenarioDto;
import no.nav.foreldrepenger.vtp.server.auth.rest.LoginSideHtml;

final class IdportenLoginSide {

    private IdportenLoginSide() {
    }

    static String html(URI location, String state, String nonce, List<ScenarioDto> scenarioer, LocalDate idag) {
        var innhold = new StringBuilder()
                .append("<h1>Logg inn som testperson</h1>\n")
                .append("<p class=\"ingress\">Personene under finnes i VTP sitt minne (opprettet av autotest). Nyeste testscenario vises øverst. Klikk på et navn for å logge inn.</p>\n")
                .append(manueltSkjema(location, state, nonce));
        if (scenarioer.isEmpty()) {
            innhold.append("<div class=\"tom\">Ingen personer i VTP ennå – kjør en autotest eller opprett et testscenario først.</div>\n");
        } else {
            scenarioer.forEach(s -> innhold.append(kort(location, s, idag)).append('\n'));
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

    private static String kort(URI location, ScenarioDto scenario, LocalDate idag) {
        var personer = scenario.innloggbare().isEmpty() ? scenario.øvrige() : scenario.innloggbare();
        var øvrige = scenario.innloggbare().isEmpty() ? List.<PersonOppsummeringDto>of() : scenario.øvrige();
        var iScenarioet = Stream.concat(scenario.innloggbare().stream(), scenario.øvrige().stream())
                .map(PersonOppsummeringDto::fnr)
                .collect(Collectors.toSet());
        var rader = personer.stream().map(p -> personRad(location, p, idag, iScenarioet)).collect(Collectors.joining("\n"));
        var øvrigeHtml = øvrige.isEmpty() ? "" : "<div class=\"meta\">Øvrige i scenarioet: %s</div>".formatted(
                øvrige.stream().map(p -> øvrigPerson(location, p, idag)).collect(Collectors.joining(", ")));
        return """
                <div class="kort">
                %s
                %s
                </div>""".formatted(rader, øvrigeHtml);
    }

    private static String personRad(URI location, PersonOppsummeringDto p, LocalDate idag, Set<String> iScenarioet) {
        var meta = new ArrayList<String>();
        meta.add("Fnr <code>%s</code>".formatted(escape(p.fnr())));
        if (p.rolle() != null) {
            meta.add(escape(p.rolle()));
        }
        if (p.kjønn() != null) {
            meta.add(escape(p.kjønn()));
        }
        if (p.fødselsdato() != null) {
            meta.add("født %s (%d år)".formatted(p.fødselsdato(), Period.between(p.fødselsdato(), idag).getYears()));
        }
        return """
                <div class="person">
                  <h2><a class="logginn" href="%s">%s</a></h2>
                  <div class="meta">%s</div>
                  <ul class="merkelapper">%s</ul>
                </div>""".formatted(escape(lenke(location, p.fnr())), escape(visningsnavn(p)), String.join(" · ", meta), merkelapper(p, iScenarioet));
    }

    private static String merkelapper(PersonOppsummeringDto p, Set<String> iScenarioet) {
        var lapper = new ArrayList<String>();
        if ("STRENGT_FORTROLIG".equals(p.adressebeskyttelse())) {
            lapper.add(lapp("Kode 6", true));
        } else if ("FORTROLIG".equals(p.adressebeskyttelse())) {
            lapper.add(lapp("Kode 7", true));
        }
        if (p.erSkjermet()) {
            lapper.add(lapp("Skjermet / egen ansatt", true));
        }
        if (p.dødsdato() != null) {
            lapper.add(lapp("Død " + p.dødsdato(), true));
        }
        lapper.add(lapp(p.antallArbeidsforhold() + " arbeidsforhold", false));
        if (p.antallYtelser() > 0) {
            lapper.add(lapp(p.antallYtelser() + " ytelser", false));
        }
        // Relasjoner innad i scenarioet er implisitt gjennom grupperingen – vis bare de som peker ut av kortet
        p.relasjoner().stream()
                .filter(r -> !iScenarioet.contains(r.fnr()))
                .forEach(r -> lapper.add("<li class=\"merkelapp noytral\">%s: %s</li>".formatted(
                        escape(r.relasjon()), escape(r.navn() != null ? r.navn() : r.fnr()))));
        return String.join("", lapper);
    }

    private static String lapp(String tekst, boolean advarsel) {
        return "<li class=\"merkelapp%s\">%s</li>".formatted(advarsel ? " advarsel" : "", escape(tekst));
    }

    private static String øvrigPerson(URI location, PersonOppsummeringDto p, LocalDate idag) {
        var alder = p.fødselsdato() == null ? "" : ", født " + p.fødselsdato();
        if (p.fødselsdato() != null && p.fødselsdato().isAfter(idag)) {
            alder = ", termin " + p.fødselsdato();
        }
        return "<a href=\"%s\">%s</a> (%s%s)".formatted(escape(lenke(location, p.fnr())), escape(visningsnavn(p)),
                escape(p.rolle()), escape(alder));
    }

    private static String visningsnavn(PersonOppsummeringDto p) {
        return p.navn() == null || p.navn().isBlank() ? p.fnr() : p.navn();
    }

    private static URI lenke(URI location, String fnr) {
        return UriBuilder.fromUri(location).queryParam("code", fnr).build();
    }
}
