<p align="center">
  <img src="assets/brand/png/dinemap-logo-color.png" width="128" height="128" alt="Biểu tượng dải phim DinemaP">
</p>

<h1 align="center">DinemaP</h1>

<p align="center">
  <strong>Chọn ghế và xem góc nhìn trong phòng chiếu 3D</strong><br>
  Ứng dụng Android mô phỏng đặt ghế tại DinemaP Landmark 81.
</p>

<p align="center">
  <a href="#bắt-đầu-nhanh"><img src="https://img.shields.io/badge/Android-13%2B-187451?labelColor=151D2A" height="23" alt="Android 13 trở lên"></a>
  <a href="app/build.gradle.kts"><img src="https://img.shields.io/badge/Java-11-875000?labelColor=151D2A" height="23" alt="Mã nguồn Java 11"></a>
  <a href="#cách-hoạt-động"><img src="https://img.shields.io/badge/Canvas-3D-674681?labelColor=151D2A" height="23" alt="Kết xuất 3D trên Android Canvas"></a>
  <a href="#bắt-đầu-nhanh"><img src="https://img.shields.io/badge/SDK-37-245D87?labelColor=151D2A" height="23" alt="Biên dịch với Android SDK 37"></a>
</p>

<p align="center">
  <a href="docs/dinemap-demo.mp4">Demo</a> ·
  <a href="#bắt-đầu-nhanh">Bắt&nbsp;đầu</a> ·
  <a href="#trải-nghiệm">Trải&nbsp;nghiệm</a> ·
  <a href="#kiểm-thử">Kiểm&nbsp;thử</a>
</p>

<p align="center">
  <img src="docs/readme/dinemap-cover.webp" width="900" alt="Phòng A tại Landmark 81 có 160 vị trí đặt ghế thuộc ba loại. Ba màn hình minh họa toàn cảnh, chọn ghế đôi và góc nhìn từ ghế.">
</p>

## Giới thiệu

DinemaP đưa toàn bộ quá trình chọn chỗ vào một phòng chiếu 3D. Bạn có thể chuyển từ sơ đồ toàn cảnh đến một cụm ghế, rồi xem màn chiếu từ đúng vị trí mình vừa chọn.

- **Khám phá phòng chiếu.** Phóng to, kéo sơ đồ và chọn giữa các khu Thường, VIP và Đôi.
- **So sánh chỗ ngồi.** Lọc theo loại hoặc trạng thái, xem góc nhìn từ ghế và tính tổng tiền trong bảng lựa chọn.
- **Thử đặt ghế.** Xác nhận lượt đặt với dữ liệu ghế, giá vé và trạng thái mô phỏng.

## Bắt đầu nhanh

Cần **Android SDK 37** để biên dịch, **JDK 25** cho Gradle và thiết bị hoặc máy ảo chạy **Android 13 (API 33)** trở lên.

1. Mở thư mục dự án trong Android Studio và đồng bộ Gradle.
2. Chọn máy ảo hoặc thiết bị Android, rồi chạy cấu hình **app**.

Để tạo APK từ dòng lệnh, chạy lệnh sau ở thư mục gốc.

```sh
./gradlew :app:assembleDebug
```

APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`.

## Trải nghiệm

1. Chạm một cụm trên sơ đồ để camera xoay và căn giữa cụm ghế. Dùng hai ngón để phóng to và kéo để di chuyển sơ đồ.
2. Chọn ghế còn trống. **Một ghế** giữ lựa chọn mới nhất, còn **Nhiều ghế** cho phép giữ lựa chọn từ nhiều khu. Mỗi cặp ghế đôi là một lựa chọn cho hai người. Cả hai nửa hiện cùng mã ghế hoặc cùng ký hiệu trạng thái.
3. Bấm biểu tượng con mắt để nhìn từ ghế đã chọn. Vuốt để nhìn quanh và bấm **Nhìn màn chiếu** để quay về hướng ban đầu.
4. Mở bảng lựa chọn để xem tổng tiền, định vị hoặc bỏ ghế. Bấm **Xác nhận** rồi **Xong** để kết thúc lượt đặt mô phỏng.

**Lọc** thu hẹp kết quả theo loại ghế, trạng thái hoặc kết hợp cả hai. **Đặt lại** đưa sơ đồ về khung mặc định của khu hoặc toàn cảnh. Cả hai thao tác giữ các ghế đã chọn.

| Loại ghế | Số người | Giá mô phỏng |
| --- | :---: | ---: |
| Thường | 1 | 80.000 ₫ |
| VIP | 1 | 110.000 ₫ |
| Đôi | 2 | 180.000 ₫ |

**Ký hiệu trên sơ đồ** · ● Còn trống · ✓ Đang chọn · – Đã đặt · × Bị khóa

Ứng dụng tạo sẵn **160 vị trí đặt ghế** với mã và trạng thái cố định. Khi hoàn tất lượt đặt, ứng dụng xóa lựa chọn, trở về toàn cảnh và dùng lại dữ liệu mô phỏng ban đầu.

## Cách hoạt động

```mermaid
flowchart LR
    UI[MainActivity] --> State[CinemaState]
    UI --> View[SeatMapView]
    View --> Scene[CinemaScene]
    State --> Scene
    Models[CinemaModels] --> Scene
    Camera[PerspectiveCamera] --> Scene
    Scene --> Canvas[Android Canvas]
