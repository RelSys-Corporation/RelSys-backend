package com.domain.crm.person.subtype;

import com.domain.crm.person.Person;
import com.domain.crm.person.constants.PersonStatus;
import com.domain.shared.BaseEntityCompany;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.util.Optional;

@Entity
@Table(name = "CLIENT", schema = "CRM")
public class Client extends BaseEntityCompany {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PERSON_ID", nullable = false)
    public Person person;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PERSON_STATUS_ID", nullable = false)
    public PersonStatus personStatus;

    protected Client() {}

    private Client(Person person, PersonStatus personStatus) {
        if (person == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PERSON));

        this.person = person;
        this.personStatus = personStatus;
    }

    public static Client create(Person person) {
        Client client = new Client(
                person,
                PersonStatus.of(PersonStatus.Type.ACTIVE)
        );
        client.persist();

        return client;
    }

    public void activate() {
        this.personStatus = PersonStatus.of(PersonStatus.Type.ACTIVE);
    }

    public void deactivate() {
        this.personStatus = PersonStatus.of(PersonStatus.Type.INACTIVE);
    }

    public static Optional<Client> findByPerson(Person person) {
        if (person == null)
            return Optional.empty();

        return Client.<Client>find("person = ?1", person).firstResultOptional();
    }

    public static Client getById(Long id) {
        if (id == null)
            return null;

        return Client.findById(id);
    }
}
