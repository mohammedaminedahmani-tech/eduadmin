package org.sid.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.sid.dto.LoginRequest;
import org.sid.entites.AppUser;
import org.sid.entites.Enrollment;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.repository.AppUserRepository;
import org.sid.repository.PaymentRepository;
import org.sid.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Vérifie la connexion et les droits avec de vrais jetons et les comptes de démonstration. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // chaque test est annulé à la fin
class SecurityTests {

    private static final String MOHAMED = "112233";
    private static final String IMANE = "112244";

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired AppUserRepository userRepository;
    @Autowired PaymentRepository paymentRepository;
    @Value("${app.demo-data.password}") String password;

    // ===================== Connexion =====================

    @Test
    void loginReturnsTokenAndProfileWithoutPassword() throws Exception {
        login("scolarite@eduadmin.test", password)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("SCOLARITE"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameError() throws Exception {
        for (String email : new String[] {"admin@eduadmin.test", "inconnu@eduadmin.test"}) {
            login(email, "mauvais").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));
        }
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {
        login("ancien.agent@eduadmin.test", password).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Ce compte est désactivé"));
    }

    @Test
    void tokenStopsWorkingAsSoonAsAccountIsDisabled() throws Exception {
        String token = token("comptable");
        mvc.perform(get("/api/auth/me").header("Authorization", token)).andExpect(status().isOk());

        AppUser user = userRepository.findByEmail("comptable@eduadmin.test").orElseThrow();
        user.setEnabled(false);
        userRepository.saveAndFlush(user);

        mvc.perform(get("/api/auth/me").header("Authorization", token)).andExpect(status().isUnauthorized());
    }

    @Test
    void missingInvalidOrExpiredTokenIsRejected() throws Exception {
        mvc.perform(get("/api/students")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(get("/api/students").header("Authorization", token("scolarite") + "x"))
                .andExpect(status().isUnauthorized());

        String id = userRepository.findByEmail("scolarite@eduadmin.test").orElseThrow().getId().toString();
        Instant now = Instant.now();
        mvc.perform(get("/api/students").header("Authorization", signed(id, now))).andExpect(status().isOk());
        mvc.perform(get("/api/students").header("Authorization", signed(id, now.minusSeconds(7200))))
                .andExpect(status().isUnauthorized());
        // Jeton bien signé, mais qui ne désigne aucun compte
        for (String subject : new String[] {"999999", "scolarite@eduadmin.test"}) {
            mvc.perform(get("/api/students").header("Authorization", signed(subject, now)))
                    .andExpect(status().isUnauthorized());
        }
    }

    /** Jeton signé avec la clé du serveur, valable une minute. */
    private String signed(String subject, Instant issuedAt) {
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(subject)
                        .issuedAt(issuedAt).expiresAt(issuedAt.plusSeconds(60)).build())).getTokenValue();
    }

