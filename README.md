# KKPhim cho Android

Ứng dụng xem phim Android viết bằng **Kotlin + Jetpack Compose**, sử dụng dữ liệu từ
API KKPhim: <https://kkphim1.com/api-document> (base URL `https://phimapi.com/`).

> Dự án phục vụ mục đích học tập. Toàn bộ dữ liệu phim, hình ảnh và link stream thuộc
> về KKPhim và các đơn vị nắm bản quyền tương ứng.

## Tính năng

- **Điều hướng**: mọi trang (Trang chủ, Khám phá, Tìm kiếm, Chi tiết, Thư viện,
  Trình phát ở chế độ dọc) dùng chung header thương hiệu; bấm logo KKPhim ở bất kỳ
  trang nào cũng về trang chủ.
- **Trang chủ**: banner phim nổi bật tự chuyển trang, các hàng phim mới cập nhật,
  phim bộ, phim lẻ, hoạt hình, phim chiếu rạp và TV Shows.
- **Khám phá**: lọc theo loại phim, thể loại, quốc gia, năm phát hành; cuộn tải thêm.
- **Tìm kiếm**: tìm theo tên phim/tên gốc, debounce 450 ms, tải thêm theo trang.
- **Chi tiết phim**: ảnh nền, thông tin năm/chất lượng/ngôn ngữ, điểm IMDb/TMDB,
  nội dung rút gọn, đạo diễn/diễn viên, trailer, chọn server và tập phim.
- **Trình phát**: ExoPlayer + HLS, header thương hiệu ở chế độ dọc, dùng điều khiển
  gốc của Media3 (play/pause, fullscreen, prev/next), tự chuyển tập, chuyển tập bằng
  nút của trình phát khi phim có nhiều tập, chọn server/tập, giữ màn hình sáng, tạm
  dừng khi ứng dụng xuống nền. Toàn màn hình ngang sẽ ẩn thanh hệ thống và header.
- **Giao diện sáng/tối**: tự động theo cài đặt của hệ thống (cả màu giao diện lẫn
  icon thanh trạng thái), không cần chọn tay trong app.
- **Lọc quảng cáo**: tự động bỏ mọi segment quảng cáo dùng đường dẫn tuyệt đối
  (ví dụ `/v9/...`, `/v10/...` — không phụ thuộc số phiên bản).
  Với các segment có banner chữ, ứng dụng tải **bản gốc không chữ** ở cùng thư mục cha
  (bỏ thư mục `convertv7/`, `convertv8/`, `convertv9/`, `convertv10/`... — dò theo tên
  chứa `convert`, không hardcode `v9`) nên không còn chữ quảng cáo mà vẫn giữ nguyên
  nội dung, thời lượng phim; tự quay lại URL gốc nếu server không có bản sạch.
- **Dự phòng khi không có HLS**: nếu tập phim không có `link_m3u8`, ứng dụng hiển thị
  nút mở `link_embed` bằng trình duyệt.
- **Thư viện**: phim yêu thích và lịch sử xem, xem tiếp từ server/tập đã lưu.
- Dữ liệu yêu thích/lịch sử được lưu cục bộ bằng `SharedPreferences` + JSON (Gson),
  không cần Room/KSP.

## Công nghệ

| Thành phần | Thư viện |
|---|---|
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Kiến trúc | MVVM, StateFlow, ViewModel, Repository |
| Networking | Retrofit + Gson + OkHttp |
| Ảnh | Coil |
| Video | Media3 ExoPlayer + HLS + PlayerView |
| Theme | Material 3 sáng/tối theo hệ thống, edge-to-edge |

Thông số build:

- `applicationId`: `com.kkphim.app`
- `minSdk`: 26 (Android 8.0)
- `targetSdk` / `compileSdk`: 35
- JDK: 17
- Gradle: 8.11.1 · AGP: 8.7.3 · Kotlin: 2.0.21 · Compose BOM: 2024.12.01

## Yêu cầu

- Android Studio (khuyến nghị bản mới, hỗ trợ AGP 8.7) **hoặc** JDK 17 + Android SDK 35.
- Kết nối Internet khi chạy ứng dụng.

## Cách build

### 1. Bằng Android Studio

1. Mở Android Studio → **Open** → chọn thư mục `KKPhim`.
2. Chờ Gradle sync. Nếu Android Studio hỏi SDK 35, chọn cài đặt tự động.
3. Chọn cấu hình `app` và nhấn **Run**.

Nếu Gradle báo thiếu SDK, tạo file `local.properties` ở thư mục gốc:

```properties
sdk.dir=/duong/dan/den/Android/Sdk
```

### 2. Bằng dòng lệnh

