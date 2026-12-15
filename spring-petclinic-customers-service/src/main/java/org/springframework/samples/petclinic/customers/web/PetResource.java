/*
 * Copyright 2002-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.customers.web;

import io.micrometer.core.annotation.Timed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.samples.petclinic.customers.model.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Maciej Szarlinski
 * @author Ramazan Sakin
 */
@RestController
@Timed("petclinic.pet")
class PetResource {

    private static final Logger log = LoggerFactory.getLogger(PetResource.class);

    static final String BIRTH_DATE_IN_FUTURE_MESSAGE = "Birth date cannot be in the future";

    private final PetRepository petRepository;
    private final OwnerRepository ownerRepository;

    PetResource(PetRepository petRepository, OwnerRepository ownerRepository) {
        this.petRepository = petRepository;
        this.ownerRepository = ownerRepository;
    }

    @GetMapping("/petTypes")
    public List<PetType> getPetTypes() {
        return petRepository.findPetTypes();
    }

    @PostMapping("/owners/{ownerId}/pets")
    @ResponseStatus(HttpStatus.CREATED)
    public Pet processCreationForm(
        @RequestBody @Valid PetRequest petRequest,
        @PathVariable("ownerId") @Min(1) int ownerId) {

        checkBirthDateNotInFuture(petRequest);

        Owner owner = ownerRepository.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Owner " + ownerId + " not found"));

        final Pet pet = new Pet();
        owner.addPet(pet);
        return save(pet, petRequest);
    }

    @PutMapping("/owners/*/pets/{petId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void processUpdateForm(@Valid @RequestBody PetRequest petRequest,
                                  @PathVariable("petId") @Min(1) int petId) {
        checkBirthDateNotInFuture(petRequest);
        Pet pet = findPetById(petId);
        save(pet, petRequest);
    }

    /**
     * Rejects a birth date later than today. Jackson parses the "yyyy-MM-dd" value at midnight UTC,
     * so the calendar date the caller sent is read back in UTC and compared with today's date in the
     * server's default time zone. A missing birth date is left as before.
     */
    private void checkBirthDateNotInFuture(PetRequest petRequest) {
        if (petRequest.birthDate() == null) {
            return;
        }
        LocalDate birthDate = petRequest.birthDate().toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        if (birthDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, BIRTH_DATE_IN_FUTURE_MESSAGE);
        }
    }

    /**
     * Renders only the future-birth-date rejection as a {@link ProblemDetail} so its message reaches the
     * caller. Any other {@link ResponseStatusException} is rethrown unchanged, which lets Spring continue
     * with its normal exception resolution as if this handler did not match.
     */
    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail handleFutureBirthDate(ResponseStatusException ex) {
        if (!isFutureBirthDateRejection(ex)) {
            throw ex;
        }
        return ex.getBody();
    }

    private static boolean isFutureBirthDateRejection(ResponseStatusException ex) {
        return ex.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()
            && BIRTH_DATE_IN_FUTURE_MESSAGE.equals(ex.getReason());
    }

    private Pet save(final Pet pet, final PetRequest petRequest) {

        pet.setName(petRequest.name());
        pet.setBirthDate(petRequest.birthDate());

        petRepository.findPetTypeById(petRequest.typeId())
            .ifPresent(pet::setType);

        log.info("Saving pet {}", pet);
        return petRepository.save(pet);
    }

    @GetMapping("owners/*/pets/{petId}")
    public PetDetails findPet(@PathVariable("petId") int petId) {
        Pet pet = findPetById(petId);
        return new PetDetails(pet);
    }


    private Pet findPetById(int petId) {
        return petRepository.findById(petId)
            .orElseThrow(() -> new ResourceNotFoundException("Pet " + petId + " not found"));
    }

}
