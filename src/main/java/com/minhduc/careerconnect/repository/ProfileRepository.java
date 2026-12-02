package com.minhduc.careerconnect.repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.minhduc.careerconnect.dto.ProfileStatus;

@Repository
public class ProfileRepository {

    /**
     * Thông tin hiển thị ở trang "Hồ sơ của tôi".
     */
    public record MyProfile(long userId, long profileId, String email, String fullName, LocalDate dateOfBirth,
                            String phone, String summary, String desiredPosition, String desiredWorkLocation,
                            String status, boolean isPublic, String slug, String avatarFile) {

        /**
         * Trạng thái dạng enum (task T4E7973).
         */
        public ProfileStatus statusEnum() {
            return ProfileStatus.from(status);
        }

        public boolean hasAvatar() {
            return avatarFile != null && !avatarFile.isBlank();
        }
    }

    private final JdbcTemplate jdbcTemplate;

    public ProfileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Tạo hồ sơ trống: trạng thái nháp, riêng tư (không công khai).
     */
    public void insertEmptyProfile(long userId, String slug) {
        jdbcTemplate.update(
                "INSERT INTO profiles (user_id, slug, status, is_public) VALUES (?, ?, 'DRAFT', FALSE)",
                userId, slug);
    }

    /**
     * Tìm hồ sơ theo email chủ hồ sơ (người đang đăng nhập).
     */
    public Optional<MyProfile> findByOwnerEmail(String email) {
        List<MyProfile> rows = jdbcTemplate.query(
                "SELECT u.id AS user_id, p.id AS profile_id, u.email, u.full_name, p.date_of_birth, p.phone, "
                        + "p.summary, p.desired_position, p.desired_work_location, p.status, p.is_public, p.slug, p.avatar_url "
                        + "FROM profiles p JOIN users u ON u.id = p.user_id WHERE u.email = ?",
                (rs, i) -> {
                    Date dob = rs.getDate("date_of_birth");
                    return new MyProfile(rs.getLong("user_id"), rs.getLong("profile_id"), rs.getString("email"),
                            rs.getString("full_name"), dob == null ? null : dob.toLocalDate(), rs.getString("phone"),
                            rs.getString("summary"), rs.getString("desired_position"),
                            rs.getString("desired_work_location"), rs.getString("status"),
                            rs.getBoolean("is_public"), rs.getString("slug"), rs.getString("avatar_url"));
                },
                email);
        return rows.stream().findFirst();
    }

    /**
     * Cập nhật thông tin cơ bản của hồ sơ.
     */
    public void updateBasicInfo(long profileId, LocalDate dateOfBirth, String phone, String summary,
                                String desiredPosition, String desiredWorkLocation) {
        jdbcTemplate.update(
                "UPDATE profiles SET date_of_birth = ?, phone = ?, summary = ?, desired_position = ?, "
                        + "desired_work_location = ? WHERE id = ?",
                dateOfBirth == null ? null : Date.valueOf(dateOfBirth), phone, summary, desiredPosition,
                desiredWorkLocation, profileId);
    }

    /**
     * Lưu tên file ảnh đại diện (null = xoá ảnh) - task T4E796E. Cột avatar_url chứa tên file đã lưu.
     */
    public void updateAvatar(long profileId, String avatarFile) {
        jdbcTemplate.update("UPDATE profiles SET avatar_url = ? WHERE id = ?", avatarFile, profileId);
    }

    /**
     * Tên file ảnh đại diện theo id hồ sơ (để phục vụ ảnh).
     */
    public Optional<String> findVisibleAvatarFile(long profileId, String viewerEmail, boolean admin, boolean partner) {
        List<String> rows = jdbcTemplate.queryForList("""
                SELECT p.avatar_url FROM profiles p JOIN users u ON u.id = p.user_id
                WHERE p.id = ? AND p.avatar_url IS NOT NULL
                  AND (? OR u.email = ? OR (? AND p.status = 'APPROVED' AND p.is_public = TRUE))
                """, String.class, profileId, admin, viewerEmail, partner);
        return rows.stream().findFirst();
    }

    /**
     * Đổi trạng thái hồ sơ - task T4E7973.
     * Chỉ cập nhật khi trạng thái hiện tại đúng là {@code from} (chống bấm 2 lần / 2 tab cùng lúc).
     * is_public luôn đi theo trạng thái: chỉ APPROVED mới công khai.
     *
     * @return số dòng được cập nhật: 1 = thành công, 0 = trạng thái đã bị đổi trước đó
     */
    public int updateStatus(long profileId, ProfileStatus from, ProfileStatus to) {
        return jdbcTemplate.update("UPDATE profiles SET status = ?, is_public = ? WHERE id = ? AND status = ?",
                to.name(), to.isPublic(), profileId, from.name());
    }

    /**
     * Họ tên nằm ở bảng users.
     */
    public void updateOwnerFullName(long userId, String fullName) {
        jdbcTemplate.update("UPDATE users SET full_name = ? WHERE id = ?", fullName, userId);
    }
}