```bash
cd KKPhim

# Linux / macOS
./gradlew assembleDebug

# Nếu file gradlew chưa có quyền thực thi (thường gặp trên bộ nhớ dùng chung)
sh gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

APK đầu ra:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Cài lên máy đang kết nối ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 3. Bằng GitHub Actions

Workflow có sẵn tại `.github/workflows/android.yml`. Sau khi đẩy mã nguồn lên GitHub:

1. Mở tab **Actions** → **Build debug APK** → **Run workflow** (hoặc push lên `main`/`master`).
2. Tải artifact `KKPhim-debug-apk` ở cuối trang kết quả workflow.

Workflow tự cài JDK 17, Android SDK 35 và chạy `assembleDebug`, không cần máy local
có Android SDK.

### Build bản release (tuỳ chọn)

Bản release bật R8/ProGuard và cần keystore để ký:

```bash
./gradlew assembleRelease
```

Cấu hình ký trong `app/build.gradle.kts` hoặc Android Studio → **Build > Generate
Signed Bundle / APK**.

## Cấu trúc dự án

```text
KKPhim/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/kkphim/app/
│   │   ├── MainActivity.kt, KKPhimApp.kt
│   │   ├── data/
│   │   │   ├── model/Models.kt          # Model API (list, detail, taxonomy...)
│   │   │   ├── remote/PhimApi.kt        # Retrofit endpoints
│   │   │   ├── remote/Network.kt        # OkHttp + Retrofit + media client
│   │   │   ├── remote/HlsAdFilter.kt    # Bỏ ads tuyệt đối + tải bản gốc sạch chữ convert*
│   │   │   ├── repo/MovieRepository.kt
│   │   │   ├── local/LocalStore.kt      # Yêu thích + lịch sử xem
│   │   │   └── AppContainer.kt
│   │   ├── ui/
│   │   │   ├── AppRoot.kt               # NavHost + bottom navigation
│   │   │   ├── home/, browse/, search/, detail/, player/, library/
│   │   │   ├── components/              # Top bar, card, loading/error/empty
│   │   │   └── theme/
│   │   └── util/                        # ImageUrl, stripHtml, extensions
│   └── res/
├── .github/workflows/android.yml
├── gradle/wrapper/
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── README.md
```

## API sử dụng

Base URL: `https://phimapi.com/`

| Chức năng | Endpoint |
|---|---|
| Phim mới cập nhật | `GET /v1/api/danh-sach?page=...` |
| Danh sách theo loại | `GET /v1/api/danh-sach/{phim-bo\|phim-le\|hoat-hinh\|tv-shows\|phim-chieu-rap}` |
| Chi tiết phim | `GET /v1/api/phim/{slug}` |
| Tìm kiếm | `GET /v1/api/tim-kiem?keyword=...&page=...&limit=24` |
| Thể loại | `GET /v1/api/the-loai` |
| Quốc gia | `GET /v1/api/quoc-gia` |
| Năm phát hành | `GET /nam-phat-hanh` |

Ứng dụng đọc `APP_DOMAIN_CDN_IMAGE` gián tiếp thông qua việc chuẩn hoá URL ảnh trong
`util/ImageUrl.kt`, hỗ trợ cả đường dẫn tuyệt đối và tương đối
(`uploads/...`, `upload/...`, tên file cũ).

## Ghi chú về phát video

- Link phát được lấy trực tiếp từ trường `link_m3u8` của từng tập tại thời điểm mở phim.
  Không hardcode domain stream vì API có thể đổi CDN.
- Nếu server/tập không có `link_m3u8`, ứng dụng dùng `link_embed` để mở trình duyệt.
- Một số nguồn có thể chặn hotlink/Referer hoặc đổi link; khi đó dùng nút
  **Mở bằng trình duyệt** hoặc chọn server khác.
- Manifest bật `usesCleartextTraffic` để hỗ trợ nguồn stream HTTP cũ.

## Xử lý sự cố

| Lỗi | Cách xử lý |
|---|---|
| `SDK location not found` | Tạo `local.properties` với `sdk.dir=...` hoặc mở bằng Android Studio |
| `gradlew: Permission denied` | Chạy `sh gradlew assembleDebug` hoặc `chmod +x gradlew` |
| Không tải được phim | Kiểm tra mạng; API có thể tạm thời không phản hồi |
| Video không phát | Chọn server khác, thử lại, hoặc mở bằng trình duyệt |
| Ảnh không hiển thị | Kiểm tra kết nối tới `phimimg.com` / `phimapi.com` |

## Miễn trừ trách nhiệm

Dự án chỉ dùng cho mục đích học tập, nghiên cứu Compose/Retrofit/Media3. Không phân
phối lại nội dung phim, không lưu trữ hay phát lại nội dung có bản quyền. Vui lòng tuân
thủ điều khoản của KKPhim và pháp luật về sở hữu trí tuệ.
