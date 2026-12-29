package com.domain.crm.person.dtos;

import com.domain.crm.person.Person;
import com.domain.crm.person.subtype.LegalPerson;
import com.domain.crm.person.subtype.PhysicalPerson;

public record PersonOutputDto(
        Long id
) {
    public static PersonOutputDto from(Person entity) {
        return new PersonOutputDto(entity.id);
    }

    public static PersonOutputDto from(LegalPerson entity) {
        return new PersonOutputDto(entity.id);
    }

    public static PersonOutputDto from(PhysicalPerson entity) {
        return new PersonOutputDto(entity.id);
    }
}
