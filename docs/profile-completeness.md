# Cách tính mức hoàn thiện hồ sơ

> Task: **T4E7972** · Code: `service/ProfileCompletenessCalculator.java` · Test: `ProfileCompletenessCalculatorTest`

Mức hoàn thiện (%) là **tổng trọng số của các phần đã hoàn thành**. Mỗi phần chỉ có hai trạng thái: đạt (cộng đủ trọng số) hoặc chưa đạt (cộng 0), không tính một phần.

```
% hoàn thiện = Σ trọng số của các phần đạt điều kiện   (tổng tối đa = 100)
```

## Bảng trọng số

| Phần | Trọng số | Điều kiện đạt | Bấm vào để bổ sung |
| --- | --- | --- | --- |
| Ảnh đại diện | 10 | Đã tải ảnh | `/me/avatar` |
| Vị trí và nơi làm việc mong muốn | 10 | Có **cả** vị trí mong muốn **và** nơi làm việc mong muốn | `/me/profile/edit` |
| Ngày sinh và số điện thoại | 10 | Có **cả** ngày sinh **và** số điện thoại | `/me/profile/edit` |
| Giới thiệu bản thân | 15 | Từ 50 ký tự trở lên (không tính khoảng trắng đầu/cuối) | `/me/profile/edit` |
| Học vấn | 15 | Ít nhất 1 mục | `/me/educations/new` |
| Kỹ năng | 20 | Ít nhất 3 kỹ năng | `/me/skills` |
| Dự án | 15 | Ít nhất 1 dự án | `/me/projects/new` |
| Chứng chỉ | 5 | Ít nhất 1 chứng chỉ | `/me/certificates/new` |
| **Tổng** | **100** | | |

## Lý do chọn trọng số

- **Kỹ năng (20)** cao nhất vì đối tác tìm ứng viên chủ yếu theo kỹ năng; dưới 3 kỹ năng thì hồ sơ khó xuất hiện trong kết quả tìm kiếm.
- **Giới thiệu, học vấn, dự án (15 mỗi phần)** là phần đối tác đọc để đánh giá năng lực thực tế.
- **Ảnh, mục tiêu nghề nghiệp, thông tin cá nhân (10 mỗi phần)** giúp hồ sơ đầy đủ, chuyên nghiệp.
- **Chứng chỉ (5)** thấp nhất vì nhiều sinh viên chưa có chứng chỉ; thiếu phần này hồ sơ vẫn đạt 95%.
- Phần ghép hai trường (VD: ngày sinh **và** số điện thoại) chỉ đạt khi đủ cả hai, để giữ quy tắc "đạt hoặc không" đơn giản, dễ hiểu.

## Ví dụ

| Hồ sơ | Các phần đạt | % |
| --- | --- | --- |
| Vừa đăng ký, chưa nhập gì | (không có) | 0% |
| Có ảnh, 1 học vấn, 3 kỹ năng | Ảnh 10 + Học vấn 15 + Kỹ năng 20 | 45% |
| Như trên nhưng chỉ 2 kỹ năng | Ảnh 10 + Học vấn 15 | 25% |
| Đủ mọi phần trừ chứng chỉ | 100 − 5 | 95% |
| Đủ mọi phần | tất cả | 100% |

## Hiển thị

- Trang **Hồ sơ của tôi** có thanh tiến độ: dưới 50% màu đỏ, 50–79% màu vàng, từ 80% màu xanh.
- Bên dưới liệt kê các phần còn thiếu kèm số % sẽ được cộng; bấm vào mở đúng trang/ô cần bổ sung.
- Mức hoàn thiện được tính từ dữ liệu trang hồ sơ đã tải, không phát sinh thêm truy vấn.

Khi đổi trọng số hoặc điều kiện, sửa đồng thời: hằng số trong `ProfileCompletenessCalculator`, bảng trên và test.
