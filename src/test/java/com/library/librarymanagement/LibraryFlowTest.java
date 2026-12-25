package com.library.librarymanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.librarymanagement.repository.ReaderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:flowtest",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class LibraryFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ReaderRepository readers;

    private MockHttpSession register(String name, boolean librarian) throws Exception {
        MockHttpSession session = new MockHttpSession();
        String input = """
                {"name":"%s","email":"%s@example.test","password":"sample-only"}
                """.formatted(name, name);
        mvc.perform(post("/readers/register").session(session).contentType(APPLICATION_JSON).content(input))
                .andExpect(status().isOk()).andExpect(jsonPath("$.librarian").value(librarian))
                .andExpect(jsonPath("$.password").doesNotExist());
        assertNotEquals("sample-only", readers.findByEmail(name + "@example.test").getPassword());
        return session;
    }

    @Test
    void onlyLibrarianCanApproveAndEachCopyIsReturnedOnce() throws Exception {
        var admin = register("librarian", true);
        var reader = register("reader", false);
        String book = mvc.perform(post("/books").session(admin).contentType(APPLICATION_JSON)
                        .content("""
                            {"title":"The Odyssey","author":"Homer","quantity":1}
                            """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(book).get("id").asLong();
        String request = "{\"bookId\":" + id + "}";
        String result = mvc.perform(post("/borrow/request").session(reader)
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REQUESTED"))
                .andReturn().getResponse().getContentAsString();
        long loan = mapper.readTree(result).get("id").asLong();
        mvc.perform(post("/borrow/request").session(reader).contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isConflict());
        mvc.perform(put("/borrow/approve/" + loan).session(reader)).andExpect(status().isForbidden());
        mvc.perform(put("/borrow/approve/" + loan).session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(get("/books/" + id)).andExpect(jsonPath("$.quantity").value(0));
        mvc.perform(put("/borrow/return/" + loan).session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RETURNED"));
        mvc.perform(put("/borrow/return/" + loan).session(admin)).andExpect(status().isConflict());
        mvc.perform(get("/books/" + id)).andExpect(jsonPath("$.quantity").value(1));
    }
}
