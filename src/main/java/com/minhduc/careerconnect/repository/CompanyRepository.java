package com.minhduc.careerconnect.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.minhduc.careerconnect.dto.CompanyForm;

@Repository
public class CompanyRepository {

    public record PartnerCompany(long id, CompanyForm details, String logoFile) {
        public boolean hasLogo() {
            return logoFile != null && !logoFile.isBlank();
        }
    }

    private static final String FIND_PARTNER_COMPANY = """
            SELECT c.id, c.name, c.industry, c.size_range, c.address, c.website, c.description, c.logo_url
            FROM companies c JOIN users u ON u.company_id = c.id
            WHERE u.email = ? AND u.role = 'PARTNER'
            """;

    private final JdbcTemplate jdbcTemplate;

    public CompanyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Long> findIdByTaxCode(String taxCode) {
        List<Long> ids = jdbcTemplate.queryForList("SELECT id FROM companies WHERE tax_code = ?", Long.class, taxCode);
        return ids.stream().findFirst();
    }

    public Optional<PartnerCompany> findForPartner(String email) {
        return findForPartner(email, FIND_PARTNER_COMPANY);
    }

    public Optional<PartnerCompany> lockForPartner(String email) {
        return findForPartner(email, FIND_PARTNER_COMPANY + " FOR UPDATE");
    }

    private Optional<PartnerCompany> findForPartner(String email, String sql) {
        return jdbcTemplate.query(sql, (rs, row) -> new PartnerCompany(rs.getLong("id"),
                new CompanyForm(rs.getString("name"), rs.getString("industry"), rs.getString("size_range"),
                        rs.getString("address"), rs.getString("website"), rs.getString("description")),
                rs.getString("logo_url")), email).stream().findFirst();
    }

    public void updateDetails(long companyId, CompanyForm form, String logoFile) {
        jdbcTemplate.update("""
                        UPDATE companies SET name = ?, industry = ?, size_range = ?, address = ?, website = ?,
                                             description = ?, logo_url = ?
                        WHERE id = ?
                        """, form.name().strip(), optionalText(form.industry()), optionalText(form.sizeRange()),
                optionalText(form.address()), optionalText(form.website()), optionalText(form.description()),
                logoFile, companyId);
    }

    private static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /**
     * Thêm công ty, trả về id. taxCode có thể null.
     */
    public long insert(String name, String taxCode) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO companies (name, tax_code) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, taxCode);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
