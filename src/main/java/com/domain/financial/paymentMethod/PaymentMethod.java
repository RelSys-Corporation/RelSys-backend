package com.domain.financial.paymentMethod;

import com.domain.financial.paymentMethod.constants.PaymentMethodType;
import com.domain.financial.treasuryAccount.TreasuryAccount;
import com.domain.shared.BaseEntityCompany;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.NotFoundException;
import jakarta.persistence.*;

@Entity
@Table(name = "PAYMENT_METHOD", schema = "FINANCIAL")
public class PaymentMethod extends BaseEntityCompany {
    @Column(name = "NAME", length = 50, nullable = false, unique = true)
    public String name;

    @Column(name = "ACRONYM", length = 2, nullable = false, unique = true)
    public String acronym;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PAYMENT_METHOD_TYPE_ID", nullable = false)
    public PaymentMethodType paymentMethodType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TREASURY_ACCOUNT_ID")
    public TreasuryAccount treasuryAccount;

    protected PaymentMethod() {};

    public static PaymentMethod getByIdOrThrow(Long id) {
        if (id == null)
            throw new IllegalArgumentException(Message.format(Message.Type.IDENTIFIER_ABSENT, Message.Entity.PAYMENT_METHOD));

        return PaymentMethod.<PaymentMethod>findByIdOptional(id)
                .orElseThrow(() -> new NotFoundException(Message.format(Message.Type.NOT_FOUND, Message.Entity.PAYMENT_METHOD, id)));
    }
}