    @Test
    void sessionSurvivesAnEmailChange() throws Exception {
        String token = token("scolarite");
        AppUser user = userRepository.findByEmail("scolarite@eduadmin.test").orElseThrow();
        user.setEmail("nouvelle.adresse@eduadmin.test");
        userRepository.saveAndFlush(user);

        mvc.perform(get("/api/auth/me").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nouvelle.adresse@eduadmin.test"));
    }

    // ===================== Droits par rôle =====================

    @ParameterizedTest(name = "{0} : {1} -> {2}")
    @CsvSource({
            "scolarite, /students, 200",
            "comptable, /students, 200",
            "admin, /students, 403",
            "mohamed.alami, /students, 403",
            "mohamed.alami, /students/112233, 200",
            "mohamed.alami, /students/112244, 403",
            "comptable, /payments, 200",
            "mohamed.alami, /payments, 200",
            "scolarite, /payments, 403",
            "admin, /payments, 403",
            "scolarite, /enrollments, 200",
            "comptable, /enrollments, 200",
            "mohamed.alami, /enrollments, 200",
            "admin, /enrollments, 403",
            "admin, /users, 200",
            "scolarite, /users, 403",
            "comptable, /users, 403",
            "mohamed.alami, /users, 403",
            "admin, /programs, 200",
            "mohamed.alami, /programs, 200",
            "mohamed.alami, /academic-years, 200",
            "mohamed.alami, /notifications, 200",
    })
    void readAccess(String login, String url, int expected) throws Exception {
        mvc.perform(get("/api" + url).header("Authorization", token(login))).andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "{0} crée un étudiant -> {1}")
    @CsvSource({"scolarite, 201", "comptable, 403", "admin, 403", "mohamed.alami, 403"})
    void onlyScolariteCreatesStudents(String login, int expected) throws Exception {
        mvc.perform(post("/api/students").header("Authorization", token(login))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"T1","firstName":"Test","lastName":"Test","email":"t1@eduadmin.test"}"""))
                .andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "{0} traite un paiement -> {1}")
    @CsvSource({"comptable, 200", "scolarite, 403", "admin, 403", "mohamed.alami, 403"})
    void onlyComptableProcessesPayments(String login, int expected) throws Exception {
        mvc.perform(patch("/api/payments/{id}/validate", pendingPayment().getId())
                        .header("Authorization", token(login)))
                .andExpect(status().is(expected));
    }

    // ===================== Un étudiant ne voit que son dossier =====================

    @Test
    void studentReadsOnlyOwnPaymentAndFile() throws Exception {
        String token = token("mohamed.alami");
        for (String suffix : new String[] {"", "/file"}) {
            mvc.perform(get("/api/payments/" + paymentOf(MOHAMED).getId() + suffix).header("Authorization", token))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/payments/" + paymentOf(IMANE).getId() + suffix).header("Authorization", token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void studentListsContainOnlyOwnDataWhateverTheFilter() throws Exception {
        for (String url : new String[] {"/api/payments", "/api/enrollments"}) {
            mvc.perform(get(url).param("studentCode", IMANE).header("Authorization", token("mohamed.alami")))
                    .andExpect(jsonPath("$.content").isNotEmpty())
                    .andExpect(jsonPath("$.content[?(@.studentCode != '" + MOHAMED + "')]").isEmpty());
        }
    }

    @Test
    void studentPaysOnlyForOwnEnrollment() throws Exception {
        assertThat(submitPayment("mohamed.alami", MOHAMED)).isNotEqualTo(403);
        assertThat(submitPayment("mohamed.alami", IMANE)).isEqualTo(403);
        assertThat(submitPayment("comptable", MOHAMED)).isEqualTo(403);
    }

    // ===================== CORS et documentation =====================

    @Test
    void onlyTheFrontendOriginIsAllowed() throws Exception {
        mvc.perform(options("/api/students").header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(options("/api/students").header("Origin", "http://autre-site.test")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiDocumentationIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.jwt.scheme").value("bearer"));
    }

    // ===================== Utilitaires =====================

    private ResultActions login(String email, String pwd) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, pwd)));
    }

    private String token(String login) {
        return "Bearer " + authService.login(new LoginRequest(login + "@eduadmin.test", password)).token();
    }

    private Payment paymentOf(String studentCode) {
        return paymentRepository.findAll().stream()
                .filter(p -> p.getEnrollment().getStudent().getCode().equals(studentCode))
                .findFirst().orElseThrow();
    }

    private Payment pendingPayment() {
        return paymentRepository.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.CREATED).findFirst().orElseThrow();
    }

    private int submitPayment(String login, String studentCode) throws Exception {
        Enrollment enrollment = paymentOf(studentCode).getEnrollment();
        return mvc.perform(multipart("/api/payments")
                        .file(new MockMultipartFile("file", "recu.pdf", "application/pdf", "%PDF-1.4".getBytes()))
                        .param("date", "2026-12-04").param("amount", "100").param("type", "CASH")
                        .param("enrollmentId", enrollment.getId().toString())
                        .header("Authorization", token(login)))
                .andReturn().getResponse().getStatus();
    }
}
