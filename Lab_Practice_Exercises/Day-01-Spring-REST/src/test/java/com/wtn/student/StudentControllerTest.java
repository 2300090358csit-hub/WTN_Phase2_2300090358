package com.wtn.student;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StudentControllerTest {
    @Autowired MockMvc mvc;
    private final String student = """
        {"studentId":101,"studentName":"Ananya","department":"CSE","email":"ananya@example.com","marks":85}
        """;

    @Test
    void completeCrudFlow() throws Exception {
        mvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(student))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.studentId").value(101));
        mvc.perform(get("/students")).andExpect(status().isOk()).andExpect(jsonPath("$[0].studentName").value("Ananya"));
        mvc.perform(get("/students/101")).andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(85));
        mvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(student))
                .andExpect(status().isConflict());
        mvc.perform(put("/students/101").contentType(MediaType.APPLICATION_JSON).content(student.replace("85","95")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(95));
        mvc.perform(delete("/students/101")).andExpect(status().isNoContent());
        mvc.perform(get("/students/101")).andExpect(status().isNotFound());
        mvc.perform(put("/students/101").contentType(MediaType.APPLICATION_JSON).content(student))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/students/101")).andExpect(status().isNotFound());
    }
}
