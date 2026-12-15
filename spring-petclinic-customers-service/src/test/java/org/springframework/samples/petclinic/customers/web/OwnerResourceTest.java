package org.springframework.samples.petclinic.customers.web;

import java.net.URI;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.web.mapper.OwnerEntityMapper;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for the optional {@code lastName} search term on {@code GET /owners}.
 */
@WebMvcTest(OwnerResource.class)
@ActiveProfiles("test")
class OwnerResourceTest {

    private static final List<String> OWNER_FIELDS =
        List.of("id", "firstName", "lastName", "address", "city", "telephone", "pets");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    OwnerRepository ownerRepository;

    @MockitoBean
    OwnerEntityMapper ownerEntityMapper;

    @Test
    void shouldTrimTermAndSearchByLastNamePrefix() throws Exception {
        given(ownerRepository.findByLastNameStartingWithIgnoreCase("dav")).willReturn(List.of(davis()));

        mvc.perform(get("/owners").param("lastName", "  dav ").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].lastName").value("Davis"));

        verify(ownerRepository).findByLastNameStartingWithIgnoreCase("dav");
        verify(ownerRepository, never()).findAll();
    }

    @Test
    void shouldAcceptTermOfExactlyThirtyCharacters() throws Exception {
        String term = "a".repeat(30);

        mvc.perform(get("/owners").param("lastName", term))
            .andExpect(status().isOk());

        verify(ownerRepository).findByLastNameStartingWithIgnoreCase(term);
    }

    @Test
    void shouldRejectTermLongerThanThirtyCharactersWithoutQuerying() throws Exception {
        mvc.perform(get("/owners").param("lastName", "a".repeat(31)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(ownerRepository);
    }

    @Test
    void shouldApplyLengthLimitAfterTrimming() throws Exception {
        String term = "a".repeat(30);

        mvc.perform(get("/owners").param("lastName", "  " + term + "  "))
            .andExpect(status().isOk());

        verify(ownerRepository).findByLastNameStartingWithIgnoreCase(term);
    }

    @Test
    void shouldReturnSameOwnerFieldsAsUnfilteredList() throws Exception {
        given(ownerRepository.findAll()).willReturn(List.of(davis()));
        given(ownerRepository.findByLastNameStartingWithIgnoreCase("dav")).willReturn(List.of(davis()));

        ResultActions unfiltered = mvc.perform(get("/owners").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());
        ResultActions filtered = mvc.perform(get("/owners").param("lastName", "dav").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());

        for (String field : OWNER_FIELDS) {
            unfiltered.andExpect(jsonPath("$[0]." + field).hasJsonPath());
            filtered.andExpect(jsonPath("$[0]." + field).hasJsonPath());
        }
        filtered
            .andExpect(jsonPath("$[0].firstName").value("Betty"))
            .andExpect(jsonPath("$[0].lastName").value("Davis"))
            .andExpect(jsonPath("$[0].address").value("638 Cardinal Ave."))
            .andExpect(jsonPath("$[0].city").value("Sun Prairie"))
            .andExpect(jsonPath("$[0].telephone").value("6085551749"))
            .andExpect(jsonPath("$[0].pets[0].name").value("Basil"));
    }

    @Test
    void shouldReturnAllOwnersWhenTermIsAbsent() throws Exception {
        mvc.perform(get("/owners"))
            .andExpect(status().isOk());

        verifyFindAllOnly();
    }

    @Test
    void shouldReturnAllOwnersWhenTermIsEmpty() throws Exception {
        mvc.perform(get("/owners").param("lastName", ""))
            .andExpect(status().isOk());

        verifyFindAllOnly();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("blankTermRequests")
    void shouldReturnAllOwnersWhenTermIsBlank(RequestBuilder request) throws Exception {
        List<Owner> allOwners = List.of(davis(), franklin());
        given(ownerRepository.findAll()).willReturn(allOwners);

        mvc.perform(request)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(allOwners.size()));

        verifyFindAllOnly();
    }

    static Stream<Arguments> blankTermRequests() {
        return Stream.of(
            Arguments.of(Named.of("single encoded space %20",
                get(URI.create("/owners?lastName=%20")).accept(MediaType.APPLICATION_JSON))),
            Arguments.of(Named.of("repeated encoded spaces %20%20%20",
                get(URI.create("/owners?lastName=%20%20%20")).accept(MediaType.APPLICATION_JSON))),
            Arguments.of(Named.of("literal spaces",
                get("/owners").param("lastName", "   ").accept(MediaType.APPLICATION_JSON))),
            Arguments.of(Named.of("40 encoded spaces (longer than the 30-char limit)",
                get(URI.create("/owners?lastName=" + "%20".repeat(40))).accept(MediaType.APPLICATION_JSON)))
        );
    }

    private void verifyFindAllOnly() {
        verify(ownerRepository, times(1)).findAll();
        verify(ownerRepository, never()).findByLastNameStartingWithIgnoreCase(anyString());
    }

    private static Owner davis() {
        Owner owner = new Owner();
        owner.setFirstName("Betty");
        owner.setLastName("Davis");
        owner.setAddress("638 Cardinal Ave.");
        owner.setCity("Sun Prairie");
        owner.setTelephone("6085551749");
        Pet pet = new Pet();
        pet.setId(2);
        pet.setName("Basil");
        owner.addPet(pet);
        return owner;
    }

    private static Owner franklin() {
        Owner owner = new Owner();
        owner.setFirstName("George");
        owner.setLastName("Franklin");
        owner.setAddress("110 W. Liberty St.");
        owner.setCity("Madison");
        owner.setTelephone("6085551023");
        return owner;
    }
}
