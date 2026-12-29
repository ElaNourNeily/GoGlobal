package tn.esprit.skillforge.catalogue.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.skillforge.catalogue.domain.OutboxEvent;
import tn.esprit.skillforge.catalogue.repository.OutboxEventRepository;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests d'intégration de l'API complète (H2 en mémoire, JWT simulés : aucun Keycloak ni RabbitMQ nécessaire). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogueApiIntegrationTest {

    static {
        // Byte Buddy (Hibernate) tolère ainsi un JDK plus récent que ceux qu'il connaît, même hors Maven (IntelliJ).
        System.setProperty("net.bytebuddy.experimental", "true");
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    OutboxEventRepository outbox;

    // ------------------------------------------------------------------ identités

    private static RequestPostProcessor teacher() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_TEACHER"));
    }

    private static RequestPostProcessor student() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"));
    }

    /** Jeton de service (Client Credentials) : authentifié mais sans rôle utilisateur. */
    private static RequestPostProcessor service() {
        return jwt();
    }

    // ------------------------------------------------------------------ aides

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String idDe(String body) {
        return JsonPath.read(body, "$.id");
    }

    private String creerFormation(String titre) throws Exception {
        String body = mvc.perform(post("/api/v1/formations").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"" + titre + "\",\"description\":\"d\",\"niveau\":\"DEBUTANT\",\"categorie\":\"Java\",\"dureeEstimeeHeures\":12}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idDe(body);
    }

    private String creerModule(String formationId, String titre) throws Exception {
        String body = mvc.perform(post("/api/v1/modules").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + formationId + "\",\"titre\":\"" + titre + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idDe(body);
    }

    private String creerRessource(String moduleId, String titre) throws Exception {
        String body = mvc.perform(post("/api/v1/ressources").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moduleId\":\"" + moduleId + "\",\"type\":\"PDF\",\"titre\":\"" + titre
                                + "\",\"url\":\"https://exemple.tn/" + titre.replace(' ', '-') + ".pdf\",\"dureeMinutes\":20}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idDe(body);
    }

    /** Formation complète et publiable : 1 module + 1 ressource. */
    private String formationPubliable(String titre) throws Exception {
        String f = creerFormation(titre);
        String m = creerModule(f, "Module 1");
        creerRessource(m, "Support 1");
        return f;
    }

    private void publier(String formationId) throws Exception {
        mvc.perform(post("/api/v1/formations/" + formationId + "/publication").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PUBLIEE"));
    }

    private void ajouterPrerequis(String formationId, String requisId, boolean obligatoire) throws Exception {
        mvc.perform(post("/api/v1/prerequis").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + formationId + "\",\"requisId\":\"" + requisId + "\",\"obligatoire\":" + obligatoire + "}"))
                .andExpect(status().isCreated());
    }

    // ------------------------------------------------------------------ sécurité (401 / 403)

    @Test
    void sansJetonOnObtient401() throws Exception {
        mvc.perform(get("/api/v1/formations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/v1/formations/" + UUID.randomUUID() + "/statut")).andExpect(status().isUnauthorized());
    }

    @Test
    void unEtudiantNePeutPasEcrire403() throws Exception {
        mvc.perform(post("/api/v1/formations").with(student()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Interdit\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/formations/" + UUID.randomUUID()).with(student()))
                .andExpect(status().isForbidden());
    }

    @Test
    void sondeDeSanteEtDocumentationOpenApiSontPubliques() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/1-api-publique")).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ CRUD formation

    @Test
    void creationRenvoie201AvecLocationEtBrouillonVersion1() throws Exception {
        String titre = unique("Java");
        mvc.perform(post("/api/v1/formations").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"" + titre + "\",\"niveau\":\"DEBUTANT\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.titre").value(titre))
                .andExpect(jsonPath("$.statut").value("BROUILLON"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.nombreModules").value(0));
    }

    @Test
    void donneesInvalides400AvecDetailDesChamps() throws Exception {
        mvc.perform(post("/api/v1/formations").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"  \",\"dureeEstimeeHeures\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
        mvc.perform(get("/api/v1/formations/pas-un-uuid").with(teacher())).andExpect(status().isBadRequest());
    }

    @Test
    void formationInconnue404() throws Exception {
        mvc.perform(get("/api/v1/formations/" + UUID.randomUUID()).with(teacher())).andExpect(status().isNotFound());
    }

    @Test
    void modificationPartielleEtSuppressionDUnBrouillon() throws Exception {
        String id = creerFormation(unique("Brouillon"));
        mvc.perform(patch("/api/v1/formations/" + id).with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"nouvelle description\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("nouvelle description"))
                .andExpect(jsonPath("$.version").value(1)); // brouillon : pas de nouvelle version

        mvc.perform(delete("/api/v1/formations/" + id).with(teacher())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/formations/" + id).with(teacher())).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ publication et versionnement

    @Test
    void publicationExigeAuMoinsUnModuleAvecUneRessource() throws Exception {
        String id = creerFormation(unique("Vide"));
        mvc.perform(post("/api/v1/formations/" + id + "/publication").with(teacher()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("aucun module")));

        String m = creerModule(id, "Sans ressource");
        mvc.perform(post("/api/v1/formations/" + id + "/publication").with(teacher()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("sans ressource")));

        creerRessource(m, "Support");
        publier(id);
    }

    @Test
    void publicationEcritLEvenementDansLOutboxEtLaRepublicationExigeUneNouvelleVersion() throws Exception {
        String id = formationPubliable(unique("Publiee"));
        publier(id);

        List<OutboxEvent> evenements = outbox.findAll().stream()
                .filter(e -> e.getAggregateId().toString().equals(id)).toList();
        assertThat(evenements).hasSize(1);
        OutboxEvent event = evenements.get(0);
        assertThat(event.getEventType()).isEqualTo("FormationPublished");
        assertThat(event.getRoutingKey()).isEqualTo("formation.published");
        assertThat(event.getPublishedAt()).isNull();
        assertThat((String) JsonPath.read(event.getPayload(), "$.formationId")).isEqualTo(id);
        assertThat((Integer) JsonPath.read(event.getPayload(), "$.version")).isEqualTo(1);
        assertThat((String) JsonPath.read(event.getPayload(), "$.eventId")).isEqualTo(event.getId().toString());

        // déjà publiée en version 1 : rien à diffuser
        mvc.perform(post("/api/v1/formations/" + id + "/publication").with(teacher()))
                .andExpect(status().isConflict());

        // modifier une formation publiée => version 2 ; republier => 2e événement
        mvc.perform(patch("/api/v1/formations/" + id).with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Titre corrigé\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.versionPubliee").value(1));
        publier(id);
        mvc.perform(get("/api/v1/formations/" + id + "/versions").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].version").value(2));
        assertThat(outbox.findAll().stream().filter(e -> e.getAggregateId().toString().equals(id)).count()).isEqualTo(2);
    }

    @Test
    void uneFormationPublieeNeSeSupprimePasOnLArchive() throws Exception {
        String id = formationPubliable(unique("Archive"));
        publier(id);
        mvc.perform(delete("/api/v1/formations/" + id).with(teacher())).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/formations/" + id + "/archivage").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ARCHIVEE"));
        mvc.perform(patch("/api/v1/formations/" + id).with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"x\"}"))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ visibilité

    @Test
    void lEtudiantNeVoitQueLeCataloguePublie() throws Exception {
        String marqueur = unique("Visibilite");
        String publiee = formationPubliable(marqueur + "-publiee");
        publier(publiee);
        String brouillon = creerFormation(marqueur + "-brouillon");

        mvc.perform(get("/api/v1/formations").param("q", marqueur).with(student()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(publiee));
        mvc.perform(get("/api/v1/formations").param("q", marqueur).with(teacher()))
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(get("/api/v1/formations/" + brouillon).with(student())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/formations/" + publiee).with(student()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules.length()").value(1))
                .andExpect(jsonPath("$.modules[0].ressources.length()").value(1));
    }

    // ------------------------------------------------------------------ modules : ordre

    @Test
    void ordreDesModulesInsertionEtReordonnancement() throws Exception {
        String f = creerFormation(unique("Ordre"));
        String a = creerModule(f, "A");
        String b = creerModule(f, "B");
        // insertion en 1re position
        String body = mvc.perform(post("/api/v1/modules").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + f + "\",\"titre\":\"C\",\"ordre\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordre").value(1))
                .andReturn().getResponse().getContentAsString();
        String c = idDe(body);

        mvc.perform(get("/api/v1/formations/" + f + "/modules").with(teacher()))
                .andExpect(jsonPath("$[0].titre").value("C"))
                .andExpect(jsonPath("$[1].titre").value("A"))
                .andExpect(jsonPath("$[2].titre").value("B"))
                .andExpect(jsonPath("$[2].ordre").value(3));

        mvc.perform(put("/api/v1/formations/" + f + "/modules/ordre").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moduleIds\":[\"" + b + "\",\"" + c + "\",\"" + a + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titre").value("B"))
                .andExpect(jsonPath("$[1].titre").value("C"))
                .andExpect(jsonPath("$[2].titre").value("A"));

        // liste incomplète => 409
        mvc.perform(put("/api/v1/formations/" + f + "/modules/ordre").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moduleIds\":[\"" + a + "\"]}"))
                .andExpect(status().isConflict());

        // déplacement par PATCH : A en première position
        mvc.perform(patch("/api/v1/modules/" + a).with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ordre\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordre").value(1));
        mvc.perform(delete("/api/v1/modules/" + c).with(teacher())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/formations/" + f + "/modules").with(teacher()))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].titre").value("A"))
                .andExpect(jsonPath("$[1].titre").value("B"))
                .andExpect(jsonPath("$[1].ordre").value(2));
    }

    // ------------------------------------------------------------------ ressources

    @Test
    void validationDeLUrlEtRemplacementDUneRessource() throws Exception {
        String f = creerFormation(unique("Ressources"));
        String m = creerModule(f, "M");
        mvc.perform(post("/api/v1/ressources").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moduleId\":\"" + m + "\",\"type\":\"PDF\",\"titre\":\"x\",\"url\":\"ftp://mauvais\"}"))
                .andExpect(status().isBadRequest());

        String r = creerRessource(m, "Support initial");
        mvc.perform(post("/api/v1/ressources/" + r + "/remplacement").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"VIDEO\",\"url\":\"https://exemple.tn/nouvelle-video\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("VIDEO"))
                .andExpect(jsonPath("$.url").value("https://exemple.tn/nouvelle-video"))
                .andExpect(jsonPath("$.titre").value("Support initial"));
        mvc.perform(get("/api/v1/ressources").param("moduleId", m).with(student())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/ressources").param("moduleId", m).with(teacher()))
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ------------------------------------------------------------------ prérequis : graphe acyclique

    @Test
    void unCycleDePrerequisEstRefuse() throws Exception {
        String a = creerFormation(unique("A"));
        String b = creerFormation(unique("B"));
        String c = creerFormation(unique("C"));
        ajouterPrerequis(b, a, true);   // B exige A
        ajouterPrerequis(c, b, true);   // C exige B

        mvc.perform(post("/api/v1/prerequis").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + a + "\",\"requisId\":\"" + c + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("Cycle")));

        // auto-référence => 400 ; doublon => 409
        mvc.perform(post("/api/v1/prerequis").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + a + "\",\"requisId\":\"" + a + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/prerequis").with(teacher()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formationId\":\"" + b + "\",\"requisId\":\"" + a + "\"}"))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/v1/prerequis/verification").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acyclique").value(true));
    }

    @Test
    void parcoursRecommandeDansLOrdreDesPrerequis() throws Exception {
        String a = creerFormation(unique("Base"));
        String b = creerFormation(unique("Intermediaire"));
        String c = creerFormation(unique("Avancee"));
        ajouterPrerequis(b, a, true);
        ajouterPrerequis(c, b, true);

        mvc.perform(get("/api/v1/formations/" + c + "/parcours").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etapes.length()").value(3))
                .andExpect(jsonPath("$.etapes[0].formationId").value(a))
                .andExpect(jsonPath("$.etapes[1].formationId").value(b))
                .andExpect(jsonPath("$.etapes[2].formationId").value(c));
    }

    @Test
    void publierExigeQueLesPrerequisObligatoiresSoientPublies() throws Exception {
        String base = formationPubliable(unique("Base"));
        String suite = formationPubliable(unique("Suite"));
        ajouterPrerequis(suite, base, true);

        mvc.perform(post("/api/v1/formations/" + suite + "/publication").with(teacher()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("prérequis obligatoires non publiés")));

        publier(base);
        publier(suite);
    }

    // ------------------------------------------------------------------ analyse d'impact

    @Test
    void analyseDImpactListeLesDependantsEtLesChangementsDepuisLaPublication() throws Exception {
        String base = formationPubliable(unique("Base"));
        String suite = formationPubliable(unique("Suite"));
        ajouterPrerequis(suite, base, true);
        publier(base);
        publier(suite);

        // aucun changement tout de suite après la publication
        mvc.perform(get("/api/v1/formations/" + base + "/impact").with(teacher()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dependants.length()").value(1))
                .andExpect(jsonPath("$.dependants[0].formationId").value(suite))
                .andExpect(jsonPath("$.dependants[0].lien").value("DIRECT"))
                .andExpect(jsonPath("$.dependants[0].obligatoire").value(true))
                .andExpect(jsonPath("$.niveauImpact").value("MOYEN"))
                .andExpect(jsonPath("$.changementStructurel").value(false));

        // on ajoute un module : changement non structurel, version 2 non encore diffusée
        creerModule(base, "Nouveau module");
        mvc.perform(get("/api/v1/formations/" + base + "/impact").with(teacher()))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.versionPubliee").value(1))
                .andExpect(jsonPath("$.changementsDepuisPublication[0]", containsString("Module ajouté")))
                .andExpect(jsonPath("$.recommandation", containsString("republiez")));

        // les étudiants n'ont pas accès à l'analyse d'impact
        mvc.perform(get("/api/v1/formations/" + base + "/impact").with(student())).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ contrat interne (MS3 / MS6)

    @Test
    void contratInterneDeStatutPourMs3EtMs6() throws Exception {
        String id = formationPubliable(unique("Interne"));

        mvc.perform(get("/internal/v1/formations/" + id + "/statut").with(service()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.statut").value("BROUILLON"))
                .andExpect(jsonPath("$.publiee").value(false));

        publier(id);
        mvc.perform(get("/internal/v1/formations/" + id + "/statut").with(service()))
                .andExpect(jsonPath("$.statut").value("PUBLIEE"))
                .andExpect(jsonPath("$.publiee").value(true))
                .andExpect(jsonPath("$.version").value(1));

        mvc.perform(get("/internal/v1/formations/" + UUID.randomUUID() + "/statut").with(service()))
                .andExpect(status().isNotFound());
    }

    @Test
    void correlationIdEstRenvoyeDansLaReponse() throws Exception {
        mvc.perform(get("/api/v1/formations").with(teacher()).header("X-Correlation-Id", "test-123"))
                .andExpect(header().string("X-Correlation-Id", "test-123"));
    }
}
