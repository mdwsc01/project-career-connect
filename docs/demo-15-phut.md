# Kịch bản bảo vệ Career Connect trong 15 phút

## Chuẩn bị 

1. Khởi động MySQL. Mở terminal trong thư mục project và dùng schema demo mới để Flyway nạp đúng dữ liệu ban đầu.

   ```powershell
   $env:DB_URL = 'jdbc:mysql://localhost:3306/career_connect_demo?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&sslMode=DISABLED&serverTimezone=Asia/Ho_Chi_Minh'
   .\mvnw.cmd spring-boot:run
   ```

   Đặt `DB_USERNAME` và `DB_PASSWORD` nếu MySQL dùng thông tin khác mặc định. Để diễn tập lại, đổi tên schema trong URL, chẳng hạn `career_connect_demo_lan2`.
2. Mở [app cục bộ](http://localhost:8080) trong ba hồ sơ trình duyệt riêng để giữ đăng nhập cho sinh viên, đối tác và admin. Kiểm tra trang hồ sơ, trang tìm ứng viên và dashboard trước khi bắt đầu.
3. Chuẩn bị thời gian phỏng vấn là **ngày mai lúc 09:00 theo giờ Việt Nam**. Nếu cần dùng lại dữ liệu, kiểm tra trước ứng viên chưa có yêu cầu phỏng vấn đang xử lý từ công ty mẫu.

## Dữ liệu demo

Flyway nạp tài khoản, công ty, hồ sơ và kỹ năng từ [migration V2](../src/main/resources/db/migration/V2__seed_data.sql). Mật khẩu chung chỉ dành cho các tài khoản mẫu cục bộ là `Demo@1234`.

| Vai trò | Tài khoản | Dữ liệu dùng khi trình bày |
| --- | --- | --- |
| Sinh viên chính | `sv01@example.com` | Nguyễn Văn An, hồ sơ Công khai, vị trí Backend Developer, Java mức 4 và MySQL mức 3 |
| Hồ sơ dự phòng | `sv12@example.com` | Lý Thị Mai, hồ sơ Chờ duyệt, dùng để minh họa từ chối có lý do |
| Đối tác | `doitac1@example.com` | Công ty Bình Minh, dùng để tìm và lưu ứng viên, gửi yêu cầu phỏng vấn |
| Quản trị viên | `admin@careerconnect.example.com` | Duyệt hồ sơ, chuyển yêu cầu phỏng vấn, xem dashboard |

| Trường | Giá trị có thể dán khi demo |
| --- | --- |
| Nơi làm việc mong muốn | Hà Nội |
| Từ khóa tìm ứng viên | Backend Developer |
| Bộ lọc kỹ năng | Java từ mức 4, MySQL từ mức 3 |
| Ghi chú lưu ứng viên | Có kỹ năng Java và MySQL phù hợp vị trí thực tập. |
| Vị trí phỏng vấn | Thực tập Backend Developer |
| Hình thức và ghi chú | Trực tuyến. Trao đổi về dự án Java và lịch thực tập. |
| Lý do từ chối hồ sơ dự phòng | Bổ sung vai trò của bạn trong dự án. |

## Trình bày trực tiếp

| Thời gian | Người thao tác và màn hình | Thao tác và kết quả cần chỉ ra |
| --- | --- | --- |
| 00:00–01:00 | Người trình bày, trang chủ | Giới thiệu hành trình từ hồ sơ sinh viên đến lịch phỏng vấn và ba vai trò tham gia. |
| 01:00–04:00 | Sinh viên, `/me/profile` | Với `sv01`, bấm **Rút về Riêng tư** và xác nhận. Sửa nơi làm việc mong muốn thành **Hà Nội**. Giới thiệu phần trăm hoàn thiện và các kỹ năng, rồi bấm **Gửi duyệt** để chuyển sang **Chờ duyệt**. |
| 04:00–06:00 | Admin, `/admin/reviews`, sau đó sinh viên | Mở hàng chờ, chọn **Nguyễn Văn An** và bấm **Duyệt và công khai**. Quay lại phiên sinh viên, tải lại trang, mở thông báo và kiểm tra trạng thái **Công khai**. |
| 06:00–09:00 | Đối tác, `/partner/candidates` | Lọc theo **Backend Developer**, **Hà Nội**, **Java ≥ 4** và **MySQL ≥ 3**. Bấm tên Nguyễn Văn An để mở chi tiết và chỉ ra email, số điện thoại được ẩn. Lưu ứng viên kèm ghi chú rồi gửi yêu cầu phỏng vấn theo dữ liệu mẫu. |
| 09:00–12:30 | Admin → sinh viên → đối tác | Admin mở thông báo yêu cầu mới, tìm yêu cầu **Thực tập Backend Developer** của Nguyễn Văn An và bấm **Chuyển cho sinh viên**. Sinh viên tải lại, mở thông báo lời mời rồi **Chấp nhận lịch phỏng vấn**. Đối tác tải lại, bấm thông báo phản hồi và kiểm tra **Lịch đã chốt**. |
| 12:30–14:00 | Admin, `/admin` | Chỉ bốn biểu đồ. Mở **Xem số liệu** ở biểu đồ phỏng vấn và chỉ trạng thái **Đã chấp nhận**. Giải thích các số đếm được tổng hợp ở MySQL. |
| 14:00–15:00 | Người trình bày | Tóm tắt luồng và mở kết quả Maven đã chạy trước buổi bảo vệ. Dành thời gian còn lại cho câu hỏi. |

## Phương án dự phòng

- **Lọc không thấy Nguyễn Văn An** — kiểm tra hồ sơ đã **Công khai** và trường **Nơi làm việc mong muốn** là Hà Nội. Nếu cần tiếp tục nhanh, bỏ lọc nơi làm việc và tìm **Nguyễn Văn An**.
- **Cần minh họa hồ sơ bị từ chối** — dùng `sv12@example.com` ở hàng chờ. Nhập lý do mẫu rồi mở **Hồ sơ của tôi** bằng tài khoản đó để xem góp ý.
- **Giao diện tải chậm hoặc mất mạng** — mở ảnh giao diện đã lưu trong [README](../README.md#ảnh-giao-diện). Nếu ứng dụng vẫn chạy nhưng Chart.js chưa tải, mở bảng **Xem số liệu** trên dashboard.
