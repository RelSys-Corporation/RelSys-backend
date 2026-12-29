package com.domain.crm.person.services;

import com.domain.crm.person.Person;
import com.domain.crm.person.dtos.PersonRolesOutputDto;
import com.domain.crm.person.subtype.Client;
import com.domain.crm.person.subtype.LegalPerson;
import com.domain.crm.person.subtype.PhysicalPerson;
import com.domain.crm.person.subtype.Supplier;
import com.domain.shared.valueObjects.cnpj.CNPJ;
import com.domain.shared.valueObjects.cpf.CPF;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PersonService {
    public Person createDigitalPerson(
            String name,
            String email
    ) {
        Person person = Person.create(
                name,
                email,
                "D"
        );

        // TODO Change to Database message
        if (person.id == null)
            throw new IllegalStateException("Não foi possível criar a pessoa digital.");

        return person;

    }

    public LegalPerson createLegalPerson(
            String name,
            String email,
            String cnpj
    ) {
        Person person = Person.create(
                name,
                email,
                "L"
        );

        LegalPerson legalPerson = LegalPerson.create(
                person,
                new CNPJ(cnpj)
        );

        // TODO Change to Database message
        if (legalPerson.id == null)
            throw new IllegalStateException("Não foi possível criar a pessoa juridica.");

        return legalPerson;
    }

    public PhysicalPerson createPhysicalPerson(
            String name,
            String email,
            String cpf
    ) {
        Person person = Person.create(
                name,
                email,
                "P"
        );

        PhysicalPerson physicalPerson = PhysicalPerson.create(
                person,
                new CPF(cpf)
        );

        // TODO Change to Database message
        if (physicalPerson.id == null)
            throw new IllegalStateException("Não foi possível criar a pessoa fisica.");

        return physicalPerson;
    }

    public PersonRolesOutputDto updateRoles(
            Long personId,
            Boolean isClient,
            Boolean isSupplier
    ) {
        if (isClient == null && isSupplier == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PERSON, Message.Property.DATA));

        Person person = Person.getByIdOrThrow(personId);

        Client client = Client.findByPerson(person).orElse(null);
        if (Boolean.TRUE.equals(isClient)) {
            if (client == null) {
                client = Client.create(person);
            } else {
                client.activate();
            }
        } else if (Boolean.FALSE.equals(isClient) && client != null) {
            client.deactivate();
        }

        Supplier supplier = Supplier.findByPerson(person).orElse(null);
        if (Boolean.TRUE.equals(isSupplier)) {
            if (supplier == null) {
                supplier = Supplier.create(person);
            } else {
                supplier.activate();
            }
        } else if (Boolean.FALSE.equals(isSupplier) && supplier != null) {
            supplier.deactivate();
        }

        return PersonRolesOutputDto.from(person, client, supplier);
    }
}