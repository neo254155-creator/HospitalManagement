package com.Spring.hospitalManagement;

import com.Spring.hospitalManagement.entity.Doctor;
import com.Spring.hospitalManagement.entity.User;
import com.Spring.hospitalManagement.entity.type.RoleType;
import com.Spring.hospitalManagement.repository.DoctorRepository;
import com.Spring.hospitalManagement.repository.PatientRepository;
import com.Spring.hospitalManagement.repository.UserRepository;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:deployment;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secretKey=deployment-test-secret-with-more-than-sixty-four-characters-for-hmac-signing"
})
@AutoConfigureMockMvc
@Import(DeploymentSmokeTests.AdminPermissionEndpoint.class)
class DeploymentSmokeTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired DoctorRepository doctors;
    @MockitoSpyBean PatientRepository patients;
    @Autowired PlatformTransactionManager transactions;

    private JsonNode signup(String username, String name) throws Exception {
        var request = json.createObjectNode().put("username", username).put("name", name)
                .put("password", "test-password");
        request.putArray("roles").add("ADMIN").add("DOCTOR");
        String body = request.toString();
        return json.readTree(mvc.perform(post("/auth/signup").contentType("application/json").content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String login(String username) throws Exception {
        String body = json.createObjectNode().put("username", username).put("password", "test-password").toString();
        return json.readTree(mvc.perform(post("/auth/login").contentType("application/json").content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("jwt").asText();
    }

    @Test void invalidCredentialsAndMalformedBodiesReturnBadRequest() throws Exception {
        mvc.perform(post("/auth/signup").contentType("application/json").content(
                json.createObjectNode().put("username", "blank@example.test")
                        .put("name", "Blank").put("password", " ").toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/login").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/signup").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test void invalidAppointmentReturnsBadRequest() throws Exception {
        signup("invalid@example.test", "Invalid");
        String token = login("invalid@example.test");
        mvc.perform(post("/patients/appointments").header("Authorization", "Bearer " + token)
                .contentType("application/json").content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post("/patients/appointments").header("Authorization", "Bearer " + token)
                .contentType("application/json").content(json.createObjectNode().put("doctorId", 1).toString()))
                .andExpect(status().isBadRequest());
    }

    @Test void unknownUserCannotLogin() throws Exception {
        String body = json.createObjectNode().put("username", "missing@example.test")
                .put("password", "test-password").toString();
        mvc.perform(post("/auth/login").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test void adminCanReadPatientByIdAndReuseProfileCache() throws Exception {
        long adminId = signup("adminlookup@example.test", "Admin").get("id").asLong();
        long patientId = signup("cached@example.test", "Cached").get("id").asLong();
        new TransactionTemplate(transactions).executeWithoutResult(status ->
                users.findById(adminId).orElseThrow().getRoles().add(RoleType.ADMIN));
        String admin = "Bearer " + login("adminlookup@example.test");
        String patient = "Bearer " + login("cached@example.test");
        String path = "/admin/patients/" + patientId;

        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(patientId))
                .andExpect(jsonPath("$.name").value("Cached"));
        mvc.perform(get(path).header("Authorization", patient)).andExpect(status().isForbidden());
        mvc.perform(get("/patients/profile").header("Authorization", patient))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Cached"));
        verify(patients, times(1)).findById(patientId);

        mvc.perform(get("/admin/patients/0").header("Authorization", admin))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/admin/patients/999999").header("Authorization", admin))
                .andExpect(status().isNotFound());
    }

    @Test void adminDeleteUsesGrantedPermissionStrings() throws Exception {
        Long userId = signup("permissions@example.test", "Permissions").get("id").asLong();
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            User user = users.findById(userId).orElseThrow();
            user.getRoles().clear();
            user.getRoles().add(RoleType.ADMIN);
        });
        String token = login("permissions@example.test");
        mvc.perform(delete("/admin/test-permission").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            User user = users.findById(userId).orElseThrow();
            user.getRoles().clear();
            user.getRoles().add(RoleType.PATIENT);
        });
        mvc.perform(delete("/admin/test-permission").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            User user = users.findById(userId).orElseThrow();
            user.getRoles().clear();
            user.getRoles().add(RoleType.DOCTOR);
        });
        mvc.perform(delete("/admin/test-permission").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/admin/patients").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class AdminPermissionEndpoint {
        @DeleteMapping("/admin/test-permission")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void deleteWithPermission() {
        }
    }

    @Test void signupLoginProfileAndAppointmentOwnership() throws Exception {
        mvc.perform(get("/public/doctors")).andExpect(status().isOk());
        mvc.perform(get("/patients/profile")).andExpect(status().isUnauthorized());

        JsonNode alice = signup("alice@example.test", "Alice");
        JsonNode bob = signup("bob@example.test", "Bob");
        User aliceUser = users.findById(alice.get("id").asLong()).orElseThrow();
        assertEquals(java.util.Set.of(RoleType.PATIENT), aliceUser.getRoles());
        String token = login("alice@example.test");
        mvc.perform(get("/patients/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Alice"));
        mvc.perform(get("/admin/patients").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        Long doctorId = new TransactionTemplate(transactions).execute(status -> {
            User doctorUser = users.findById(bob.get("id").asLong()).orElseThrow();
            doctorUser.getRoles().add(RoleType.DOCTOR);
            return doctors.save(Doctor.builder().user(doctorUser).name("Dr Bob")
                    .specialization("General").email("bob@example.test").build()).getId();
        });

        String appointment = "{\"doctorId\":" + doctorId
                + ",\"appointmentTime\":\"2030-01-01T10:00:00\",\"reason\":\"Checkup\"}";
        String created = mvc.perform(post("/patients/appointments").header("Authorization", "Bearer " + token)
                .contentType("application/json").content(appointment)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long appointmentId = json.readTree(created).get("id").asLong();
        String path = "/patients/appointments/" + appointmentId;
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId))
                .andExpect(jsonPath("$.reason").value("Checkup"))
                .andExpect(jsonPath("$.doctor.id").value(doctorId));
        mvc.perform(get(path).header("Authorization", "Bearer " + login("bob@example.test")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/patients/appointments/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        String anotherPatientAppointment = appointment.substring(0, appointment.length()-1)
                + ",\"patientId\":" + bob.get("id") + "}";
        mvc.perform(post("/patients/appointments").header("Authorization", "Bearer " + token)
                .contentType("application/json").content(anotherPatientAppointment))
                .andExpect(status().isForbidden());

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            User doctorUser = users.findById(bob.get("id").asLong()).orElseThrow();
            doctorUser.getRoles().clear();
            doctorUser.getRoles().add(RoleType.DOCTOR);
        });
        String doctorToken = login("bob@example.test");
        mvc.perform(get(path).header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/doctors/appointments").header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].reason").value("Checkup"));
        mvc.perform(post("/patients/appointments").header("Authorization", "Bearer " + doctorToken)
                .contentType("application/json").content(appointment)).andExpect(status().isForbidden());
        mvc.perform(get("/patients/profile").header("Authorization", "Bearer "))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/patients/profile").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }
}
