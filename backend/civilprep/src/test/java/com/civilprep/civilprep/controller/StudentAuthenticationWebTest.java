package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.StudentLoginResponse;
import com.civilprep.civilprep.dto.StudentProfileResponse;
import com.civilprep.civilprep.dto.StudentRegistrationResponse;
import com.civilprep.civilprep.exception.EmailAlreadyExistsException;
import com.civilprep.civilprep.exception.GlobalExceptionHandler;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.service.LibraryService;
import com.civilprep.civilprep.service.PasswordRecoveryService;
import com.civilprep.civilprep.service.PlatformAccountService;
import com.civilprep.civilprep.service.AdminDashboardService;
import com.civilprep.civilprep.service.LibrarySeatService;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.service.SeatBookingService;
import com.civilprep.civilprep.service.StudentService;
import com.civilprep.civilprep.service.StudyMaterialService;
import com.civilprep.civilprep.security.SecuritySessionService;
import com.civilprep.civilprep.config.SecurityConfig;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AdminController.class,
        AuthController.class,
        StudentController.class,
        LibraryController.class,
        StudyMaterialController.class,
        AdminStudyMaterialController.class
})
@Import({SecurityConfig.class, GlobalExceptionHandler.class, SecuritySessionService.class})
class StudentAuthenticationWebTest {

