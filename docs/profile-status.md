# Trạng thái hồ sơ sinh viên (task T4E7973)

## Các trạng thái

| Giá trị trong DB (`profiles.status`) | Hiển thị | Đối tác xem được? (`is_public`) |
| --- | --- | --- |
| `DRAFT` | Riêng tư | Không |
| `PENDING` | Chờ duyệt | Không |
| `APPROVED` | Công khai | Có |
| `REJECTED` | Bị từ chối | Không |

`is_public` luôn được cập nhật cùng `status` trong một câu UPDATE và chỉ bằng TRUE khi `APPROVED`.

## Chuyển trạng thái

```
Riêng tư --(SV gửi duyệt)--> Chờ duyệt --(Admin duyệt)----> Công khai
                                 |
                                 +------(Admin từ chối)--> Bị từ chối --(SV sửa, gửi lại)--> Chờ duyệt

Chờ duyệt / Công khai / Bị từ chối --(SV rút về)--> Riêng tư
```

| Từ \ Sang | Riêng tư | Chờ duyệt | Công khai | Bị từ chối |
| --- | --- | --- | --- | --- |
| Riêng tư | – | SV gửi duyệt | ✗ | ✗ |
| Chờ duyệt | SV rút về | – | Admin duyệt | Admin từ chối |
| Công khai | SV rút về | ✗ | – | ✗ |
| Bị từ chối | SV rút về | SV gửi lại | ✗ | – |

Ô ✗ là chuyển sai thứ tự và bị chặn (`ProfileStatus.canTransitionTo`). Phần admin duyệt hoặc từ chối làm ở task duyệt hồ sơ, dùng lại cùng bảng chuyển này.

## Điều kiện gửi duyệt
- Mức hoàn thiện từ **60%** (cách tính: `docs/profile-completeness.md`).
- Có ít nhất **3 kỹ năng**.

Server tự tính lại hai điều kiện từ DB mỗi lần gửi. Việc nút "Gửi duyệt" bị mờ trên giao diện chỉ để báo trước cho người dùng.

## Các quyết định
- **Hồ sơ đã công khai muốn gửi lại** thì phải rút về Riêng tư trước, không đi thẳng Công khai → Chờ duyệt. Luồng như vậy đơn giản và đúng thứ tự trong mô tả task.
- **Gửi lại sau khi bị từ chối** không bắt buộc phải sửa. Hệ thống không kiểm tra được sinh viên đã sửa đúng góp ý chưa. Admin sẽ xem lại khi duyệt.
- **Góp ý khi bị từ chối**: hiện nhận xét của lần từ chối gần nhất (bảng `profile_reviews`).
- **Chống bấm hai lần hoặc mở hai tab**: lệnh UPDATE có điều kiện `AND status = <trạng thái cũ>`. Nếu trạng thái đã đổi, lệnh cập nhật 0 dòng và người dùng được báo tải lại trang.
