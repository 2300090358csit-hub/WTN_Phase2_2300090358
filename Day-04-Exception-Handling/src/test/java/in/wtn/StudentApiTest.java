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
        {"studentName": "Anu", "department": "CSIT", "email": "anu@example.org", "marks": 88, "city": "Guntur", "courses": ["Java", "SQL"]}
        """;

    @Test void crudAndSearch() throws Exception {
        String result = mvc.perform(post("/students").contentType("application/json").content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = "/students/" + mapper.readTree(result).get("studentId").asLong();
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(88));
        mvc.perform(get("/students/by-name?name=Anu")).andExpect(jsonPath("$[0].marks").value(88));
        mvc.perform(get("/students/above?marks=87")).andExpect(jsonPath("$[0].studentName").value("Anu"));
        mvc.perform(get("/students?department=CSIT")).andExpect(jsonPath("$.content[0].marks").value(88));
        String other = body.replace("Anu","Bina").replace("anu@","bina@").replace("88","95");
        mvc.perform(post("/students").contentType("application/json").content(other))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.courses.length()").value(2));
        mvc.perform(get("/students?page=0&size=1&sort=marks,desc"))
            .andExpect(jsonPath("$.content[0].studentName").value("Bina"));
        mvc.perform(get("/students?page=1&size=1&sort=studentName,desc"))
            .andExpect(jsonPath("$.content[0].address.city").value("Guntur"));
        mvc.perform(get("/students/above-average")).andExpect(jsonPath("$[0].marks").value(95));
        mvc.perform(post("/students").contentType("application/json").content(body))
            .andExpect(status().isConflict());
        mvc.perform(put(path).contentType("application/json").content(body.replace("88","100")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(100));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test void validation() throws Exception {
        String bad = body.replace("Anu"," ").replace("anu@example.org","bad").replace("88","101");
        mvc.perform(post("/students").contentType("application/json").content(bad))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.marks").exists())
            .andExpect(jsonPath("$.email").exists()).andExpect(jsonPath("$.studentName").exists());
    }
}
