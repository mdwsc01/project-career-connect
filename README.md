# Career Connect

Ứng dụng kết nối sinh viên với nhà tuyển dụng. Sinh viên hoàn thiện và gửi duyệt hồ sơ. Đối tác tìm ứng viên công khai, lưu ứng viên và gửi yêu cầu phỏng vấn. Quản trị viên duyệt hồ sơ, chuyển lời mời và theo dõi số liệu.

## Yêu cầu cài đặt

- JDK 17 trở lên. Kiểm tra bằng `java -version`.
- MySQL 8 đang chạy. Mặc định ứng dụng kết nối `localhost:3306`.
- Kết nối mạng ở lần đầu để Maven Wrapper tải Maven và các thư viện cần thiết. Trình duyệt tải Bootstrap và Chart.js qua CDN.

## Chạy cục bộ

Mở terminal tại thư mục chứa `pom.xml`. Với cấu hình mặc định, app dùng profile `dev` và kết nối MySQL bằng tài khoản `root` không mật khẩu. Nếu cấu hình MySQL khác, đặt `DB_URL`, `DB_USERNAME` và `DB_PASSWORD` trong terminal hoặc cấu hình chạy của IDE. [`.env.example`](.env.example) là mẫu tên biến để đối chiếu. Khi chạy lệnh bên dưới, Spring Boot đọc các biến đã được đưa vào môi trường của tiến trình.

**Windows (PowerShell)**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS hoặc Linux**

```bash
./mvnw spring-boot:run
```

