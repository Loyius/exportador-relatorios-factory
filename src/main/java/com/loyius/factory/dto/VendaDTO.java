package com.loyius.factory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VendaDTO(
        String produto,
        int quantidade,
        BigDecimal valorUnitario,
        LocalDate dataVenda,
        String vendedor
) {
}
