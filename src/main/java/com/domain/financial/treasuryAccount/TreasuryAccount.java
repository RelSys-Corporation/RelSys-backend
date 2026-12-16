package com.domain.financial.treasuryAccount;

import com.domain.shared.BaseEntityCompany;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import com.infrastructure.exceptions.NotFoundException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "TREASURY_ACCOUNT", schema = "FINANCIAL")
public class TreasuryAccount extends BaseEntityCompany {
    @Column(name = "NAME", length = 200, nullable = false)
    public String name;

    @Column(name = "ACTIVE", nullable = false)
    public boolean active;

    protected TreasuryAccount() {}

    private TreasuryAccount(String name, boolean active) {
        if (name == null || name.isBlank())
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.TREASURY_ACCOUNT, Message.Property.NAME));

        this.name = name;
        this.active = active;
    }

    public static TreasuryAccount create(String name, boolean active) {
        TreasuryAccount treasuryAccount = new TreasuryAccount(name, active);
        treasuryAccount.persist();

        return treasuryAccount;
    }

    public static TreasuryAccount create(String name) {
        return create(name, true);
    }

    public static TreasuryAccount getByIdOrThrow(Long id) {
        if (id == null)
            throw new IllegalArgumentException(Message.format(Message.Type.IDENTIFIER_ABSENT, Message.Entity.TREASURY_ACCOUNT));

        return TreasuryAccount.<TreasuryAccount>findByIdOptional(id)
                .orElseThrow(() -> new NotFoundException(Message.format(Message.Type.NOT_FOUND, Message.Entity.TREASURY_ACCOUNT, id)));
    }
}
