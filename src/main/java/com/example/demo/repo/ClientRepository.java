package com.example.demo.repo;

import com.example.demo.dto.ClientDto;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.RowMapper;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * ClientRepository — CRUD + search for client/party table.
 * Uses a manual RowMapper so DTO public fields are filled correctly.
 */
@Repository
public class ClientRepository {

    private final JdbcTemplate jdbc;

    public ClientRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<ClientDto> CLIENT_ROW_MAPPER = new RowMapper<>() {
        @Override
        public ClientDto mapRow(ResultSet rs, int rowNum) throws SQLException {
            ClientDto c = new ClientDto();
            long id = rs.getLong("id");
            if (!rs.wasNull()) c.id = id;
            c.name = rs.getString("name");
            c.address = rs.getString("address");
            c.gstNumber = rs.getString("gst_number"); // DB column name
            c.phone = rs.getString("phone");
            c.email = rs.getString("email");
            return c;
        }
    };

    /** Check existence by id */
    public boolean existsById(long id) {
        Integer cnt = jdbc.queryForObject("SELECT COUNT(1) FROM client WHERE id = ?", new Object[]{id}, Integer.class);
        return cnt != null && cnt > 0;
    }

    /** Insert client and return generated id */
    public long save(ClientDto dto) {
        final String sql = "INSERT INTO client (name, address, gst_number, phone, email) VALUES (?, ?, ?, ?, ?)";
        GeneratedKeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.name);
            ps.setString(2, dto.address);
            ps.setString(3, dto.gstNumber);
            ps.setString(4, dto.phone);
            ps.setString(5, dto.email);
            return ps;
        }, kh);
        Number key = kh.getKey();
        return key != null ? key.longValue() : -1L;
    }

    /**
     * Save if not exists by exact name.
     * Returns existing id if found, otherwise inserts and returns new id.
     */
    public long saveIfNotExists(ClientDto dto) {
        List<ClientDto> found = findByName(dto.name);
        if (found != null && !found.isEmpty()) return found.get(0).id;
        return save(dto);
    }

    /** Exact-name lookup (name = ?) */
    public List<ClientDto> findByName(String name) {
        final String sql = "SELECT id, name, address, gst_number, phone, email FROM client WHERE name = ?";
        return jdbc.query(sql, new Object[]{name}, CLIENT_ROW_MAPPER);
    }

    /** Partial / case-insensitive search used for autocomplete (LIKE '%pattern%') */
    public List<ClientDto> searchByName(String pattern) {
        final String sql = "SELECT id, name, address, gst_number, phone, email FROM client WHERE LOWER(name) LIKE ?";
        String param = "%" + (pattern == null ? "" : pattern.toLowerCase()) + "%";
        return jdbc.query(sql, new Object[]{param}, CLIENT_ROW_MAPPER);
    }

    /** Find by id */
    public ClientDto findById(long id) {
        final String sql = "SELECT id, name, address, gst_number, phone, email FROM client WHERE id = ?";
        return jdbc.queryForObject(sql, new Object[]{id}, CLIENT_ROW_MAPPER);
    }
}
