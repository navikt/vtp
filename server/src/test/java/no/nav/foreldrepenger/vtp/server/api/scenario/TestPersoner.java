package no.nav.foreldrepenger.vtp.server.api.scenario;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import no.nav.vtp.person.Person;
import no.nav.vtp.person.ident.PersonIdent;
import no.nav.vtp.person.personopplysninger.Adressebeskyttelse;
import no.nav.vtp.person.personopplysninger.Adresser;
import no.nav.vtp.person.personopplysninger.Familierelasjon;
import no.nav.vtp.person.personopplysninger.Kjønn;
import no.nav.vtp.person.personopplysninger.Navn;
import no.nav.vtp.person.personopplysninger.Personopplysninger;
import no.nav.vtp.person.personopplysninger.Rolle;

public final class TestPersoner {

    private TestPersoner() {
    }

    public static Person person(String fnr, String fornavn, Rolle rolle, Kjønn kjønn, LocalDate fødselsdato,
                                Adressebeskyttelse beskyttelse, Familierelasjon... relasjoner) {
        var po = new Personopplysninger(new PersonIdent(fnr), UUID.randomUUID(), rolle, new Navn(fornavn, null, "Testesen"),
                fødselsdato, null, null, kjønn, null, List.of(relasjoner), List.of(), List.of(), List.of(), List.of(),
                new Adresser(List.of(), beskyttelse), false);
        return new Person(po, List.of(), List.of(), List.of(), List.of());
    }

    public static Familierelasjon relasjon(Familierelasjon.Relasjon relasjon, String fnr) {
        return new Familierelasjon(relasjon, new PersonIdent(fnr));
    }
}
