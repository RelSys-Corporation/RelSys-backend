package com.domain.financial.financialTitle.services;

import com.domain.financial.financialTitle.FinancialTitle;
import com.domain.financial.financialTitle.FinancialTitleBatch;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleOriginDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleResultDto;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class FinancialTitleService {
    public InternalFinancialTitleResultDto createFinancialTitle(
            List<InternalFinancialTitleDto> financialTitleDtos,
            InternalFinancialTitleOriginDto originDto
    ) {
        if (originDto == null || originDto.documentOrigin() == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.DOCUMENT_ORIGIN));

        DocumentOrigin documentOrigin = originDto.documentOrigin();
        List<FinancialTitle> titles = new ArrayList<>();
        FinancialTitleBatch batch = FinancialTitleBatch.create();

        for (InternalFinancialTitleDto dto : financialTitleDtos) {
            titles.add(
                    FinancialTitle.create(
                            dto.financialAccount(),
                            dto.financialTitleInstallment(),
                            batch,
                            documentOrigin,
                            dto.person(),
                            dto.financialTitleStatus(),
                            dto.value(),
                            dto.payedValue(),
                            dto.expirationDate(),
                            dto.fullPayDate()
                    ));
        }

        return new InternalFinancialTitleResultDto(titles, batch);
    }
}