# Checklist rà soát bảo mật T4E797D

Các kiểm tra dùng MockMvc với bộ lọc Spring Security, controller, service, Thymeleaf và MySQL của ứng dụng. Dữ liệu tài khoản và hồ sơ là dữ liệu kiểm thử. Tệp dùng cho ca upload sai định dạng chỉ chứa văn bản vô hại.

| Mục kiểm tra | Cơ chế bảo vệ | Test trong `SecurityChecklistIntegrationTest` |
| --- | --- | --- |
| [x] Truy cập chéo theo ID | Dự án phải thuộc sinh viên đang đăng nhập. Ảnh hồ sơ riêng tư chỉ chủ hồ sơ và admin xem được. Đối tác xem ảnh khi hồ sơ được duyệt và công khai. | `studentCannotReadOrDeleteAnotherStudentsProject` kiểm tra trả 403 và giữ nguyên bản ghi. `privateAvatarIsVisibleToOwnerAndAdminOnly` kiểm tra quyền xem trước và sau khi rút công khai. |
| [x] Form thiếu CSRF token | Spring Security kiểm tra token trên POST. Form Thymeleaf dùng `th:action` để gửi token. | `ownerCannotDeleteWithoutCsrfToken` kiểm tra trả 403 và giữ nguyên dự án. |
| [x] Tệp sai định dạng | Kiểm tra dung lượng, phần mở rộng, MIME và chữ ký đầu tệp. Tệp lưu bằng tên ngẫu nhiên trong thư mục của loại tệp. | `harmlessTextWithPdfNameAndMimeFailsUploadValidation` kiểm tra form báo lỗi và không tạo chứng chỉ. |
| [x] Thông tin liên hệ | DTO chi tiết công khai không chứa email và số điện thoại của sinh viên. | `publicProfileOmitsStructuredContactFields` kiểm tra hồ sơ mở được và HTML không chứa hai giá trị liên hệ của dữ liệu kiểm thử. |
| [x] Hiển thị nội dung người dùng | Template dùng `th:text` cho nội dung văn bản. | `userMarkupAppearsAsTextInProfile` kiểm tra thẻ định dạng vô hại xuất hiện dưới dạng text đã escape. |

## Chạy lại

Khởi động MySQL và trỏ `DB_URL` tới schema kiểm thử.

```powershell
.\mvnw.cmd "-Dtest=SecurityChecklistIntegrationTest" test
```

Checklist xác minh các đường dẫn và dữ liệu đại diện nêu trong bảng. Kiểm tra chữ ký tệp xác nhận cấu trúc phần đầu tệp. Tính năng hiện chưa có bộ quét mã độc chuyên dụng. Kiểm tra thông tin liên hệ áp dụng cho hai trường có cấu trúc trong hồ sơ.
