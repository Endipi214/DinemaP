# DinemaP

DinemaP mô phỏng việc chọn ghế trong một phòng chiếu. Sơ đồ vẽ 160 ghế trên một Canvas, chia thành ba khối bởi hai lối đi. Phòng có 96 ghế thường, 48 ghế VIP và 16 ghế đôi. Mỗi ghế đôi là một mục chọn cho hai người. Dữ liệu và giá vé dùng để minh họa.

[Xem video demo](docs/dinemap-demo.mp4)

## Chạy ứng dụng

Mở thư mục dự án trong Android Studio, đồng bộ Gradle và chạy cấu hình `app` trên thiết bị hoặc máy ảo Android 13 trở lên. Dự án biên dịch với Android SDK 37 và dùng JDK 25 cho Gradle. Có thể build và kiểm thử từ dòng lệnh với Gradle Wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Lệnh thứ hai cần máy ảo hoặc thiết bị Android đang kết nối. APK debug nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

## Cách dùng

1. Kéo một ngón để di chuyển sơ đồ. Dùng hai ngón để thu phóng quanh tâm cử chỉ.
2. Chạm ghế còn trống để chọn hoặc bỏ chọn. Chú thích phía trên giải thích bốn trạng thái.
3. Mở bảng **Ghế đã chọn** để xem loại, giá và tổng tiền. Chạm vào một mã ghế để định vị hoặc chọn **Bỏ** để xóa ghế khỏi danh sách.
4. Dùng **Lọc** theo loại ghế hoặc tình trạng đặt. Ghế ngoài bộ lọc được làm mờ và được chú thích trong danh sách nếu đã chọn. **Xóa lọc** hiển thị lại toàn bộ ghế.
5. Nút **Đặt lại** đưa sơ đồ về toàn cảnh và giữ nguyên lựa chọn cùng bộ lọc.

## Mã nguồn và dữ liệu

| Thành phần | Trách nhiệm |
|---|---|
| `Auditorium` | Sinh dữ liệu giả lập có mã, loại, giá, trạng thái đặt và hình học của từng ghế. Cùng cách sinh dữ liệu cho kết quả ổn định mỗi lần mở app. |
| `CinemaState` | Quản lý tập ghế đang chọn theo thứ tự chọn và điều kiện lọc. Ghế đã đặt hoặc bị khóa giữ trạng thái gốc. |
| `MapViewport` | Chuyển đổi tọa độ, giới hạn pan và zoom, tính khung nhìn mặc định. |
| `SeatMapView` | Vẽ sơ đồ bằng Canvas, nhận cử chỉ và ánh xạ vị trí chạm về dữ liệu ghế. Ghế có nút ảo cho trình đọc màn hình. |
| `MainActivity` | Kết nối sơ đồ, hộp lọc và Bottom Sheet với cùng một `CinemaState`. Lưu chỉ số ghế, bộ lọc và trạng thái mở bảng vào `Bundle` để khôi phục khi Android tạo lại Activity. |

## Tọa độ và hit-testing

```text
viewX = worldX * scale + left
viewY = worldY * scale + top
worldX = (viewX - left) / scale
worldY = (viewY - top) / scale
```

Tọa độ sự kiện chạm được tính tương đối với View. Sơ đồ đổi điểm chạm sang tọa độ phòng, rồi kiểm tra các biên hình chữ nhật của từng ghế trong `Auditorium.hit()`. Khoảng cách giữa ghế và lối đi nằm ngoài các biên này. Khi zoom, ứng dụng lấy tọa độ phòng ở tâm cử chỉ cũ rồi điều chỉnh độ dịch chuyển để điểm đó bám theo tâm mới, trong giới hạn biên. Tỉ lệ tối đa là 4,5 lần góc nhìn mặc định.

## Hiệu năng và kiểm tra

Màn chiếu, lối đi và ghế được vẽ trên một Custom View. View tái sử dụng `Paint`, `Path`, shader và bộ dữ liệu hình học đã sinh. Bản đồ vẽ lại khi tương tác, trạng thái ghế hoặc kích thước thay đổi. Ở góc nhìn xa, sơ đồ chỉ vẽ các nhãn khu và hàng cần để định hướng.

Unit test bao phủ số lượng ghế, chuyển đổi tọa độ, chạm sát mép sau pan và zoom, cũng như trường hợp bộ lọc rỗng. Kiểm thử trên Pixel 7 Pro giả lập Android 13 gửi cử chỉ hai ngón, kéo và chạm thực, sau đó kiểm tra Bottom Sheet, bộ lọc, Reset View và trạng thái sau khi xoay.

## Nhật ký sử dụng AI Agent

| AI Agent | Nhiệm vụ và mã được chỉnh sửa | Lỗi hoặc giới hạn đã phát hiện và cách kiểm tra |
|---|---|---|
| OpenAI Codex | Đọc đề, đối chiếu video tham chiếu, lên kế hoạch và chỉnh giao diện phòng chiếu, ghế và chú thích. | Phiên bản đang làm dở gọi phương thức Reset View chưa có. Phần giao diện được build riêng trước khi bổ sung chức năng đó, sau đó mở thử giao diện ở cả hai hướng trên emulator. |
| OpenAI Codex | Hoàn thiện lọc, hoạt ảnh góc nhìn, Bottom Sheet, nút ảo cho ghế và khôi phục trạng thái. | Kiểm tra tổ hợp lọc không có kết quả và ghế đã chọn ngoài bộ lọc. Kiểm thử thao tác trên sơ đồ, hành động trong bảng và việc xoay sang ngang. |
| OpenAI Codex | Viết kiểm thử luồng chọn ghế, README và quay video trên emulator. | Kiểm thử phát hiện hai lần chạm nhanh vào ghế cạnh nhau có thể bị nhận là chạm đúp. Đã tắt bộ nhận diện chạm đúp của sơ đồ và chạy lại luồng chọn ghế. Kết quả kiểm thử trong repo dựa trên máy ảo Android. |
