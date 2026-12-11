package no.nav.dokarkiv;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import no.nav.dokarkiv.dto.AvsluttSakRequest;
import no.nav.dokarkiv.dto.FerdigstillJournalpostRequest;
import no.nav.dokarkiv.dto.GjenaapneSakRequest;
import no.nav.dokarkiv.dto.OppdaterJournalpostRequest;
import no.nav.dokarkiv.dto.OppdaterJournalpostResponse;
import no.nav.dokarkiv.dto.OpprettJournalpostRequest;
import no.nav.dokarkiv.dto.OpprettJournalpostResponse;
import no.nav.dokarkiv.dto.TilknyttVedleggRequest;
import no.nav.dokarkiv.dto.TilknyttVedleggResponse;
import no.nav.foreldrepenger.vtp.kafkaembedded.LocalKafkaProducer;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.JournalpostModell;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.koder.Journalstatus;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.koder.Mottakskanal;
import no.nav.foreldrepenger.vtp.kontrakter.journalpost.koder.Sakstatus;
import no.nav.vtp.journalpost.JournalRepository;
import no.nav.vtp.journalpost.JournalRepositoryImpl;

// Ref: https://confluence.adeo.no/display/BOA/Oversikt+over+Joark-+og+dokarkiv-tjenester
@Path("/dokarkiv/rest/journalpostapi/v1")
public class JournalpostMock {
    private static final Logger LOG = LoggerFactory.getLogger(JournalpostMock.class);
    private static final JournalpostMapper journalpostMapper = JournalpostMapper.getInstance();

    private final JournalRepository journalRepository = JournalRepositoryImpl.getInstance();


    @POST
    @Path("/journalpost")
    public Response lagJournalpost(OpprettJournalpostRequest opprettJournalpostRequest,
                                   @QueryParam("forsoekFerdigstill") Boolean forsoekFerdigstill) {
        LOG.info("Dokarkiv. Lag journalpost. foersoekFerdigstill: {}", forsoekFerdigstill);

        var modell = journalpostMapper.tilModell(opprettJournalpostRequest);
        var journalpostId = journalRepository.leggTilJournalpost(modell);

        var journalpostModell = journalRepository.finnJournalpostMedJournalpostId(journalpostId).orElseThrow();

        if (skalSendeJournalføringHendelse(journalpostModell)) {
            opprettJournalføringsHendelse(journalpostModell, Journalstatus.MOTTATT);
        }

        var response = tilOpprettJouralpostResponse(journalpostModell, forsoekFerdigstill);
        return Response.accepted().entity(response).build();
    }

    private boolean skalSendeJournalføringHendelse(JournalpostModell journalpostModell) {
        if (!harKanalInntektsmelding(journalpostModell.getMottakskanal())) {
            return false;
        }

        String tittel = journalpostModell.getTittel();
        return "Inntektsmelding".equals(tittel) || tittel.toLowerCase().contains("ungdomsprogramytelse");
    }

    private boolean harKanalInntektsmelding(Mottakskanal mottakskanal) {
        return Mottakskanal.NAV_NO.equals(mottakskanal) || Mottakskanal.HR_SYSTEM_API.equals(mottakskanal)
                || Mottakskanal.INNSENDT_NAV_ANSATT.equals(mottakskanal);
    }

    private void opprettJournalføringsHendelse(JournalpostModell journalpostModell, Journalstatus journalStatus) {
        journalpostModell.setJournalStatus(journalStatus);

        var journalforingHendelseSender = new JournalforingHendelseSender(LocalKafkaProducer.getInstance());
        journalforingHendelseSender.leggTilJournalføringHendelsePåKafka(journalpostModell);
    }


    @PUT
    @Path("/journalpost/{journalpostid}")
    public Response oppdaterJournalpost(OppdaterJournalpostRequest oppdaterJournalpostRequest,
                                        @PathParam("journalpostid") String journalpostId) {

        LOG.info("Kall til oppdater journalpost: {}", journalpostId);
        var journalpostModell = journalRepository.finnJournalpostMedJournalpostId(journalpostId);
        if (journalpostModell.isPresent()) {
            journalpostMapper.oppdaterJournalpost(oppdaterJournalpostRequest, journalpostModell.get());
        } else {
            LOG.info("Journalpost med journalpostId {} eksistere ikke!", journalpostId);
        }
        var oppdaterJournalpostResponse = new OppdaterJournalpostResponse(journalpostId);
        return Response.ok().entity(oppdaterJournalpostResponse).build();
    }

    @PATCH
    @Path("/journalpost/{journalpostid}/ferdigstill")
    public Response ferdigstillJournalpost(FerdigstillJournalpostRequest ferdigstillJournalpostRequest,
                                           @PathParam("journalpostid") String journalpostId) {

        var journalfoerendeEnhet = ferdigstillJournalpostRequest.journalfoerendeEnhet();
        LOG.info("Kall til ferdigstill journalpost på enhet: {}", journalfoerendeEnhet);

        journalRepository.finnJournalpostMedJournalpostId(journalpostId).ifPresent(j -> j.setJournalStatus(Journalstatus.JOURNALFØRT));

        return Response.ok().entity("OK").build();
    }

    @PUT
    @Path("/journalpost/{journalpostid}/tilknyttVedlegg")
    public TilknyttVedleggResponse tilknyttVedlegg(TilknyttVedleggRequest tilknyttVedleggRequest) {

        LOG.info("Kall til tilknyttet vedlegg for dokumenter {}", tilknyttVedleggRequest.dokument());

        return new TilknyttVedleggResponse(List.of());
    }

    @PATCH
    @Path("/sak/avsluttSak")
    public Response avsluttSak(AvsluttSakRequest avsluttSakRequest) {

        String fagsakId = avsluttSakRequest.fagsakId();
        LOG.info("Kall til avslutt sak for sak: {}", fagsakId);

        journalRepository.finnJournalposterMedSakId(fagsakId).forEach(j -> j.setSakstatus(Sakstatus.AVSLUTTET));

        return Response.ok().entity("OK").build();
    }

    @PATCH
    @Path("/sak/gjenaapneSak")
    public Response gjenaapneSak(GjenaapneSakRequest gjenaapneSakRequest) {

        String fagsakId = gjenaapneSakRequest.fagsakId();
        LOG.info("Kall til gjenaapne sak for sak: {}", fagsakId);

        journalRepository.finnJournalposterMedSakId(fagsakId).forEach(j -> j.setSakstatus(Sakstatus.AAPEN));

        return Response.ok().entity("OK").build();
    }


    private OpprettJournalpostResponse tilOpprettJouralpostResponse(JournalpostModell journalpostModell, Boolean forsoekFerdigstill) {
        var docs = journalpostModell.getDokumentModellList()
                .stream()
                .map(it -> new OpprettJournalpostResponse.DokumentInfoResponse(it.getDokumentId()))
                .toList();
        return new OpprettJournalpostResponse(journalpostModell.getJournalpostId(), forsoekFerdigstill != null && forsoekFerdigstill,
                docs);
    }
}
