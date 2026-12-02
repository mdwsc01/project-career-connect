# T4E7981 — Kiểm thử luồng xuyên suốt

## Chuẩn bị

1. Khởi động MySQL và chạy app với schema kiểm thử mới theo [hướng dẫn cài đặt](../../README.md#chạy-cục-bộ). Flyway sẽ nạp dữ liệu mẫu.
2. Dùng ba phiên trình duyệt riêng. Đăng nhập admin bằng `admin@careerconnect.example.com` và đối tác bằng `doitac1@example.com`. Mật khẩu tài khoản mẫu là `Demo@1234`.
3. Trong phiên sinh viên, đăng ký email mới theo mẫu `t4e7981-<mã-lượt>@example.com`, họ tên `Sinh viên E2E <mã-lượt>`. Thay mã lượt mỗi khi chạy lại để tìm đúng hồ sơ.

## Ca kiểm thử tay và kết quả

Thực hiện theo thứ tự. Mỗi bước dùng kết quả của bước trước.

| Mã | Vai trò và thao tác | Kết quả mong đợi | Kết quả ghi nhận |
| --- | --- | --- | --- |
| E2E-01 | Sinh viên mở **Đăng ký**, tạo tài khoản mới, đăng nhập và mở **Hồ sơ của tôi**. | Hồ sơ mới ở **Riêng tư**, mức hoàn thiện **0%**. | Đạt |
| E2E-02 | Sinh viên nhập vị trí `Backend E2E` và nơi làm việc mong muốn `Hà Nội`. Thêm học vấn tại `Trường Kiểm thử`, ngành `Công nghệ thông tin`, ngày bắt đầu `01/09/2024`. Thêm dự án `Dự án E2E`, vai trò `Backend`, công nghệ `Java, MySQL`, liên kết `https://github.com/example/demo`. Thêm Java mức 4, MySQL mức 3 và Git mức 3. | Hồ sơ đạt **60%**, đủ 3 kỹ năng và có nút **Gửi duyệt**. | Đạt |
| E2E-03 | Sinh viên bấm **Gửi duyệt**. Đối tác tìm theo họ tên mới đăng ký. | Hồ sơ ở **Chờ duyệt**, đối tác chưa tìm thấy. | Đạt |
| E2E-04 | Admin mở **Hàng chờ duyệt**, chọn hồ sơ theo email và bấm **Duyệt và công khai**. Sinh viên mở thông báo duyệt. | Thông báo dẫn về hồ sơ, trạng thái là **Công khai**. | Đạt |
| E2E-05 | Đối tác tìm theo họ tên, `Hà Nội`, Java từ mức 4 và MySQL từ mức 3. Bấm tên ứng viên. | Tìm thấy và mở được hồ sơ. Email đăng ký không xuất hiện trên trang chi tiết. | Đạt |
| E2E-06 | Đối tác bấm **Lưu ứng viên**, nhập `Có kỹ năng Java và MySQL phù hợp vị trí thực tập.` và mở **Ứng viên đã lưu**. | Có đúng một mục cho ứng viên, ghi chú khớp nội dung đã nhập. | Đạt |
| E2E-07 | Đối tác mở lại chi tiết, gửi yêu cầu cho vị trí `Thực tập Backend Developer`, hình thức **Trực tuyến**, giờ đề xuất ngày mai lúc **09:00 UTC+7**, ghi chú `Trao đổi về dự án Java và lịch thực tập.`. Sinh viên mở **Lời mời phỏng vấn**. | Đối tác thấy **Đã gửi**. Sinh viên chưa thấy lời mời. | Đạt |
| E2E-08 | Admin mở thông báo yêu cầu mới và bấm **Chuyển cho sinh viên**. Sinh viên mở thông báo lời mời. | Sinh viên mở được lời mời và có nút **Chấp nhận lịch phỏng vấn**. | Đạt |
| E2E-09 | Sinh viên chấp nhận. Đối tác mở thông báo phản hồi. | Đối tác được đưa đến yêu cầu với nhãn **Lịch đã chốt**. | Đạt |

## Nhật ký chạy

- Ngày chạy **02/12/2026**, giờ Việt Nam.
- Môi trường Edge headless, Spring Boot cục bộ ở cổng `18082`, schema MySQL riêng `career_connect_t4e7981_check`. Trình duyệt dùng bản sao cục bộ của Bootstrap và Chart.js trong lượt chạy.
- Thực hiện thao tác giao diện bằng Playwright với tài khoản sinh viên đăng ký mới và hai tài khoản mẫu. **9 đạt, 0 lỗi**.
- Không phát hiện lỗi sản phẩm trong phạm vi 9 ca nên không có issue cần tạo hoặc theo dõi.

Nếu lần chạy sau có lỗi, ghi issue với mã ca, môi trường, bước tái hiện, kết quả mong đợi, kết quả thực tế và ảnh hoặc log. Thêm liên kết issue vào nhật ký. Sau khi sửa, chạy lại ca lỗi và các bước phụ thuộc rồi ghi kết quả xác nhận trước khi đóng.
