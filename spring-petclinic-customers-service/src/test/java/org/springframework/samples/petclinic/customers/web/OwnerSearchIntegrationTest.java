package org.springframework.samples.petclinic.customers.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Searches owners by last name against the in-memory HSQLDB seed data ({@code test} profile).
 * Test-only owners are inserted inside the test transaction and rolled back afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OwnerSearchIntegrationTest {

    private static final int SEED_OWNER_COUNT = 10;

    @Autowired
    MockMvc mvc;

    @Autowired
    OwnerRepository ownerRepository;

    @Test
    void shouldReturnOwnersWhoseLastNameStartsWithPrefix() throws Exception {
        insertOwner("Davidson");
        insertOwner("McDavid");

        search("dav")
            .andExpect(jsonPath("$[*].lastName", containsInAnyOrder("Davis", "Davis", "Davidson")))
            .andExpect(jsonPath("$[*].firstName", containsInAnyOrder("Betty", "Harold", "Test")));
    }

    @Test
    void shouldMatchIgnoringCase() throws Exception {
        String expected = searchBody("Davis");

        assertThat(searchBody("DAVIS")).isEqualTo(expected);
        assertThat(searchBody("davis")).isEqualTo(expected);
        search("Davis").andExpect(jsonPath("$[*].firstName", containsInAnyOrder("Betty", "Harold")));
    }

    @Test
    void shouldTrimSurroundingWhitespace() throws Exception {
        assertThat(searchBody("  dav ")).isEqualTo(searchBody("dav"));
    }

    @Test
    void shouldNotMatchTermInsideLastName() throws Exception {
        search("vis").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldTreatWildcardsLiterallyOnSeedData() throws Exception {
        search("%").andExpect(jsonPath("$", hasSize(0)));
        search("_").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldMatchPercentSignLiterally() throws Exception {
        insertOwner("%Smith");

        search("%").andExpect(jsonPath("$[*].lastName", containsInAnyOrder("%Smith")));
    }

    @Test
    void shouldMatchUnderscoreLiterally() throws Exception {
        insertOwner("D_vis");

        search("D_").andExpect(jsonPath("$[*].lastName", containsInAnyOrder("D_vis")));
    }

    @Test
    void shouldRejectTermLongerThanThirtyCharacters() throws Exception {
        mvc.perform(get("/owners").param("lastName", "a".repeat(31)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnEmptyArrayWhenNothingMatches() throws Exception {
        mvc.perform(get("/owners").param("lastName", "Zzzz"))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void shouldReturnAllOwnersForAbsentEmptyOrBlankTerm() throws Exception {
        String absent = mvc.perform(get("/owners"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(SEED_OWNER_COUNT)))
            .andReturn().getResponse().getContentAsString();
        String empty = mvc.perform(get("/owners").param("lastName", ""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(SEED_OWNER_COUNT)))
            .andReturn().getResponse().getContentAsString();
        String blank = mvc.perform(get("/owners").param("lastName", "   "))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(SEED_OWNER_COUNT)))
            .andReturn().getResponse().getContentAsString();

        assertThat(empty).isEqualTo(absent);
        assertThat(blank).isEqualTo(absent);
    }

    private ResultActions search(String term) throws Exception {
        return mvc.perform(get("/owners").param("lastName", term))
            .andExpect(status().isOk());
    }

    private String searchBody(String term) throws Exception {
        return search(term).andReturn().getResponse().getContentAsString();
    }

    private void insertOwner(String lastName) {
        Owner owner = new Owner();
        owner.setFirstName("Test");
        owner.setLastName(lastName);
        owner.setAddress("1 Test St.");
        owner.setCity("Testville");
        owner.setTelephone("6085550000");
        ownerRepository.saveAndFlush(owner);
    }
}
