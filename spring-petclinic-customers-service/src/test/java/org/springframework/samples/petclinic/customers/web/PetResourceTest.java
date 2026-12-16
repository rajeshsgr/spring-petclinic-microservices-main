package org.springframework.samples.petclinic.customers.web;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * @author Maciej Szarlinski
 */
@WebMvcTest(PetResource.class)
@ActiveProfiles("test")
class PetResourceTest {

    private static final String BIRTH_DATE_IN_FUTURE_MESSAGE = "Birth date cannot be in the future";
    private static final String PET_NAME_BLANK_MESSAGE = "Pet name must not be blank";
    private static final String PET_NAME_TOO_LONG_MESSAGE = "Pet name must be at most 30 characters";

    private static final String NAME_30 = "A".repeat(30);
    private static final String NAME_31 = "A".repeat(31);

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PetRepository petRepository;

    @MockitoBean
    OwnerRepository ownerRepository;

    @Test
    void shouldGetAPetInJSonFormat() throws Exception {

        Pet pet = setupPet();

        given(petRepository.findById(2)).willReturn(Optional.of(pet));


        mvc.perform(get("/owners/2/pets/2").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.name").value("Basil"))
            .andExpect(jsonPath("$.type.id").value(6));
    }

    @Test
    void shouldReturnNotFoundWhenPetDoesNotExist() throws Exception {
        given(petRepository.findById(99)).willReturn(Optional.empty());

        mvc.perform(get("/owners/2/pets/99").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectFuturePetBirthdayOnUpdate() throws Exception{
        String futureDate = LocalDate.now().plusYears(1).toString();
        String futureBirthDateJson = """
        {"name": "Basil", "typeId": 6, "birthDate": "%s"}
        """.formatted(futureDate);

        mvc.perform(put("/owners/2/pets/2")
            .contentType(MediaType.APPLICATION_JSON)
            .content(futureBirthDateJson))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectFuturePetBirthdayOnPost() throws Exception{
        String futureDate = LocalDate.now().plusYears(1).toString();
        String futureBirthDateJson = """
        {"name": "Basil", "typeId": 6, "birthDate": "%s"}
        """.formatted(futureDate);

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content(futureBirthDateJson))
            .andExpect(status().isBadRequest());
    }

    /**
     * Spec US2-2 (pet unchanged): the controller can only change a stored pet by loading it with
     * {@code findById} and writing it with {@code save}. Neither is called, so the stored pet cannot change.
     */
    @Test
    void shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet() throws Exception {
        String futureDate = LocalDate.now().plusYears(1).toString();

        mvc.perform(put("/owners/2/pets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Changed", "typeId": 6, "birthDate": "%s"}
                    """.formatted(futureDate)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value(BIRTH_DATE_IN_FUTURE_MESSAGE));

        verify(petRepository, never()).findById(anyInt());
        verify(petRepository, never()).findPetTypeById(anyInt());
        verify(petRepository, never()).save(any(Pet.class));
    }

    @Test
    void shouldRejectPetBirthdayOfTomorrowOnUpdateBeforeAnyLookup() throws Exception {
        String tomorrow = LocalDate.now().plusDays(1).toString();

        mvc.perform(put("/owners/2/pets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Basil", "typeId": 6, "birthDate": "%s"}
                    """.formatted(tomorrow)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value(BIRTH_DATE_IN_FUTURE_MESSAGE));

        verify(petRepository, never()).findById(anyInt());
        verify(ownerRepository, never()).findById(anyInt());
        verify(petRepository, never()).save(any(Pet.class));
    }

    @Test
    void shouldRejectFutureBirthDateOnPostBeforeOwnerLookup() throws Exception {
        String futureDate = LocalDate.now().plusYears(1).toString();

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Basil", "typeId": 6, "birthDate": "%s"}
                    """.formatted(futureDate)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value(BIRTH_DATE_IN_FUTURE_MESSAGE));

        verify(ownerRepository, never()).findById(anyInt());
        verify(petRepository, never()).findById(anyInt());
        verify(petRepository, never()).save(any(Pet.class));
    }

    @Test
    void shouldRejectPetBirthdayOfTomorrowOnPostBeforeOwnerLookup() throws Exception {
        String tomorrow = LocalDate.now().plusDays(1).toString();

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Basil", "typeId": 6, "birthDate": "%s"}
                    """.formatted(tomorrow)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value(BIRTH_DATE_IN_FUTURE_MESSAGE));

        verify(ownerRepository, never()).findById(anyInt());
        verify(petRepository, never()).findById(anyInt());
        verify(petRepository, never()).save(any(Pet.class));
    }

    @Test
    void shouldCreatePetWithTodayBirthDate() throws Exception {
        assertPetCreatedWithBirthDate(LocalDate.now().toString());
    }

    @Test
    void shouldCreatePetWithPastBirthDate() throws Exception {
        assertPetCreatedWithBirthDate(LocalDate.now().minusYears(2).toString());
    }

    @Test
    void shouldUpdatePetWithTodayBirthDate() throws Exception {
        assertPetUpdatedWithBirthDate(LocalDate.now().toString());
    }

    @Test
    void shouldUpdatePetWithPastBirthDate() throws Exception {
        assertPetUpdatedWithBirthDate(LocalDate.now().minusYears(2).toString());
    }

    @Test
    void shouldCreatePetWithoutBirthDateAsBefore() throws Exception {
        Pet existingPet = setupPet();
        given(ownerRepository.findById(2)).willReturn(Optional.of(existingPet.getOwner()));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(existingPet.getType()));
        given(petRepository.save(any(Pet.class))).willAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "New pet", "typeId": 6}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("New pet"))
            .andExpect(jsonPath("$.type.id").value(6));