```

| Thành phần | Vai trò |
| --- | --- |
| [Auditorium](app/src/main/java/com/example/dinemap/Auditorium.java) và [CinemaState](app/src/main/java/com/example/dinemap/CinemaState.java) | Sinh khu, ghế, giá và trạng thái mô phỏng. Quản lý bộ lọc, lựa chọn và góc nhìn hiện tại. |
| [CinemaModels](app/src/main/java/com/example/dinemap/CinemaModels.java) | Dựng màn chiếu cong, sàn bậc, lối đi và các mẫu ghế từ lưới đa giác. |
| [PerspectiveCamera](app/src/main/java/com/example/dinemap/PerspectiveCamera.java) và [MapViewport](app/src/main/java/com/example/dinemap/MapViewport.java) | Chiếu phối cảnh, giới hạn pan và zoom. |
| [CinemaScene](app/src/main/java/com/example/dinemap/CinemaScene.java) và [SeatMapView](app/src/main/java/com/example/dinemap/SeatMapView.java) | Vẽ phòng bằng Android Canvas, nhận diện ghế được chạm và cung cấp các nút ảo cho trình đọc màn hình. |
| [MainActivity](app/src/main/java/com/example/dinemap/MainActivity.java) | Kết nối sơ đồ với bộ lọc và bảng lựa chọn. Khôi phục khu, ghế và trạng thái giao diện khi Android tạo lại Activity. |

<details>
<summary>Phép chiếu, nhận diện thao tác chạm và hiệu năng</summary>

Sơ đồ chiếu các điểm 3D lên mặt phẳng, rồi áp dụng tỷ lệ và độ dịch chuyển của khung nhìn.

```text
perspective = distance / (distance - depth)
projectedX = centerX + lateral * perspective
projectedY = centerY + vertical * perspective
viewX = projectedX * scale + left
viewY = projectedY * scale + top
```

Khi chạm, ứng dụng đổi tọa độ màn hình về tọa độ đã chiếu, rồi kiểm tra các mặt của ghế từ gần đến xa. Khi phóng to, camera chiếu lại điểm trên bề mặt dưới tâm cử chỉ để giữ điểm đó trong giới hạn khung nhìn. Mức phóng tối đa bằng **12×** tỷ lệ vừa toàn cảnh.

Ở góc nhìn từ ghế, camera đặt tại độ cao mắt và hướng về tâm màn chiếu. Vuốt ngang xoay hướng nhìn. Vuốt dọc dịch cửa sổ chiếu theo chiều cao. Tỷ lệ phối cảnh tại mỗi đỉnh được tính bằng `focal / depth`.

Ứng dụng dùng một Custom View và tái sử dụng `Paint`, `Path`, shader cùng bộ đệm tam giác. Các đỉnh đã chiếu được dùng lại khi góc camera giữ nguyên. Ở góc nhìn từ ghế, camera bỏ qua các ghế nằm hoàn toàn ngoài khung trước khi chiếu.

</details>

## Kiểm thử

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

| Bộ kiểm thử | Phạm vi |
| --- | --- |
| [Unit test](app/src/test/java/com/example/dinemap) | Sinh ghế và khu, chuyển đổi tọa độ, giới hạn pan và zoom, lọc và chọn ghế. |
| [Android test](app/src/androidTest/java/com/example/dinemap) | Chạm, kéo, phóng to hai ngón, xem từ ghế, xác nhận mô phỏng và khôi phục trạng thái sau khi xoay màn hình. Chạy trên Pixel 7 Pro giả lập Android 13. |

Lệnh kiểm thử Android cần máy ảo hoặc thiết bị đang kết nối.

## Tài liệu và demo

| Tài nguyên | Nội dung |
| --- | --- |
| [Bộ nhận diện DinemaP](assets/brand/README.md) | Logo, bảng màu và bảng thiết kế các màn hình. |
| [Video demo](docs/dinemap-demo.mp4) | Xem cách dùng sơ đồ 3D, lọc và chọn ghế, mở bảng lựa chọn và nhìn màn chiếu từ chỗ ngồi. |

## Nhật ký sử dụng AI Agent

<details>
<summary>OpenAI Codex · công việc và cách xác minh</summary>

| Công việc | Kiểm tra và phát hiện |
| --- | --- |
| Dựng giao diện phòng chiếu, ghế và chú thích. | Build phần giao diện và kiểm tra bố cục ở cả màn hình dọc lẫn ngang. |
| Hoàn thiện lọc, hoạt ảnh camera, bảng lựa chọn, nút ảo và khôi phục trạng thái. | Kiểm tra bộ lọc rỗng, ghế đã chọn nằm ngoài bộ lọc và thao tác trên bảng sau khi xoay màn hình. |
| Viết kiểm thử luồng chọn ghế và quay demo. | Phát hiện hai lần chạm nhanh vào ghế cạnh nhau bị nhận thành chạm đúp. Tắt nhận diện chạm đúp trên sơ đồ và chạy lại luồng chọn ghế. |
| Dựng phối cảnh và góc nhìn cận cảnh. | Sàn từng che màn chiếu do thứ tự độ sâu. Tách các lớp để vẽ cảnh và đối chiếu ảnh trên máy ảo. |
| Hoàn thiện luồng chọn cụm và nút xem góc nhìn. | Nút trên Canvas từng trùng vị trí ghế ở màn hình ngang. Chuyển nút lên thanh điều khiển rồi kiểm tra lại luồng vào và ra. |
| Căn giữa cụm ghế, chỉnh hình khối, ánh sáng và thao tác nhìn quanh. | So sánh vị trí cụm ghế và hướng nhìn sau khi kéo hai hướng hoặc bấm **Nhìn màn chiếu**. |
| Chỉnh chiều vuốt ngang, thêm chế độ một hoặc nhiều ghế và gom chú thích. | Kiểm tra cách thay lựa chọn và lưu chế độ khi Android tạo lại Activity. |
| Chỉnh chiều vuốt dọc và dựng sàn bậc liền trong góc nhìn từ ghế. | Đo hướng dịch của màn chiếu quanh ghế J03 và so sánh kích thước ghế ở hai giới hạn camera. |
| Rút gọn thanh công cụ, cập nhật dấu ghế đôi và thêm xác nhận đặt ghế mô phỏng. | Đối chiếu màn hình ngang, thử xác nhận ở cả ba góc nhìn, khôi phục thông báo và chọn lại ghế. |
| Đưa thông tin phòng và chế độ lên góc sơ đồ, đồng bộ tên khu cho trình đọc màn hình. | Kiểm tra bố cục ở toàn cảnh, sau khi phóng to và khi xem từ ghế. Đối chiếu mã và dấu trạng thái trên cả hai nửa ghế đôi. |

</details>