Mở [Career Connect trên máy cục bộ](http://localhost:8080). Với URL mặc định, MySQL Connector/J tạo schema `career_connect_db` nếu chưa có và tài khoản DB có quyền tạo schema. Flyway tạo bảng và nạp dữ liệu mẫu ở lần chạy đầu. Nếu tài khoản thiếu quyền tạo schema, tạo schema trước rồi cấp quyền cho tài khoản chạy app.

Để chạy test, trỏ `DB_URL` vào một schema MySQL kiểm thử rồi chạy `.\mvnw.cmd test` hoặc `./mvnw test`.

### Kiểm thử luồng tuyển dụng với Testcontainers

Khởi động Docker với Linux containers. Từ thư mục project, chạy:

```powershell
.\mvnw.cmd "-Dtest=RecruitmentFlowContainerTest" "-Dcareerconnect.testcontainers=true" test
```

Trên macOS/Linux, thay `.\mvnw.cmd` bằng `./mvnw`. Khi bật cờ, test khởi tạo MySQL 8.4 trong container, Flyway nạp schema và dữ liệu mẫu, rồi chạy luồng đăng ký → gửi duyệt → admin duyệt → đối tác tìm thấy. Lần đầu Docker cần tải image. Lệnh test mặc định giữ nguyên cách dùng MySQL cục bộ và bỏ qua ca Testcontainers. [Tài liệu Testcontainers MySQL](https://java.testcontainers.org/modules/databases/mysql/)

## Quy ước làm việc
- Nhánh: `feature/<mã-task>-<tên-ngắn>`, ví dụ `feature/t4e795e-khoi-tao-du-an`
- Commit: `<loại>: <MÃ-TASK> mô tả`, loại gồm feat, fix, docs, refactor, test, chore
  - Ví dụ: `feat: T4E795E khoi tao du an` (nên viết không dấu)
- Không push thẳng vào `main`; mọi thay đổi qua Pull Request
- PR cần ít nhất 1 người review (Approve) trước khi merge
- Thay đổi DB: tạo file migration mới `V<số>__mo_ta.sql`, không sửa file đã merge

## Tài liệu
- Kịch bản bảo vệ và dữ liệu mẫu: [Demo 15 phút](docs/demo-15-phut.md)
- Thiết kế CSDL và ERD: [docs/database-design.md](docs/database-design.md)
- User story: [docs/user-stories.md](docs/user-stories.md)
- Wireframe: [docs/wireframes.md](docs/wireframes.md)
- Kiểm thử bảo mật: [docs/security.md](docs/security.md)

## Chạy bằng Docker Compose

Mở Docker Engine ở chế độ Linux containers. Trong thư mục project, chạy:

```powershell
docker compose up --build -d
```

Sau khi app khởi động, mở [Career Connect](http://localhost:8080). MySQL chạy trong mạng riêng của Compose và Flyway tự tạo bảng, nạp dữ liệu mẫu. Xem tiến trình bằng `docker compose logs -f app`. Nếu cổng 8080 đang được dùng, đặt `APP_PORT` trước khi chạy rồi mở app ở cổng mới.

Chạy `docker compose down` để dừng app và MySQL. Các volume giữ database và tệp tải lên giữa các lần chạy. Cấu hình mặc định dành cho demo cục bộ. Có thể đặt `COMPOSE_DB_PASSWORD` và `COMPOSE_DB_ROOT_PASSWORD` trước lần khởi tạo database đầu tiên.

## CI trên GitHub Actions

Workflow **Build and test** chạy khi mở hoặc cập nhật PR và khi có commit lên `main`. Workflow dùng MySQL riêng cho suite thông thường, bật ca Testcontainers và chạy thử Compose bằng cách kiểm tra trang đăng nhập. Xem kết quả trong tab **Actions** hoặc **Checks** của PR.

## Kiểm tra email bằng MailHog

Khi chạy bằng Compose, mở [hộp thư MailHog](http://localhost:8025). Nếu đang chạy app bằng Maven trên Windows, tải tệp phù hợp từ [MailHog Releases](https://github.com/mailhog/MailHog/releases) và chạy từ thư mục chứa tệp. Ví dụ cho Windows 64 bit:

```powershell
.\MailHog_windows_amd64.exe -smtp-bind-addr 127.0.0.1:1025 -api-bind-addr 127.0.0.1:8025 -ui-bind-addr 127.0.0.1:8025
```

App mặc định gửi SMTP tới `127.0.0.1:1025`. Có thể đặt `MAIL_HOST`, `MAIL_PORT` và `MAIL_FROM` trong môi trường chạy nếu cần.

- **OTP** — Mở **Quên mật khẩu**, nhập email tài khoản mẫu rồi xem mã trong MailHog. Mã có hiệu lực 10 phút.
- **Phỏng vấn** — Đối tác gửi yêu cầu để admin nhận email. Admin chuyển lời mời để sinh viên nhận email. Khi sinh viên phản hồi, đối tác đã gửi lời mời nhận email.

MailHog giữ thư cục bộ để kiểm thử. App gửi thư sau khi lưu thành công và không ghi OTP vào log.

## API tìm ứng viên cho đối tác

`GET /api/candidates` dùng các tham số của trang tìm kiếm, trả JSON và phân trang từ 1. Swagger UI ở `/api-docs/index.html`; đặc tả OpenAPI ở `/api-docs/openapi.yaml`.

Mỗi tiến trình app nhận một cặp tài khoản đối tác và mã băm khóa. API bị khóa khi chưa cấu hình. Tạo khóa riêng trong PowerShell trước khi chạy app:

```powershell
$apiKey = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
$sha256 = [System.Security.Cryptography.SHA256]::Create()
$digest = $sha256.ComputeHash([System.Text.Encoding]::UTF8.GetBytes($apiKey))
$env:CANDIDATE_API_KEY_SHA256 = ([System.BitConverter]::ToString($digest)).Replace('-', '').ToLowerInvariant()
$sha256.Dispose()
$env:CANDIDATE_API_PARTNER_EMAIL = 'doitac1@example.com'
.\mvnw.cmd spring-boot:run
```

Giữ khóa gốc và gửi qua header `X-API-Key`. Trên Swagger UI, nhập khóa vào **Authorize**. Tài khoản phải có vai trò đối tác và chưa bị khóa. Với môi trường ngoài máy cục bộ, dùng HTTPS.

## Tài khoản mẫu

Dữ liệu mẫu được Flyway tự tạo khi chạy ứng dụng lần đầu trên database trống (file `V2__seed_data.sql`). Tất cả là dữ liệu giả.
Mật khẩu chung cho mọi tài khoản: `Demo@1234`

| Vai trò | Email | Ghi chú |
| --- | --- | --- |
| ADMIN | admin@careerconnect.example.com | Trang chủ /admin |
| PARTNER | doitac1@example.com | Công ty TNHH Phần mềm Bình Minh (demo) |
| PARTNER | doitac2@example.com | Công ty CP Dữ liệu Sông Xanh (demo) |
| PARTNER | doitac3@example.com | Công ty TNHH Giải pháp Hải Đăng (demo) |
| STUDENT | sv01@example.com ... sv15@example.com | sv01–sv11: đã duyệt, công khai · sv12–sv14: chờ duyệt · sv15: nháp |
| STUDENT (bị khoá) | sv.bikhoa@example.com | Dùng để thử đăng nhập tài khoản bị khoá |

Để diễn tập lại từ trạng thái ban đầu, trỏ `DB_URL` vào một schema demo mới. Xem lệnh mẫu trong [kịch bản bảo vệ](docs/demo-15-phut.md).

## Ảnh giao diện

### Đăng ký sinh viên

![Form đăng ký sinh viên](docs/screenshots/register-1366.png)

### Hồ sơ của tôi

![Trang hồ sơ sinh viên với trạng thái và mức hoàn thiện](docs/screenshots/student-profile-1366.png)

### Đối tác tìm ứng viên

![Trang tìm ứng viên với các bộ lọc](docs/screenshots/candidate-search-1366.png)

### Thống kê quản trị

![Dashboard quản trị với bốn biểu đồ](docs/screenshots/admin-1366.png)

[Xem hồ sơ sinh viên ở 375 px](docs/screenshots/student-profile-375.png)
