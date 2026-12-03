package no.nav.foreldrepenger.vtp.server.api.scenario;

import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.person;
import static no.nav.foreldrepenger.vtp.server.api.scenario.TestPersoner.relasjon;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.vtp.kontrakter.journalpost.JournalpostBruker;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.JournalpostModell;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.koder.BrukerType;
import no.nav.vtp.person.PersonRepository;
import no.nav.vtp.person.personopplysninger.Adressebeskyttelse;
import no.nav.vtp.person.personopplysninger.Familierelasjon.Relasjon;
import no.nav.vtp.person.personopplysninger.Kjønn;
import no.nav.vtp.person.personopplysninger.Rolle;

class PersonOversiktTest {

    @Test
    void grupperFamilieOgSkillerUtBarn() {
        var mor = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 1, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.EKTE, "22222222222"), relasjon(Relasjon.BARN, "33333333333"));
        var far = person("22222222222", "Far", Rolle.FAR, Kjønn.M, LocalDate.of(1989, 1, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.EKTE, "11111111111"));
        var barn = person("33333333333", "Barn", Rolle.BARN, Kjønn.K, LocalDate.of(2024, 1, 1), Adressebeskyttelse.UGRADERT,
                relasjon(Relasjon.MOR, "11111111111"));
        var annen = person("44444444444", "Annen", Rolle.MOR, Kjønn.K, LocalDate.of(1995, 1, 1), Adressebeskyttelse.FORTROLIG);

        var scenarioer = PersonOversikt.scenarioer(List.of(annen, barn, far, mor));

        assertThat(scenarioer).hasSize(2);
        assertThat(scenarioer.get(0).innloggbare()).extracting(PersonOversikt.PersonOppsummeringDto::fnr).containsExactly("44444444444");
        assertThat(scenarioer.get(1).innloggbare()).extracting(PersonOversikt.PersonOppsummeringDto::fnr)
                .containsExactly("11111111111", "22222222222");
        assertThat(scenarioer.get(1).øvrige()).extracting(PersonOversikt.PersonOppsummeringDto::fnr).containsExactly("33333333333");

        var morDto = scenarioer.get(1).innloggbare().getFirst();
        assertThat(morDto.navn()).isEqualTo("Mor Testesen");
        assertThat(morDto.aktørId()).isEqualTo("9911111111111");
        assertThat(morDto.relasjoner()).extracting(PersonOversikt.RelasjonDto::navn).containsExactly("Far Testesen", "Barn Testesen");
        assertThat(scenarioer.get(0).innloggbare().getFirst().adressebeskyttelse()).isEqualTo("FORTROLIG");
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

    @Test
    void saksnummerHentesFraJournalposterPåFnrOgAktørId() {
        var mor = person("11111111111", "Mor", Rolle.MOR, Kjønn.K, LocalDate.of(1990, 1, 1), Adressebeskyttelse.UGRADERT);
        var journalposter = List.of(
                journalpost("11111111111", BrukerType.FNR, "352"),
                journalpost("9911111111111", BrukerType.AKTOERID, "351"),
                journalpost("9911111111111", BrukerType.AKTOERID, "352"),
                journalpost("11111111111", BrukerType.FNR, null),
                journalpost("22222222222", BrukerType.FNR, "999"));

        var saksnummer = PersonOversikt.saksnummerPerIdent(journalposter);
        var dto = PersonOversikt.allePersoner(List.of(mor), saksnummer).getFirst();

        assertThat(dto.saksnummer()).containsExactly("351", "352");
        assertThat(PersonOversikt.allePersoner(List.of(mor), Map.of()).getFirst().saksnummer()).isEmpty();
    }

    private static JournalpostModell journalpost(String ident, BrukerType type, String sakId) {
        var jp = new JournalpostModell();
        jp.setBruker(new JournalpostBruker(ident, type));
        jp.setSakId(sakId);
        return jp;
    }
}
