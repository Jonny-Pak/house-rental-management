# House Rental Management

Ứng dụng quản lý nhà cho thuê: backend Spring Boot theo mô hình Modular Monolith, frontend Flutter cho người dùng và Admin, PostgreSQL/PostGIS.

## Cấu trúc

- `backend/`: ứng dụng Java 21, cấu hình Maven và file khởi tạo `database.sql`.
- `frontend/`: ứng dụng Flutter và thư viện giao diện cục bộ `packages/kite_ui`.
- `docs/architecture.md`: quy ước tổ chức mã nguồn và ranh giới module.
- `docs/nearby-search-workflow.md`: tìm nhà quanh vị trí theo bán kính và khoảng cách.
- `docs/listing-workflow.md`: hướng dẫn đăng tin, Admin duyệt, bản đồ và quản lý tin.
- `docs/incidents-workflow.md`: người dùng gửi báo cáo sự cố, Admin xử lý và phản hồi.
- `docs/admin-contracts-workflow.md`: Admin tra cứu toàn bộ hợp đồng và xem chi tiết.
- `docs/admin-packages-workflow.md`: Admin quản lý gói và bảo toàn thông tin gói đã mua.
- `docs/admin-amenities-workflow.md`: Admin quản lý nội thất/tiện ích, kết nối với tin đăng và Excel.
- `docs/subscription-benefits-workflow.md`: áp dụng lượt đăng tin, nâng VIP và làm mới theo gói dịch vụ.
- `docs/vnpay-app-workflow.md`: thanh toán VNPAY, IPN, quay lại app và lịch sử giao dịch.
- `docs/admin-qr-login-workflow.md`: đăng nhập website Admin bằng QR, xác nhận qua app.
- `docs/ckeditor-content.md`: soạn thảo nội dung định dạng bằng CKEditor và cấu hình giấy phép.
- `docker-compose.yml`: môi trường cơ sở dữ liệu PostGIS cục bộ.

## Chạy cục bộ

Từ thư mục gốc, chạy `docker compose up -d` để khởi tạo cơ sở dữ liệu. Kiểm tra cấu hình backend trong `backend/src/main/resources/application.yml` và `application.properties` trước khi chạy.

Với database mới, import `backend/database.sql` một lần trước khi chạy backend. Phiên bản này dùng 23 bảng tiếng Việt không dấu. Database hiện có cần sao lưu rồi chạy script đổi tên (nếu còn tên tiếng Anh) và script rút gọn theo [backend/README.md](backend/README.md); không import lại file khởi tạo lên dữ liệu hiện có.

Backend:

```powershell
cd backend
mvn spring-boot:run
```

Frontend:

```powershell
cd frontend
flutter pub get
flutter run -t lib/main_user.dart
flutter run -d chrome -t lib/main_admin.dart --web-port=8081
```

Đăng nhập Admin bằng QR yêu cầu địa chỉ website khớp với `ADMIN_WEB_ORIGIN` của backend. Mặc định là `http://localhost:8081`. Nếu đổi cổng web, cập nhật biến này trước khi khởi động Spring Boot.

Bản debug dùng API `http://localhost:8080/api/v1` trên Chrome và desktop. Android Emulator dùng `http://10.0.2.2:8080/api/v1` để kết nối tới backend trên máy phát triển.

Khi demo trên điện thoại Android thật, kết nối điện thoại và máy chạy backend vào cùng mạng, rồi thay `<IP-máy-tính>` bằng địa chỉ IPv4 của máy:

```powershell
flutter run -t lib/main_user.dart "--dart-define=API_BASE_URL=http://<IP-máy-tính>:8080/api/v1"
```

Nếu cần cài APK demo, dùng `flutter build apk --debug` với cùng tham số `--dart-define`. Bản release mặc định dùng backend trên Render. Có thể đặt `API_BASE_URL` để dùng địa chỉ HTTPS khác khi phát hành.

Khi demo trên Android qua USB, chạy từ thư mục gốc:

```powershell
.\frontend\run-android-demo.ps1 -Build
```

Lệnh này chuyển tiếp cổng 8080 qua ADB và tạo tệp build tạm trong `frontend/.dart_tool/android-build-local`. Sau khi đã cài bản debug cấu hình API `http://127.0.0.1:8080/api/v1`, chạy lại lệnh bỏ `-Build` để mở ứng dụng đã cài. Nếu cắm nhiều thiết bị, thêm `-DeviceId` với ID lấy từ `adb devices`.

`lib/main.dart` tự phân chia theo nền tảng: website chỉ mở Admin, Android/iOS và Windows chỉ mở ứng dụng người dùng. Không còn màn hình chọn giao diện hoặc chuyển sang Admin trên app. Các entry point `main_user.dart` và `main_admin.dart` cũng tuân theo quy tắc này.

Endpoint `/api/v1/auth/test-payment` chỉ được đăng ký khi backend chạy với profile `dev`.

## Phân tích mã Flutter

```powershell
cd frontend
flutter analyze lib
```

Các chức năng chưa hoàn thành được đánh giá riêng với cấu trúc mã nguồn; xem tài liệu kiến trúc để biết các giới hạn còn lại.

- [Đăng nhập / đăng ký Google và cấu hình OAuth](docs/google-login-workflow.md)

- [Chatbot tìm nhà chạy nội bộ và hướng dẫn huấn luyện](docs/chatbot-workflow.md)
