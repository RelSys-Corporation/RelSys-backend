package com.domain.accounting.ledgerAccount;

import com.domain.shared.BaseEntityCompany;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.List;

@Entity
@Table(name = "LEDGER_ACCOUNT", schema = "ACCOUNTING")
public class LedgerAccount extends BaseEntityCompany {
    @Column(name = "NAME", nullable = false)
    public String name;

    @Column(name = "FLUX_ACRONYM", nullable = false)
    public String fluxAcronym;

    protected LedgerAccount() {}

    private LedgerAccount(
            String name,
            String fluxAcronym
    ) {
        if (name == null || name.isBlank())
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.LEDGER_ACCOUNT, Message.Property.NAME));

        if (fluxAcronym == null || fluxAcronym.isBlank() || !List.of("R", "P").contains(fluxAcronym))
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.LEDGER_ACCOUNT, Message.Property.TYPE));

        this.name = name;
        this.fluxAcronym = fluxAcronym;
    }

    public static LedgerAccount create(
            String name,
            String fluxAcronym
    ) {
        LedgerAccount ledgerAccount = new LedgerAccount(
                name,
                fluxAcronym
        );
        ledgerAccount.persist();

        return ledgerAccount;
    }
}
