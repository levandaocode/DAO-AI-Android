# Build DAO AI APK bằng GitHub Actions

Project đã có workflow:

`.github/workflows/build-apk.yml`

Khi source được đưa lên GitHub:

1. Mở tab **Actions**.
2. Chọn **Build DAO AI APK**.
3. Chọn **Run workflow**.
4. Workflow sẽ dùng Java 17 + Gradle 8.9.
5. APK được build tại:
   `app/build/outputs/apk/debug/app-debug.apk`
6. GitHub sẽ đưa APK vào artifact:
   `DAO-AI-debug-apk`

Bản hiện tại là debug APK để cài thử.

Sau khi test ổn định, bước kế tiếp là thêm cấu hình release signing để tạo APK cập nhật ổn định bằng cùng một chữ ký.