    @DynamicPropertySource
    static void adminCredentials(DynamicPropertyRegistry registry) {
        registry.add("civilprep.admin.email", () -> "admin@example.com");
        registry.add(
                "civilprep.admin.password-hash",
                () -> new BCryptPasswordEncoder().encode("admin-password")
        );
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private LibraryService libraryService;

    @MockitoBean
    private PasswordRecoveryService passwordRecoveryService;

    @MockitoBean
    private PlatformAccountService platformAccountService;

    @MockitoBean
    private PlatformAccountRepository platformAccountRepository;

    @MockitoBean
    private AdminDashboardService adminDashboardService;

    @MockitoBean
    private LibrarySeatService librarySeatService;

    @MockitoBean
    private SeatBookingService seatBookingService;

    @MockitoBean
    private StudyMaterialService studyMaterialService;

    @Test
    void adminLoginUsesAdminManagerAndAdminCredentialsDoNotAuthenticateAsStudent()
            throws Exception {
        when(studentService.loginStudent(any()))
                .thenThrow(new InvalidCredentialsException("Invalid email or password."));

        CsrfRequest adminCsrf = csrfRequest(null);
        MvcResult adminLoginResult = mockMvc.perform(post("/api/admin/login")
                        .cookie(adminCsrf.cookie())
                        .header("X-XSRF-TOKEN", adminCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.com","password":"admin-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        MockHttpSession adminSession =
                (MockHttpSession) adminLoginResult.getRequest().getSession(false);
        assertNotNull(adminSession);
        mockMvc.perform(get("/api/admin/me").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.com"));

        CsrfRequest studentCsrf = csrfRequest(null);
        mockMvc.perform(post("/api/students/login")
                        .cookie(studentCsrf.cookie())
                        .header("X-XSRF-TOKEN", studentCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.com","password":"admin-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginCreatesSessionAndLogoutInvalidatesIt() throws Exception {
        when(studentService.loginStudent(any()))
                .thenReturn(new StudentLoginResponse(7L, "Student Name", "student@example.com"));
        when(studentService.getStudentProfile(7L))
                .thenReturn(new StudentProfileResponse(
                        7L,
                        "Student Name",
                        "student@example.com",
                        "Pune",
                        "UPSC",
                        "9876543210",
                        LocalDateTime.now()
                ));

        CsrfRequest csrf = csrfRequest(null);
        MvcResult loginResult = mockMvc.perform(post("/api/students/login")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"example-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("student@example.com"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        mockMvc.perform(get("/api/students/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        CsrfRequest logoutCsrf = csrfRequest(session);
        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .cookie(logoutCsrf.cookie())
                        .header("X-XSRF-TOKEN", logoutCsrf.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationIsPublicWithValidCsrfAndPersistsThroughService() throws Exception {
        when(studentService.registerStudent(any()))
                .thenReturn(new StudentRegistrationResponse(
                        8L,
                        "New Student",
                        "new@example.com",
                        "9876543210",
                        LocalDateTime.now()
                ));

        CsrfRequest csrf = csrfRequest(null);
        mockMvc.perform(post("/api/students/register")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"New Student",
                                  "email":"new@example.com",
                                  "phoneNumber":"9876543210",
                                  "city":"Pune",
                                  "exam":"UPSC",
                                  "password":"example-password"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.email").value("new@example.com"));
    }

    @Test
    void registrationStillRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/students/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"New Student",
                                  "email":"new@example.com",
                                  "phoneNumber":"9876543210",
                                  "city":"Pune",
                                  "exam":"UPSC",
                                  "password":"example-password"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void corsPreflightAllowsBothFrontendOriginsWithCredentialAndCsrfHeaders()
            throws Exception {
        for (String origin : new String[] {
                "http://localhost:5501",
                "http://127.0.0.1:5501"
        }) {
            mockMvc.perform(options("/api/study-tasks/1/completion")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "PATCH")
                            .header(
                                    "Access-Control-Request-Headers",
                                    "content-type,x-xsrf-token"
                            ))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin))
                    .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                    .andExpect(header().string(
                            "Access-Control-Allow-Methods",
                            org.hamcrest.Matchers.containsString("PATCH")
                    ))
                    .andExpect(header().string(
                            "Access-Control-Allow-Headers",
                            org.hamcrest.Matchers.containsString("x-xsrf-token")
                    ));
        }
    }

    @Test
    void corsPreflightRejectsUnlistedOrigins() throws Exception {
        mockMvc.perform(options("/api/study-tasks")
                        .header("Origin", "http://example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void duplicateRegistrationReturnsConflict() throws Exception {
        when(studentService.registerStudent(any()))
                .thenThrow(new EmailAlreadyExistsException(
                        "A student account with this email already exists."
                ));

        CsrfRequest csrf = csrfRequest(null);
        mockMvc.perform(post("/api/students/register")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"Existing Student",
                                  "email":"existing@example.com",
                                  "phoneNumber":"9876543210",
                                  "city":"Pune",
                                  "exam":"UPSC",
                                  "password":"example-password"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("A student account with this email already exists."));
    }

    @Test
    void studentCannotCallAdminLibraryApi() throws Exception {
        when(studentService.loginStudent(any()))
                .thenReturn(new StudentLoginResponse(7L, "Student Name", "student@example.com"));

        CsrfRequest loginCsrf = csrfRequest(null);
        MvcResult loginResult = mockMvc.perform(post("/api/students/login")
                        .cookie(loginCsrf.cookie())
                        .header("X-XSRF-TOKEN", loginCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"example-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        CsrfRequest adminCsrf = csrfRequest(session);
        mockMvc.perform(post("/api/libraries")
                        .session(session)
                        .cookie(adminCsrf.cookie())
                        .header("X-XSRF-TOKEN", adminCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(libraryService);
    }

    @Test
    void regularAdminCannotCreateAdminAccountsOrReviewLibraries() throws Exception {
        CsrfRequest loginCsrf = csrfRequest(null);
        MvcResult loginResult = mockMvc.perform(post("/api/admin/login")
                        .cookie(loginCsrf.cookie())
                        .header("X-XSRF-TOKEN", loginCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.com","password":"admin-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        CsrfRequest accountCsrf = csrfRequest(session);
        mockMvc.perform(post("/api/admin/accounts")
                        .session(session)
                        .cookie(accountCsrf.cookie())
                        .header("X-XSRF-TOKEN", accountCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email":"new-admin@example.com",
                                  "password":"example-password",
                                  "fullName":"New Admin"
                                }
                                """))
                .andExpect(status().isForbidden());

        CsrfRequest reviewCsrf = csrfRequest(session);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/libraries/5/approval")
                        .session(session)
                        .cookie(reviewCsrf.cookie())
                        .header("X-XSRF-TOKEN", reviewCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"APPROVED"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(platformAccountService, libraryService);
    }

    @Test
    void studyMaterialsRequireStudentAndProvidePreviewAndDownloadForAuthenticatedStudent()
            throws Exception {
        mockMvc.perform(get("/api/study-materials"))
                .andExpect(status().isUnauthorized());

        when(studentService.loginStudent(any()))
                .thenReturn(new StudentLoginResponse(7L, "Student Name", "student@example.com"));
        CsrfRequest csrf = csrfRequest(null);
        MvcResult loginResult = mockMvc.perform(post("/api/students/login")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"example-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        when(studyMaterialService.getAvailableMaterials(null, null, null))
                .thenReturn(java.util.List.of());
        mockMvc.perform(get("/api/study-materials").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        var pdf = new StudyMaterialService.StudyMaterialFile(
                new ByteArrayResource("%PDF-1.4".getBytes()),
                "Polity notes"
        );
        when(studyMaterialService.getAvailableFile(1L)).thenReturn(pdf);
        mockMvc.perform(get("/api/study-materials/1/content").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string(
                        "Content-Disposition",
                        org.hamcrest.Matchers.containsString("inline")
                ));
        mockMvc.perform(get("/api/study-materials/1/download").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Content-Disposition",
                        org.hamcrest.Matchers.containsString("attachment")
                ));
        mockMvc.perform(get("/api/admin/study-materials/1/download").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void materialUploadRequiresDatabaseBackedAdminAccount() throws Exception {
        CsrfRequest csrf = csrfRequest(null);
        MvcResult loginResult = mockMvc.perform(post("/api/admin/login")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.com","password":"admin-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);
        CsrfRequest uploadCsrf = csrfRequest(session);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/admin/study-materials")
                        .file(new MockMultipartFile(
                                "file",
                                "notes.pdf",
                                "application/pdf",
                                "%PDF-1.4".getBytes()
                        ))
                        .param("title", "Notes")
                        .param("category", "UPSC")
                        .param("subject", "Polity")
                        .param("rightsConfirmed", "true")
                        .session(session)
                        .cookie(uploadCsrf.cookie())
                        .header("X-XSRF-TOKEN", uploadCsrf.token()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(studyMaterialService);
    }

    private CsrfRequest csrfRequest(MockHttpSession session) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/auth/csrf");
        if (session != null) {
            request.session(session);
        }

        MvcResult result = mockMvc.perform(request).andReturn();
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(cookie);
        String responseBody = result.getResponse().getContentAsString();
        String token = responseBody.replaceAll("^.*\"token\":\"([^\"]+)\".*$", "$1");
        return new CsrfRequest(cookie, token);
    }

    private record CsrfRequest(Cookie cookie, String token) {
    }
}
