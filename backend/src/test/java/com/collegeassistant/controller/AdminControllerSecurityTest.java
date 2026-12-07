package com.collegeassistant.controller;

import com.collegeassistant.service.AdminEnquiryService;
import com.collegeassistant.service.AdminEnquiryService.AdminProfile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.collegeassistant.config.SecurityConfig;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "app.admin.username=staff",
    "app.admin.password=test-password"
})
class AdminControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminEnquiryService adminEnquiries;

    @Test
    void requiresTheConfiguredCollegeAdminCredentials() throws Exception {
        mockMvc.perform(get("/api/admin/profile"))
            .andExpect(status().isUnauthorized());

        when(adminEnquiries.profile()).thenReturn(
            new AdminProfile(1L, "Sreenidhi Institute of Science and Technology"));
        String credentials = Base64.getEncoder().encodeToString(
            "staff:test-password".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(get("/api/admin/profile").header("Authorization", "Basic " + credentials))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.collegeId").value(1))
            .andExpect(jsonPath("$.collegeName").value("Sreenidhi Institute of Science and Technology"));
    }
}
