package com.domain.financial.paymentMethod.constants;

import com.domain.shared.BaseEntity;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "PAYMENT_METHOD_TYPE", schema = "FINANCIAL")
public class PaymentMethodType extends BaseEntity {
    @Column(name = "NAME", nullable = false, unique = true)
    public String name;

    protected PaymentMethodType() {}

    public enum Type {
        SINGLE,
        DEFERRED
    }

    public Type toType() {
        try {
            return Type.valueOf(this.name);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new DomainException(Message.format(Message.Type.NOT_FOUND, Message.Entity.PAYMENT_METHOD, Message.Property.TYPE, this.name));
        }
    }

    public static PaymentMethodType of(Type type) {
        return PaymentMethodType.<PaymentMethodType>find("name = ?1", type.name())
                .firstResultOptional()
                .orElseThrow(() -> new IllegalStateException(Message.format(Message.Type.NOT_FOUND, Message.Entity.PAYMENT_METHOD, Message.Property.TYPE, type.name())));
    }
}
