package com.domain.system.originPolicy;

import com.domain.shared.BaseEntity;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "ORIGIN_POLICY", schema = "SYSTEM")
public class OriginPolicy extends BaseEntity {
    @Column(name = "CODE", length = 100, nullable = false, unique = true)
    public String code;

    @Column(name = "GENERATES_FINANCIAL", nullable = false)
    public boolean generatesFinancial;

    @Column(name = "GENERATES_STOCK", nullable = false)
    public boolean generatesStock;

    public enum Code {
        SALE,
        PURCHASE_RECEIPT
    }

    protected OriginPolicy() {}

    public static OriginPolicy of(Code code) {
        if (code == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ORIGIN_POLICY));

        return OriginPolicy.<OriginPolicy>find("code = ?1", code.name())
                .firstResultOptional()
                .orElseThrow(() -> new IllegalStateException(
                        Message.format(Message.Type.NOT_FOUND, Message.Entity.ORIGIN_POLICY, code.name())
                ));
    }
}
