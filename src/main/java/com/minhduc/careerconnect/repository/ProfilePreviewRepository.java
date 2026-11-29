package com.minhduc.careerconnect.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.minhduc.careerconnect.entity.ProfileEntity;

/**
 * Nạp hồ sơ đầy đủ bằng JOIN FETCH (task T4E7971).
 *
 * Mỗi danh sách con được nạp bằng MỘT câu truy vấn có JOIN FETCH, chạy trong cùng một transaction:
 * Hibernate gộp kết quả vào cùng một đối tượng ProfileEntity. Tổng cộng luôn là 4 câu SQL,
 * dù hồ sơ có 1 hay 100 mục học vấn/dự án/kỹ năng -> không có N+1.
 *
 * Không fetch cả 4 danh sách trong một câu vì sẽ tạo tích Descartes
 * (VD: 3 học vấn x 6 kỹ năng x 2 dự án x 2 chứng chỉ = 72 dòng trùng lặp).
 */
public interface ProfilePreviewRepository extends JpaRepository<ProfileEntity, Long> {

    /** Câu 1: hồ sơ + chủ hồ sơ + kỹ năng + tên/nhóm từng kỹ năng. */
    @Query("select distinct p from ProfileEntity p "
            + "join fetch p.user "
            + "left join fetch p.skills ps "
            + "left join fetch ps.skill "
            + "where p.id = :id")
    Optional<ProfileEntity> findWithUserAndSkills(@Param("id") Long id);

    /** Câu 2: học vấn. */
    @Query("select distinct p from ProfileEntity p left join fetch p.educations where p.id = :id")
    Optional<ProfileEntity> findWithEducations(@Param("id") Long id);

    /** Câu 3: dự án. */
    @Query("select distinct p from ProfileEntity p left join fetch p.projects where p.id = :id")
    Optional<ProfileEntity> findWithProjects(@Param("id") Long id);

    /** Câu 4: chứng chỉ. */
    @Query("select distinct p from ProfileEntity p left join fetch p.certificates where p.id = :id")
    Optional<ProfileEntity> findWithCertificates(@Param("id") Long id);
}
