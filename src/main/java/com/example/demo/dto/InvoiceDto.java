package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
public class InvoiceDto {
    public Long id;
    public String invoiceNo;
    public LocalDate invoiceDate;

    public Long partyId;
    public String partyName;
    public String partyAddress;
    public String partyGst;

    public BigDecimal haltingCharges;
    public BigDecimal loadingCharges;
    public BigDecimal unloadingCharges;

    public BigDecimal totalAmount;
    public String amountInWords;
    public String remarks;

    public List<InvoiceItemDto> items;
}
