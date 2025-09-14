package com.example.demo.service;

import com.example.demo.dto.ClientDto;
import com.example.demo.dto.InvoiceDto;
import com.example.demo.dto.InvoiceItemDto;
import com.example.demo.repo.ClientRepository;
import com.example.demo.repo.InvoiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * InvoiceService
 * - Ensures party (client) exists (creates if necessary)
 * - Saves invoice header and items transactionally
 */
@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepo;
    private final ClientRepository clientRepo;

    public InvoiceService(InvoiceRepository invoiceRepo, ClientRepository clientRepo) {
        this.invoiceRepo = invoiceRepo;
        this.clientRepo = clientRepo;
    }

    /**
     * Save invoice header + items in a single transaction.
     * Behavior:
     *  - If dto.partyId provided, it must exist; otherwise it's nulled and snapshot used.
     *  - If dto.partyId not provided but partyName present, try to find-or-create client and set partyId.
     *  - Insert invoice header, then batch-insert items.
     *
     * Returns generated invoice id.
     */
    @Transactional
    public long saveInvoice(InvoiceDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invoice payload required");
        }
        if (dto.invoiceNo == null || dto.invoiceNo.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invoiceNo is required");
        }

        // 1) ensure party/client
        if (dto.partyId != null) {
            boolean exists = clientRepo.existsById(dto.partyId);
            if (!exists) {
                // partyId invalid → null it and rely on snapshot info (or we could reject)
                dto.partyId = null;
            }
        }

        if (dto.partyId == null && dto.partyName != null && !dto.partyName.isBlank()) {
            // create or find by name
            ClientDto c = new ClientDto();
            c.name = dto.partyName;
            c.address = dto.partyAddress;
            c.gstNumber = dto.partyGst;
            // clientRepo.saveIfNotExists should return an id (implement as per earlier snippet)
            long newId = clientRepo.saveIfNotExists(c);
            dto.partyId = newId;
        }

        // 2) save invoice header
        long invoiceId = invoiceRepo.insertInvoice(dto);
        if (invoiceId <= 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "failed to insert invoice");
        }

        // 3) save items (batch)
        List<InvoiceItemDto> items = dto.items;
        if (items != null && !items.isEmpty()) {
            invoiceRepo.insertItemsBatch(invoiceId, items);
        }

        return invoiceId;
    }
    public InvoiceDto getInvoiceById(long id) {
        return invoiceRepo.findByIdWithItems(id);
    }

    public List<InvoiceDto> searchInvoices(String invoiceNo, String lrNo) {
        return invoiceRepo.searchByInvoiceNoOrLr(invoiceNo, lrNo);
    }
}
