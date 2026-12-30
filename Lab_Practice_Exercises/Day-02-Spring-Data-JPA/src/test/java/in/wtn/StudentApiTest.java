package in.wtn;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:lab;MODE=MySQL",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class StudentApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    String body = """
        {"studentName": "Anu", "department": "CSIT", "email": "anu@example.org", "marks": 88}
        """;

    @Test void crudAndSearch() throws Exception {
        String result = mvc.perform(post("/students").contentType("application/json").content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = "/students/" + mapper.readTree(result).get("studentId").asLong();
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(88));
        mvc.perform(get("/students/by-name?name=Anu")).andExpect(jsonPath("$[0].marks").value(88));
        mvc.perform(get("/students/above?marks=87")).andExpect(jsonPath("$[0].studentName").value("Anu"));
        mvc.perform(get("/students?department=CSIT")).andExpect(jsonPath("$[0].marks").value(88));
        mvc.perform(put(path).contentType("application/json").content(body.replace("88","100")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(100));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }
}
