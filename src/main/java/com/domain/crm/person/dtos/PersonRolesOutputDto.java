package com.domain.crm.person.dtos;

import com.domain.crm.person.Person;
import com.domain.crm.person.subtype.Client;
import com.domain.crm.person.subtype.Supplier;

public record PersonRolesOutputDto(
        Long personId,
        Long clientId,
        String clientStatus,
        Long supplierId,
        String supplierStatus
) {
    public static PersonRolesOutputDto from(Person person, Client client, Supplier supplier) {
        return new PersonRolesOutputDto(
                person.id,
                client != null ? client.id : null,
                client != null && client.personStatus != null ? client.personStatus.name : null,
                supplier != null ? supplier.id : null,
                supplier != null && supplier.personStatus != null ? supplier.personStatus.name : null
        );
    }
}
