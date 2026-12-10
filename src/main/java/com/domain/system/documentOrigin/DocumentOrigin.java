package com.domain.system.documentOrigin;

import com.domain.shared.BaseEntityCompany;
import com.domain.system.message.Message;
import com.domain.system.originPolicy.OriginPolicy;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "DOCUMENT_ORIGIN", schema = "SYSTEM")
public class DocumentOrigin extends BaseEntityCompany {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORIGIN_POLICY_ID", nullable = false)
    public OriginPolicy originPolicy;

    protected DocumentOrigin() {}

    private DocumentOrigin(OriginPolicy originPolicy) {
        if (originPolicy == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ORIGIN_POLICY));

        this.originPolicy = originPolicy;
    }

    public static DocumentOrigin create(OriginPolicy originPolicy) {
        DocumentOrigin documentOrigin = new DocumentOrigin(originPolicy);
        documentOrigin.persist();

        return documentOrigin;
    }

    public static DocumentOrigin create(OriginPolicy.Code policyCode) {
        return create(OriginPolicy.of(policyCode));
    }
}
