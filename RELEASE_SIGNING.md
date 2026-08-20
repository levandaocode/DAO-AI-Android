# DAO AI release signing

Bản release dùng một chữ ký cố định với alias:

`dao_ai_release`

Không commit file `DAO_AI_RELEASE.p12` vào GitHub.

Trong repository GitHub, tạo 3 Secrets:

- `DAO_AI_KEYSTORE_B64`
- `DAO_AI_KEYSTORE_PASSWORD`
- `DAO_AI_KEY_PASSWORD`

Workflow:
`.github/workflows/build-release-apk.yml`

Sau khi Secrets đã được thêm:

1. Vào **Actions**.
2. Chọn **Build DAO AI Release APK**.
3. Chọn **Run workflow**.
4. Tải artifact `DAO-AI-release-apk`.

APK đầu ra:
`app/build/outputs/apk/release/app-release.apk`

Miễn là giữ nguyên file keystore này và mật khẩu của nó, các bản DAO AI sau có thể dùng cùng chữ ký để cập nhật đè lên bản trước, với điều kiện giữ nguyên `applicationId` là `com.dao.ai`.
