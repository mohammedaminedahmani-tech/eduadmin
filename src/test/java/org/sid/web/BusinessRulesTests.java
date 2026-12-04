package org.sid.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sid.dto.LoginRequest;
import org.sid.entites.AcademicYear;
import org.sid.entites.Enrollment;
import org.sid.entites.Program;
import org.sid.repository.AcademicYearRepository;
import org.sid.repository.AppUserRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.ProgramRepository;
import org.sid.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/** Vérifie le processus métier et les règles de gestion à travers l'API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // chaque test est annulé à la fin
class BusinessRulesTests {

    private static final String REASON = "{\"reason\":\"Pièce manquante\"}";

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired AppUserRepository userRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired ProgramRepository programRepository;
    @Autowired AcademicYearRepository yearRepository;
    @Value("${app.demo-data.password}") String password;

    // ===================== Processus complet =====================

    @Test
    void fullProcessFromRequestToPaid() throws Exception {
        // Lina demande une inscription en GLSID (18000 MAD)
        int id = id(requestEnrollment("lina.sebti", "GLSID", "2026-2027").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING")));
        as("scolarite", get("/api/notifications").param("unreadOnly", "true").param("size", "100"))
                .andExpect(jsonPath("$.content[*].message", hasItem(containsString("Lina Sebti"))));

        // Pas de paiement possible avant l'acceptation
        pay("lina.sebti", id, "1000").andExpect(status().isConflict());

        as("scolarite", patch("/api/enrollments/{id}/approve", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        as("scolarite", get("/api/students/112344")).andExpect(jsonPath("$.programCode").value("GLSID"));

        // Deux paiements validés soldent le dossier
        int first = id(pay("lina.sebti", id, "10000").andExpect(status().isCreated()));
        int second = id(pay("lina.sebti", id, "8000").andExpect(status().isCreated()));
        as("comptable", patch("/api/payments/{id}/validate", first)).andExpect(status().isOk());
        as("lina.sebti", get("/api/enrollments/{id}", id)).andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.remainingAmount").value(8000.0));
        as("comptable", patch("/api/payments/{id}/validate", second)).andExpect(status().isOk());
        as("lina.sebti", get("/api/enrollments/{id}", id)).andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.remainingAmount").value(0.0));

        // L'historique garde toutes les étapes avec leur auteur
        as("lina.sebti", get("/api/enrollments/{id}/history", id)).andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].action").value("ENROLLMENT_REQUESTED"))
                .andExpect(jsonPath("$[1].author").value("Latifa Zahiri"))
                .andExpect(jsonPath("$[6].action").value("ENROLLMENT_PAID"));
    }

    // ===================== Inscriptions =====================

    @Test
    void fullProgramCannotAcceptMoreStudents() throws Exception {
        as("scolarite", patch("/api/enrollments/{id}/approve", enrollment("112300").getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("complète")));
    }

    @Test
    void enrollmentIsDecidedOnlyOnceAndRejectionNeedsReason() throws Exception {
        Long id = enrollment("112299").getId();
        as("scolarite", json(patch("/api/enrollments/{id}/reject", id), "{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.reason").isNotEmpty());
        as("scolarite", json(patch("/api/enrollments/{id}/reject", id), REASON)).andExpect(status().isOk())
                .andExpect(jsonPath("$.rejectionReason").value("Pièce manquante"));
        as("scolarite", patch("/api/enrollments/{id}/approve", id)).andExpect(status().isConflict());
        as("karim.fassi", get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void enrollmentRequestRules() throws Exception {
        // Une seule inscription active par année, même dans une autre filière
        requestEnrollment("karim.fassi", "BDCC", "2026-2027").andExpect(status().isConflict());
        // Année fermée
        requestEnrollment("lina.sebti", "BDCC", "2025-2026").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("fermées")));
        // Filière désactivée
        program("BDCC").setActive(false);
        requestEnrollment("lina.sebti", "BDCC", "2026-2027").andExpect(status().isConflict());
    }

    @Test
    void rejectedStudentCanApplyAgain() throws Exception {
        requestEnrollment("anas.kettani", "BDCC", "2026-2027").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(enrollment("112311").getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.rejectionReason").doesNotExist());
    }

    // ===================== Paiements =====================

    @Test
    void paymentCannotExceedRemainingFees() throws Exception {
        // Yassine : 20000 de frais, 5000 validés et 5000 en attente
        Long id = enrollment("112255").getId();
        pay("yassine.tazi", id, "10000.01").andExpect(status().isConflict());
        pay("yassine.tazi", id, "10000").andExpect(status().isCreated());
    }

    @Test
    void paymentInputIsChecked() throws Exception {
        Long id = enrollment("112255").getId();
        pay("yassine.tazi", id, "0").andExpect(status().isBadRequest());
        pay("yassine.tazi", id, "10.555").andExpect(status().isBadRequest());
        pay("yassine.tazi", id, "10", LocalDate.now().plusDays(1), "%PDF-1.4").andExpect(status().isBadRequest());
        pay("yassine.tazi", id, "10", LocalDate.now(), "pas un pdf").andExpect(status().isBadRequest());
    }

    @Test
    void processedPaymentCannotChange() throws Exception {
        int id = id(pay("yassine.tazi", enrollment("112255").getId(), "100"));
        as("comptable", json(patch("/api/payments/{id}/reject", id), REASON)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.processedBy").value("Hassan Filali"));
        as("comptable", patch("/api/payments/{id}/validate", id)).andExpect(status().isConflict());
    }

    // ===================== CRUD et intégrité =====================

    @Test
    void studentCrud() throws Exception {
        String body = """
                {"code":"%s","firstName":"Test","lastName":"Crud","email":"%s","phone":"","birthDate":"2004-01-01"}""";
        as("scolarite", json(post("/api/students"), body.formatted("T1", "t1@eduadmin.test")))
                .andExpect(status().isCreated());
        as("scolarite", json(post("/api/students"), body.formatted("T1", "t2@eduadmin.test")))
                .andExpect(status().isConflict());
        as("scolarite", json(put("/api/students/T1"), body.formatted("T2", "t1@eduadmin.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("T2"));
        as("scolarite", delete("/api/students/T2")).andExpect(status().isNoContent());
        as("scolarite", get("/api/students/T2")).andExpect(status().isNotFound());
        as("scolarite", json(post("/api/students"), body.formatted("", "pas-un-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.code").isNotEmpty()).andExpect(jsonPath("$.fields.email").isNotEmpty());
    }

    @Test
    void deletingStudentWithoutEnrollmentAlsoDeletesAccount() throws Exception {
        as("scolarite", delete("/api/students/112344")).andExpect(status().isNoContent());
        as("admin", get("/api/users").param("search", "lina.sebti"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void linkedDataCannotBeDeleted() throws Exception {
        as("scolarite", delete("/api/students/112233")).andExpect(status().isConflict());
        as("scolarite", delete("/api/programs/{id}", program("GLSID").getId())).andExpect(status().isConflict());
        as("scolarite", delete("/api/academic-years/{id}", year("2026-2027").getId())).andExpect(status().isConflict());
    }

    @Test
    void programCapacityCannotGoBelowAcceptedEnrollments() throws Exception {
        as("scolarite", json(put("/api/programs/{id}", program("SDIA").getId()), """
                {"code":"SDIA","name":"IA","capacity":1,"annualFees":22000,"active":true}"""))
                .andExpect(status().isConflict());
        as("scolarite", json(post("/api/programs"), """
                {"code":"cyber","name":"Cybersécurité","capacity":20,"annualFees":19000,"active":true}"""))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value("CYBER"));
    }

    @Test
    void academicYearDatesAreChecked() throws Exception {
        as("scolarite", json(post("/api/academic-years"), """
                {"label":"2027-2028","startDate":"2027-09-01","endDate":"2027-01-01","enrollmentOpen":false}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void accountManagement() throws Exception {
        String body = """
                {"email":"%s","fullName":"Nouveau","role":"%s","password":%s,"studentCode":%s}""";
        as("admin", json(post("/api/users"), body.formatted("n1@eduadmin.test", "COMPTABLE", "\"motdepasse1\"", "null")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist());
        // Le nouveau compte peut se connecter
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"N1@eduadmin.test\",\"password\":\"motdepasse1\"}"))
                .andExpect(status().isOk());
        // Sans mot de passe, email déjà pris, étudiant inconnu, étudiant qui a déjà un compte
        as("admin", json(post("/api/users"), body.formatted("n2@eduadmin.test", "ADMIN", "null", "null")))
                .andExpect(status().isBadRequest());
        as("admin", json(post("/api/users"), body.formatted("n1@eduadmin.test", "ADMIN", "\"motdepasse1\"", "null")))
                .andExpect(status().isConflict());
        as("admin", json(post("/api/users"), body.formatted("n3@eduadmin.test", "ETUDIANT", "\"motdepasse1\"", "\"XX\"")))
                .andExpect(status().isBadRequest());
        as("admin", json(post("/api/users"), body.formatted("n3@eduadmin.test", "ETUDIANT", "\"motdepasse1\"", "\"112233\"")))
                .andExpect(status().isConflict());
    }

    @Test
    void studentAccountCanBecomeStaffAccount() throws Exception {
        Long id = userRepository.findByEmail("mohamed.alami@eduadmin.test").orElseThrow().getId();
        as("mohamed.alami", get("/api/users")).andExpect(status().isForbidden());
        as("admin", json(put("/api/users/{id}", id), """
                {"email":"mohamed.alami@eduadmin.test","fullName":"Mohamed Alami","role":"COMPTABLE"}"""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("COMPTABLE"));
        as("admin", get("/api/users/{id}", id)).andExpect(jsonPath("$.role").value("COMPTABLE"))
                .andExpect(jsonPath("$.studentCode").doesNotExist());

        // Les nouveaux droits s'appliquent, et le dossier de l'étudiant reste traitable sans compte
        int payment = JsonPath.read(as("mohamed.alami", get("/api/payments").param("status", "CREATED")
                .param("studentCode", "112233")).andExpect(jsonPath("$.totalElements").value(1))
                .andReturn().getResponse().getContentAsString(), "$.content[0].id");
        as("comptable", patch("/api/payments/{id}/validate", payment)).andExpect(status().isOk());
    }

    @Test
    void renamingStudentAlsoRenamesAccount() throws Exception {
        as("scolarite", json(put("/api/students/112344"), """
                {"code":"112344","firstName":"Lina","lastName":"Sebti Alaoui","email":"lina.sebti@eduadmin.test"}"""))
                .andExpect(status().isOk());
        as("lina.sebti", get("/api/auth/me")).andExpect(jsonPath("$.fullName").value("Lina Sebti Alaoui"));
    }

    @Test
    void programAndYearCrud() throws Exception {
        String program = """
                {"code":"NEW","name":"%s","capacity":10,"annualFees":1500.50,"active":%s}""";
        int id = id(as("scolarite", json(post("/api/programs"), program.formatted("Nouvelle", true)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.remainingSeats").value(10)));
        as("scolarite", json(put("/api/programs/{id}", id), program.formatted("Renommée", false)))
                .andExpect(status().isOk());
        as("scolarite", get("/api/programs/{id}", id)).andExpect(jsonPath("$.name").value("Renommée"))
                .andExpect(jsonPath("$.active").value(false));
        as("scolarite", delete("/api/programs/{id}", id)).andExpect(status().isNoContent());
        as("scolarite", get("/api/programs/{id}", id)).andExpect(status().isNotFound());

        String year = """
                {"label":"2027-2028","startDate":"2027-09-01","endDate":"2028-07-15","enrollmentOpen":%s}""";
        int yearId = id(as("scolarite", json(post("/api/academic-years"), year.formatted(false)))
                .andExpect(status().isCreated()));
        as("scolarite", json(put("/api/academic-years/{id}", yearId), year.formatted(true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enrollmentOpen").value(true));
        as("scolarite", delete("/api/academic-years/{id}", yearId)).andExpect(status().isNoContent());
        as("scolarite", get("/api/academic-years")).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void adminCannotLockHimselfOut() throws Exception {
        Long id = userRepository.findByEmail("admin@eduadmin.test").orElseThrow().getId();
        as("admin", json(patch("/api/users/{id}/enabled", id), "{\"enabled\":false}")).andExpect(status().isConflict());
        as("admin", json(put("/api/users/{id}", id), """
                {"email":"admin@eduadmin.test","fullName":"A","role":"COMPTABLE"}""")).andExpect(status().isConflict());
    }

    // ===================== Recherche, tri, pagination =====================

    @Test
    void searchFilterSortAndPagination() throws Exception {
        as("scolarite", get("/api/students").param("search", "ALAMI")).andExpect(jsonPath("$.totalElements").value(1));
        as("scolarite", get("/api/students").param("programCode", "SDIA")).andExpect(jsonPath("$.totalElements").value(2));
        as("scolarite", get("/api/students").param("size", "5").param("page", "2").param("sort", "code,asc"))
                .andExpect(jsonPath("$.totalElements").value(12)).andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content", hasSize(2))).andExpect(jsonPath("$.content[1].code").value("112344"));
        // Le tri par filière garde les étudiants sans filière
        as("scolarite", get("/api/students").param("sort", "programCode,desc"))
                .andExpect(jsonPath("$.totalElements").value(12)).andExpect(jsonPath("$.content[0].programCode").value("SDIA"));
        as("scolarite", get("/api/students").param("search", "zzz")).andExpect(jsonPath("$.content").isEmpty());
        as("scolarite", get("/api/enrollments").param("status", "PENDING")).andExpect(jsonPath("$.totalElements").value(2));
        as("scolarite", get("/api/enrollments").param("from", "2026-12-01").param("to", "2026-12-01"))
                .andExpect(jsonPath("$.totalElements").value(1));
        as("comptable", get("/api/payments").param("status", "CREATED").param("sort", "amount,desc"))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.content[0].amount").value(9000.0));
        as("admin", get("/api/users").param("enabled", "false")).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void badRequestsGiveClearErrors() throws Exception {
        as("admin", get("/api/users").param("sort", "password,asc")).andExpect(status().isBadRequest());
        as("comptable", get("/api/payments").param("status", "XXX")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        as("scolarite", json(post("/api/students"), "{pas du json")).andExpect(status().isBadRequest());
        as("scolarite", get("/api/inconnu")).andExpect(status().isNotFound());
    }

    // ===================== Tableau de bord et notifications =====================

    @ParameterizedTest
    @ValueSource(strings = {"admin", "scolarite", "comptable", "mohamed.alami"})
    void everyRoleHasAtLeastThreeIndicatorsAndOneChart(String login) throws Exception {
        as(login, get("/api/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicators[2]").exists()).andExpect(jsonPath("$.charts[0].points[0]").exists());
    }

    @Test
    void dashboardFiguresComeFromTheDatabase() throws Exception {
        // 8 inscriptions acceptées : 156000 MAD attendus, 83000 encaissés
        as("comptable", get("/api/dashboard"))
                .andExpect(jsonPath("$.indicators[0].value").value(3))
                .andExpect(jsonPath("$.indicators[1].value").value(83000.0))
                .andExpect(jsonPath("$.indicators[2].value").value(73000.0))
                .andExpect(jsonPath("$.indicators[3].value").value(3));
        as("lina.sebti", get("/api/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.charts").isEmpty());
    }

    @Test
    void notificationsArePrivate() throws Exception {
        String body = as("anas.kettani", get("/api/notifications").param("unreadOnly", "true"))
                .andExpect(jsonPath("$.totalElements").value(1)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.content[0].id");
        as("mohamed.alami", patch("/api/notifications/{id}/read", id)).andExpect(status().isNotFound());
        as("anas.kettani", patch("/api/notifications/{id}/read", id)).andExpect(status().isNoContent());
        as("anas.kettani", get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(0));
        as("comptable", patch("/api/notifications/read-all")).andExpect(status().isNoContent());
        as("comptable", get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(0));
    }

    // ===================== Utilitaires =====================

    private ResultActions as(String login, AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        String token = authService.login(new LoginRequest(login + "@eduadmin.test", password)).token();
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private static AbstractMockHttpServletRequestBuilder<?> json(
            AbstractMockHttpServletRequestBuilder<?> request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private ResultActions requestEnrollment(String login, String programCode, String yearLabel) throws Exception {
        return as(login, json(post("/api/enrollments"), "{\"programId\":%d,\"academicYearId\":%d}"
                .formatted(program(programCode).getId(), year(yearLabel).getId())));
    }

    private ResultActions pay(String login, Number enrollmentId, String amount) throws Exception {
        return pay(login, enrollmentId, amount, LocalDate.now(), "%PDF-1.4");
    }

    private ResultActions pay(String login, Number enrollmentId, String amount, LocalDate date, String content)
            throws Exception {
        return as(login, multipart("/api/payments")
                .file(new MockMultipartFile("file", "recu.pdf", "application/pdf", content.getBytes()))
                .param("date", date.toString()).param("amount", amount).param("type", "TRANSFER")
                .param("enrollmentId", enrollmentId.toString()));
    }

    private static int id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    /** Inscription de l'étudiant pour l'année 2026-2027. */
    private Enrollment enrollment(String studentCode) {
        return enrollmentRepository.findAll().stream()
                .filter(e -> e.getStudent().getCode().equals(studentCode)
                        && e.getAcademicYear().getLabel().equals("2026-2027"))
                .findFirst().orElseThrow();
    }

    private Program program(String code) {
        return programRepository.findAll().stream().filter(p -> p.getCode().equals(code)).findFirst().orElseThrow();
    }

    private AcademicYear year(String label) {
        return yearRepository.findAll().stream().filter(y -> y.getLabel().equals(label)).findFirst().orElseThrow();
    }
}