        verify(ownerRepository).findById(2);
        verify(petRepository).save(any(Pet.class));
    }

    @Test
    void shouldUpdatePetWithoutBirthDateAsBefore() throws Exception {
        Pet pet = setupPet();
        pet.setBirthDate(Date.from(LocalDate.of(2020, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant()));
        given(petRepository.findById(2)).willReturn(Optional.of(pet));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(pet.getType()));

        mvc.perform(put("/owners/2/pets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Updated", "typeId": 6}
                    """))
            .andExpect(status().isNoContent());

        verify(petRepository).findById(2);
        verify(petRepository).save(pet);
        assertThat(pet.getName()).isEqualTo("Updated");
        // Unchanged behaviour: the update copies the (missing) birth date from the request.
        assertThat(pet.getBirthDate()).isNull();
    }

    private void assertPetCreatedWithBirthDate(String birthDate) throws Exception {
        Pet existingPet = setupPet();
        given(ownerRepository.findById(2)).willReturn(Optional.of(existingPet.getOwner()));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(existingPet.getType()));
        given(petRepository.save(any(Pet.class))).willAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "New pet", "typeId": 6, "birthDate": "%s"}
                    """.formatted(birthDate)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("New pet"));

        verify(petRepository).save(any(Pet.class));
    }

    private void assertPetUpdatedWithBirthDate(String birthDate) throws Exception {
        Pet pet = setupPet();
        given(petRepository.findById(2)).willReturn(Optional.of(pet));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(pet.getType()));

        mvc.perform(put("/owners/2/pets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Updated", "typeId": 6, "birthDate": "%s"}
                    """.formatted(birthDate)))
            .andExpect(status().isNoContent());

        verify(petRepository).save(pet);
        assertThat(pet.getName()).isEqualTo("Updated");
    }

    @Test
    void shouldUpdatePetUsingPathIdWithoutBodyId() throws Exception {
        Pet pet = setupPet();
        given(petRepository.findById(2)).willReturn(Optional.of(pet));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(pet.getType()));

        mvc.perform(put("/owners/2/pets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Updated", "typeId": 6, "birthDate": "2020-01-01"}
                    """))
            .andExpect(status().isNoContent());

        verify(petRepository).findById(2);
        verify(petRepository).save(pet);
        assertThat(pet.getId()).isEqualTo(2);
        assertThat(pet.getName()).isEqualTo("Updated");
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNonexistentPathPet() throws Exception {
        given(petRepository.findById(99)).willReturn(Optional.empty());

        mvc.perform(put("/owners/2/pets/99")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Basil", "typeId": 6, "birthDate": "2020-01-01"}
                    """))
            .andExpect(status().isNotFound());

        verify(petRepository).findById(99);
        verify(petRepository, never()).save(any(Pet.class));
    }

    @Test
    void shouldCreatePetWithoutBodyId() throws Exception {
        Pet existingPet = setupPet();
        given(ownerRepository.findById(2)).willReturn(Optional.of(existingPet.getOwner()));
        given(petRepository.findPetTypeById(6)).willReturn(Optional.of(existingPet.getType()));
        given(petRepository.save(any(Pet.class))).willAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(post("/owners/2/pets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "New pet", "typeId": 6, "birthDate": "2020-01-01"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("New pet"))
            .andExpect(jsonPath("$.type.id").value(6));
    }

    // ---------------------------------------------------------------------------------------------
    // US-15: pet name validation
    // ---------------------------------------------------------------------------------------------

    // US1: blank name on create

    @Test
    void shouldRejectEmptyPetNameOnPost() throws Exception {
        assertNameRejectedOnPost(postPetWithName(""), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectWhitespaceOnlyPetNameOnPost() throws Exception {
        assertNameRejectedOnPost(postPetWithName("   "), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectNullPetNameOnPost() throws Exception {
        assertNameRejectedOnPost(postPetWithName(null), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectMissingPetNameOnPost() throws Exception {
        assertNameRejectedOnPost(postPetWithoutName(), PET_NAME_BLANK_MESSAGE);
    }

    // US2: blank name on update. The controller can only change a stored pet by loading it with
    // findById and writing it with save; neither is called, so no stored field can change.

    @Test
    void shouldRejectEmptyPetNameOnUpdateWithoutLoadingOrSavingPet() throws Exception {
        assertNameRejectedOnPut(putPetWithName(""), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectWhitespaceOnlyPetNameOnUpdateWithoutLoadingOrSavingPet() throws Exception {
        assertNameRejectedOnPut(putPetWithName("   "), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectNullPetNameOnUpdate() throws Exception {
        assertNameRejectedOnPut(putPetWithName(null), PET_NAME_BLANK_MESSAGE);
    }

    // US3: names longer than 30 characters

    @Test
    void shouldRejectPetNameLongerThan30CharactersOnPost() throws Exception {
        assertNameRejectedOnPost(postPetWithName(NAME_31), PET_NAME_TOO_LONG_MESSAGE);
    }

    @Test
    void shouldRejectPetNameLongerThan30CharactersOnUpdateWithoutLoadingOrSavingPet() throws Exception {
        assertNameRejectedOnPut(putPetWithName(NAME_31), PET_NAME_TOO_LONG_MESSAGE);
    }

    @Test
    void shouldCreatePetWithExactly30CharacterName() throws Exception {
        assertPetCreatedWithExactName(NAME_30);
    }

    @Test
    void shouldReportBlankMessageForThirtyOneSpaces() throws Exception {
        assertNameRejectedOnPost(postPetWithName(" ".repeat(31)), PET_NAME_BLANK_MESSAGE);
    }

    @Test
    void shouldRejectNameWithTrailingSpacesTotalling31Characters() throws Exception {
        assertNameRejectedOnPost(postPetWithName("A".repeat(29) + "  "), PET_NAME_TOO_LONG_MESSAGE);
    }

    @Test
    void shouldAcceptNameWithTrailingSpacesTotalling30CharactersUnchanged() throws Exception {
        assertPetCreatedWithExactName("A".repeat(28) + "  ");
    }

    private void assertPetCreatedWithExactName(String name) throws Exception {
        Pet existingPet = setupPet();
        given(ownerRepository.findById(1)).willReturn(Optional.of(existingPet.getOwner()));
        given(petRepository.save(any(Pet.class))).willAnswer(invocation -> invocation.getArgument(0));

        postPetWithName(name)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value(name));

        ArgumentCaptor<Pet> saved = ArgumentCaptor.forClass(Pet.class);
        verify(petRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo(name);
    }

    private void assertNameRejectedOnPost(ResultActions result, String expectedMessage) throws Exception {
        assertNameProblem(result, expectedMessage);
        verify(ownerRepository, never()).findById(anyInt());
        verify(petRepository, never()).save(any());
    }

    private void assertNameRejectedOnPut(ResultActions result, String expectedMessage) throws Exception {
        assertNameProblem(result, expectedMessage);
        verify(petRepository, never()).findById(anyInt());
        verify(petRepository, never()).save(any());
    }

    private static void assertNameProblem(ResultActions result, String expectedMessage) throws Exception {
        result
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value(expectedMessage));
    }

    /** POSTs a pet for owner 1 with the given name; {@code null} sends {@code "name": null}. */
    private ResultActions postPetWithName(String name) throws Exception {
        return mvc.perform(post("/owners/1/pets")
            .contentType(MediaType.APPLICATION_JSON)
            .content(petJson(name, true)));
    }

    /** POSTs a pet for owner 1 whose body has no {@code name} field at all. */
    private ResultActions postPetWithoutName() throws Exception {
        return mvc.perform(post("/owners/1/pets")
            .contentType(MediaType.APPLICATION_JSON)
            .content(petJson(null, false)));
    }

    /** PUTs pet 1 with the given name; {@code null} sends {@code "name": null}. */
    private ResultActions putPetWithName(String name) throws Exception {
        return mvc.perform(put("/owners/1/pets/1")
            .contentType(MediaType.APPLICATION_JSON)
            .content(petJson(name, true)));
    }

    /**
     * Builds a request body with {@code typeId} 1 and a past birth date. The test names contain
     * only letters and spaces, so no JSON escaping is needed.
     */
    private static String petJson(String name, boolean includeName) {
        String nameField = !includeName ? "" : (name == null ? "\"name\": null, " : "\"name\": \"" + name + "\", ");
        return "{" + nameField + "\"typeId\": 1, \"birthDate\": \"2020-01-01\"}";
    }

    private Pet setupPet() {
        Owner owner = new Owner();
        owner.setFirstName("George");
        owner.setLastName("Bush");

        Pet pet = new Pet();

        pet.setName("Basil");
        pet.setId(2);

        PetType petType = new PetType();
        petType.setId(6);
        pet.setType(petType);

        owner.addPet(pet);
        return pet;
    }
}
