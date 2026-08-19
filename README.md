# DAO AI Android v0.5

Đã thêm:
- Màn hình nhập địa chỉ backend ngay trong app.
- Lưu endpoint bằng SharedPreferences.
- Nút `Test` gọi `/health` để kiểm tra server.
- Chat dùng endpoint đã lưu, không cần sửa source.
- Giữ nguyên voice, TTS, lịch sử chat và animation.
- Không lưu API key trong APK.

Cách dùng:
1. Chạy backend DAO AI.
2. Có URL HTTPS của backend.
3. Trong app nhập:
   `https://ten-mien-cua-ban/api/chat`
4. Bấm `Lưu`.
5. Bấm `Test`.
6. Khi báo kết nối thành công, dùng chat/voice bình thường.

Bước tiếp theo:
- Build và ký APK khi có Android SDK/Gradle build chain.
- Sau đó test trên Android 10–16.
