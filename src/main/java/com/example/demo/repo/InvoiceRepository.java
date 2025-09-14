package com.example.demo.repo;

import com.example.demo.dto.InvoiceDto;
import com.example.demo.dto.InvoiceItemDto;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * InvoiceRepository — low-level JDBC operations for invoice header + items.
 * - insertInvoice(...) returns generated invoice_id
 * - insertItemsBatch(...) inserts multiple invoice_item rows in one batch
 */
@Repository
public class InvoiceRepository {
    private final JdbcTemplate jdbc;

    public InvoiceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Insert invoice header and return generated id.
     * Matches the invoice table:
     * (invoice_no, invoice_date, party_id, party_name, party_address, party_gst,
     *  halting_charges, loading_charges, unloading_charges, total_amount, amount_in_words, remarks)
     */
    public long insertInvoice(InvoiceDto dto) {
        final String sql = "INSERT INTO invoice (" +
                "invoice_no, invoice_date, party_id, party_name, party_address, party_gst, " +
                "halting_charges, loading_charges, unloading_charges, total_amount, amount_in_words, remarks)" +
                " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        GeneratedKeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.invoiceNo);
            ps.setDate(2, dto.invoiceDate == null ? null : Date.valueOf(dto.invoiceDate));
            if (dto.partyId != null) ps.setLong(3, dto.partyId); else ps.setObject(3, null);
            ps.setString(4, dto.partyName);
            ps.setString(5, dto.partyAddress);
            ps.setString(6, dto.partyGst);
            // charges (use ZERO if null to avoid SQL null issues)
            ps.setBigDecimal(7, safe(dto.haltingCharges));
            ps.setBigDecimal(8, safe(dto.loadingCharges));
            ps.setBigDecimal(9, safe(dto.unloadingCharges));
            ps.setBigDecimal(10, safe(dto.totalAmount));
            ps.setString(11, dto.amountInWords);
            ps.setString(12, dto.remarks);
            return ps;
        }, kh);

        Number key = kh.getKey();
        return key != null ? key.longValue() : -1L;
    }

    /**
     * Batch-insert invoice items (one item row per LR/vehicle).
     * invoice_item fields:
     * (invoice_id, lr_no, lr_date, from_location, to_location, goods_description,
     *  package_type, package_count, vehicle_number, vehicle_type, amount)
     */
    public void insertItemsBatch(long invoiceId, List<InvoiceItemDto> items) {
        if (items == null || items.isEmpty()) return;

        final String sql = "INSERT INTO invoice_item (" +
                "invoice_id, lr_no, lr_date, from_location, to_location, goods_description, " +
                "package_type, package_count, vehicle_number, vehicle_type, amount) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?)";

        jdbc.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                InvoiceItemDto it = items.get(i);
                ps.setLong(1, invoiceId);
                ps.setString(2, it.lrNo);
                ps.setDate(3, it.lrDate == null ? null : Date.valueOf(it.lrDate));
                ps.setString(4, it.fromLocation);
                ps.setString(5, it.toLocation);
                ps.setString(6, it.goodsDescription);
                ps.setString(7, it.packageType);
                if (it.packageCount != null) ps.setInt(8, it.packageCount); else ps.setObject(8, null);
                ps.setString(9, it.vehicleNumber);
                ps.setString(10, it.vehicleType);
                ps.setBigDecimal(11, safe(it.amount));
            }

            @Override
            public int getBatchSize() {
                return items.size();
            }
        });
    }

    /**
     * Optional helper: fetch total of items for an invoice (useful for recalculation/validation)
     */
    public BigDecimal sumItemsAmount(long invoiceId) {
        BigDecimal total = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM invoice_item WHERE invoice_id = ?",
                new Object[]{invoiceId},
                BigDecimal.class
        );
        return total == null ? BigDecimal.ZERO : total;
    }

    // small helper to avoid setting null into DECIMAL params accidentally
    private BigDecimal safe(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
 // inside InvoiceRepository

    public InvoiceDto findByIdWithItems(long id) {
        // 1) fetch header
        InvoiceDto hdr = jdbc.queryForObject(
            "SELECT id, invoice_no, invoice_date, party_id, party_name, party_address, party_gst, halting_charges, loading_charges, unloading_charges, total_amount, amount_in_words, remarks FROM invoice WHERE id = ?",
            new Object[]{id},
            (rs, rn) -> {
                InvoiceDto d = new InvoiceDto();
                d.id = rs.getLong("id");
                d.invoiceNo = rs.getString("invoice_no");
                d.invoiceDate = rs.getDate("invoice_date") != null ? rs.getDate("invoice_date").toLocalDate() : null;
                d.partyId = rs.getLong("party_id"); if (rs.wasNull()) d.partyId = null;
                d.partyName = rs.getString("party_name");
                d.partyAddress = rs.getString("party_address");
                d.partyGst = rs.getString("party_gst");
                d.haltingCharges = rs.getBigDecimal("halting_charges");
                d.loadingCharges = rs.getBigDecimal("loading_charges");
                d.unloadingCharges = rs.getBigDecimal("unloading_charges");
                d.totalAmount = rs.getBigDecimal("total_amount");
                d.amountInWords = rs.getString("amount_in_words");
                d.remarks = rs.getString("remarks");
                return d;
            }
        );

        // 2) fetch items
        List<InvoiceItemDto> items = jdbc.query(
            "SELECT lr_no, lr_date, from_location, to_location, goods_description, package_type, package_count, vehicle_number, vehicle_type, amount FROM invoice_item WHERE invoice_id = ? ORDER BY id",
            new Object[]{id},
            (rs, rn) -> {
                InvoiceItemDto it = new InvoiceItemDto();
                it.lrNo = rs.getString("lr_no");
                it.lrDate = rs.getDate("lr_date") != null ? rs.getDate("lr_date").toLocalDate() : null;
                it.fromLocation = rs.getString("from_location");
                it.toLocation = rs.getString("to_location");
                it.goodsDescription = rs.getString("goods_description");
                it.packageType = rs.getString("package_type");
                it.packageCount = rs.getInt("package_count"); if (rs.wasNull()) it.packageCount = null;
                it.vehicleNumber = rs.getString("vehicle_number");
                it.vehicleType = rs.getString("vehicle_type");
                it.amount = rs.getBigDecimal("amount");
                return it;
            }
        );
        hdr.items = items;
        return hdr;
    }

    public List<InvoiceDto> searchByInvoiceNoOrLr(String invoiceNo, String lrNo) {
        // if invoiceNo passed -> search header invoice_no (exact or partial)
        if (invoiceNo != null && !invoiceNo.trim().isEmpty()) {
            String sql = "SELECT id, invoice_no, invoice_date, party_name, total_amount FROM invoice WHERE invoice_no LIKE ? ORDER BY created_at DESC LIMIT 50";
            String p = "%" + invoiceNo.trim() + "%";
            return jdbc.query(sql, new Object[]{p}, (rs, rn) -> {
                InvoiceDto d = new InvoiceDto();
                d.id = rs.getLong("id");
                d.invoiceNo = rs.getString("invoice_no");
                d.invoiceDate = rs.getDate("invoice_date") != null ? rs.getDate("invoice_date").toLocalDate() : null;
                d.partyName = rs.getString("party_name");
                d.totalAmount = rs.getBigDecimal("total_amount");
                return d;
            });
        }

        // if lrNo passed -> join invoice_item -> invoice
        if (lrNo != null && !lrNo.trim().isEmpty()) {
            String sql = "SELECT i.id, i.invoice_no, i.invoice_date, i.party_name, i.total_amount " +
                         "FROM invoice i JOIN invoice_item it ON i.id = it.invoice_id " +
                         "WHERE it.lr_no LIKE ? GROUP BY i.id ORDER BY i.created_at DESC LIMIT 50";
            String p = "%" + lrNo.trim() + "%";
            return jdbc.query(sql, new Object[]{p}, (rs, rn) -> {
                InvoiceDto d = new InvoiceDto();
                d.id = rs.getLong("id");
                d.invoiceNo = rs.getString("invoice_no");
                d.invoiceDate = rs.getDate("invoice_date") != null ? rs.getDate("invoice_date").toLocalDate() : null;
                d.partyName = rs.getString("party_name");
                d.totalAmount = rs.getBigDecimal("total_amount");
                return d;
            });
        }
        return List.of();
    }

}
