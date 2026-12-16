package com.domain.financial.cashMovement.services;

import com.domain.financial.cashMovement.CashMovement;
import com.domain.financial.cashProcess.CashProcess;
import com.domain.financial.treasuryAccount.TreasuryAccount;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;

@ApplicationScoped
public class CashMovementService {
    public CashMovement createCashMovement(
            CashProcess cashProcess,
            TreasuryAccount treasuryAccount,
            String fluxAcronym
    ) {
        return CashMovement.create(
                cashProcess,
                treasuryAccount,
                fluxAcronym,
                cashProcess.totalValue,
                LocalDateTime.now()
        );
    }
}
