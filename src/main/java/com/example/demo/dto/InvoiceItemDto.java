package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class InvoiceItemDto {
    public String lrNo;
    public LocalDate lrDate;

    public String fromLocation;
    public String toLocation;
    public String goodsDescription;

    public String packageType;
    public Integer packageCount;

    public String vehicleNumber;
    public String vehicleType;

    public BigDecimal amount;
}

