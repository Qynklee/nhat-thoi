<div align="center">
<br />
<img src="docs/assets/logo.svg" alt="Logo Lịch Nhà Mình" width="128" />
</div>

<h1 align="center">Lịch Nhà Mình</h1>

<p align="center">Bản chỉnh sửa từ ứng dụng <a href="https://github.com/cuongnm71/nhat-thoi"><strong>Nhật Thời</strong></a> của <a href="https://github.com/cuongnm71">cuongnm71</a>, không phải bản chính thức của tác giả gốc.</p>

<br />

<div align="center">
  <img alt="API 26+" src="https://img.shields.io/badge/API%2026+-50f270?logo=android&logoColor=black&style=for-the-badge" />
  <a href="https://kotlinlang.org/">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white&style=for-the-badge" />
  </a>
  <img alt="Zero Dependencies" src="https://img.shields.io/badge/Zero%20Dependencies-0F172A?logo=gradle&logoColor=white&style=for-the-badge" />
  <a href="https://open-meteo.com/">
    <img alt="Open-Meteo" src="https://img.shields.io/badge/Open--Meteo-38BDF8?logo=icloud&logoColor=white&style=for-the-badge" />
  </a>
  <br />
  <a href="https://github.com/Qynklee/nhat-thoi/blob/main/LICENSE">
    <img src="https://img.shields.io/github/license/Qynklee/nhat-thoi?style=for-the-badge" alt="License Apache-2.0" />
  </a>
  <img src="https://img.shields.io/github/languages/code-size/Qynklee/nhat-thoi?style=for-the-badge" alt="Dung lượng mã nguồn" />
  <br /><br />
  <a href="https://github.com/Qynklee/nhat-thoi/releases">
    <img src="https://img.shields.io/github/v/release/Qynklee/nhat-thoi?color=4F46E5&include_prereleases&logo=github&style=for-the-badge" alt="Tải phiên bản mới nhất trên GitHub" />
  </a>
</div>

<h4 align="center">Lịch Nhà Mình là ứng dụng Lịch Vạn Niên, phong thủy, thời tiết (AQI) và Widget màn hình chính Liquid Glass mã nguồn mở dành cho Android — viết bằng Kotlin thuần, không phụ thuộc thư viện bên thứ ba, nhẹ và tối ưu hiệu năng.</h4>

<div align="center">

# ⬇️ Tải xuống

<a href="https://github.com/Qynklee/nhat-thoi/releases/latest">
<img src="https://user-images.githubusercontent.com/69304392/148696068-0cfea65d-b18f-4685-82b5-329a330b1c0d.png"
alt="Tải về từ GitHub" align="center" height="80" /></a>

<p>Tải trực tiếp tệp <code>.apk</code> mới nhất tại trang <a href="https://github.com/Qynklee/nhat-thoi/releases"><strong>GitHub Releases</strong></a>.<br />
Ứng dụng hỗ trợ tự động kiểm tra và cập nhật phiên bản mới trực tiếp từ GitHub Releases ngay bên trong app.</p>

</div>

<hr />

<div align="center">
  <img src="docs/screenshots/01-home.png" alt="Trang chủ - Lịch tháng Âm Dương" width="210" />
  <img src="docs/screenshots/02-convert.png" alt="Đổi ngày Âm Dương & Chi tiết ngày" width="210" />
  <img src="docs/screenshots/03-fengshui.png" alt="Phong thủy, Văn khấn & Sự kiện" width="210" />
  <img src="docs/screenshots/04-widget-studio.png" alt="Tùy chỉnh Widget Liquid Glass" width="210" />
</div>

# ✨ Tính năng

- 📅 **Lịch Âm Dương & Chi tiết ngày**
  - Lịch tháng trực quan kết hợp ngày Dương lịch và Âm lịch (tính chuẩn múi giờ Việt Nam `UTC+7`)
  - Phân tích chi tiết từng ngày: Can Chi (ngày, tháng, năm), Nạp Âm ngũ hành, 12 Trực, Nhị thập bát tú, Lục Diệu, tuổi xung
  - Xác định ngày Hoàng Đạo / Hắc Đạo, khung giờ Hoàng Đạo / Hắc Đạo và hướng xuất hành (Hỷ Thần, Tài Thần)
  - Chuyển nhanh về ngày hôm nay và mở chi tiết từng ngày chỉ với một chạm
- 🔄 **Chuyển đổi & Tra cứu ngày**
  - Quy đổi hai chiều giữa **Dương lịch** và **Âm lịch** (hỗ trợ đầy đủ tháng nhuận)
  - Xem trọn bộ thông tin phong thủy, Can Chi và giờ đẹp ngay sau khi quy đổi
- 🧭 **Phong thủy, Sự kiện & Văn khấn**
  - **Chọn ngày tốt**: Lọc ngày tốt trong tháng theo mục đích công việc và tuổi gia chủ
  - **Xem tuổi gia chủ**: Cung Phi, Bát Trạch (Đông / Tây tứ mệnh), hướng tốt xấu, Kim Lâu, Hoang Ốc, Tam Tai và áp dụng bảng màu ngũ hành bản mệnh trực tiếp sang Widget
  - **Xem tuổi hợp / xung**: So sánh độ hợp khắc giữa hai năm sinh
  - **24 Tiết khí**: Danh sách đầy đủ các tiết khí trong năm kèm ghi chú tham khảo
  - **Sự kiện & Nhắc nhở**: Quản lý ngày giỗ, sự kiện âm/dương lịch, thông báo nhắc lịch và tự khôi phục lịch nhắc sau khi khởi động lại máy
  - **Văn khấn**: Kho bài văn khấn thông dụng, tùy chỉnh cỡ chữ và hỗ trợ giữ sáng màn hình khi đọc
- 🌤️ **Thời tiết & Chất lượng không khí (AQI)**
  - Nhiệt độ hiện tại, độ ẩm, tốc độ gió và dự báo tuần (mưa, chỉ số UV)
  - Chỉ số chất lượng không khí (`US AQI`, `PM2.5`) cập nhật từ nguồn mở [Open-Meteo](https://open-meteo.com/)
  - Tự động định vị qua GPS hoặc cho phép nhập tọa độ thủ công
- 🧩 **Widget màn hình chính Liquid Glass**
  - Hỗ trợ 3 kích thước linh hoạt: `2x1`, `4x1`, `4x2` (đồng hồ, ngày dương/âm, thời tiết, AQI, dải lịch tuần)
  - Phong cách **Liquid Glass** trong suốt mặc định với khung xem trước trực tiếp và nút **+ Thêm widget** ghim nhanh ra màn hình chính
  - Tùy biến sâu màu sắc (bao gồm màu và độ đậm nền dải tuần), độ trong suốt, viền phản quang, độ bo góc, cỡ chữ, hiệu ứng thời tiết động, chu kỳ làm mới và chọn ứng dụng mở nhanh khi chạm từng vùng trên widget
- 💾 **Sao lưu & Khôi phục** *(mới so với bản gốc)*
  - Xuất sự kiện, cài đặt nhắc nhở, hồ sơ gia chủ và giao diện widget ra một tệp `.lnmbak` có mật khẩu (`AES-256-GCM`, khóa tạo bằng `PBKDF2`)
  - Gửi tệp qua bảng chia sẻ của Android (Drive, Telegram, email…) hoặc lưu thẳng vào máy; không cần đăng nhập
  - Nhập lại tệp sau khi cài lại app, chọn **Gộp** hoặc **Thay thế** dữ liệu đang có
- 🔁 **Tự động kiểm tra cập nhật**
  - Kiểm tra bản phát hành mới từ GitHub Releases chạy nền khi mở app, tải APK kèm thanh tiến trình và mở trình cài đặt hệ thống khi người dùng đồng ý

- <details><summary>🆓 Miễn phí, siêu nhẹ & Mã nguồn mở</summary>

  - Viết 100% bằng **Kotlin** trên Android Framework thuần (`dependencies` rỗng), không phụ thuộc thư viện bên thứ ba
  - Dung lượng gọn nhẹ, không quảng cáo, không theo dõi người dùng
  - Sử dụng nguồn dữ liệu thời tiết & AQI miễn phí, mở từ [Open-Meteo](https://open-meteo.com/)
  - Hỗ trợ từ Android 8.0 (`minSdk = 26`) đến `targetSdk = 36` (`compileSdk = 37`), tương thích **Adaptive Icon** và **Themed Icon (Android 13+)**
</details>

- <details><summary>🛡️ Quyền riêng tư & Quyền ứng dụng</summary>

  - Không thu thập hay gửi dữ liệu cá nhân về máy chủ riêng; toàn bộ sự kiện, hồ sơ tuổi và cài đặt widget lưu cục bộ trên thiết bị, chỉ rời máy khi bạn tự xuất tệp sao lưu (đã mã hóa, không gồm vị trí)
  - Danh sách quyền sử dụng đều phục vụ trực tiếp cho tính năng:
    - `INTERNET`: Tải dữ liệu thời tiết, AQI (Open-Meteo) và kiểm tra bản cập nhật từ GitHub Releases
    - `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`: Tự động cập nhật vị trí dự báo thời tiết (tùy chọn)
    - `POST_NOTIFICATIONS`: Hiển thị thông báo nhắc nhở sự kiện, ngày rằm / mùng 1
    - `RECEIVE_BOOT_COMPLETED`: Tự khôi phục lịch nhắc nhở và lịch làm mới widget sau khi khởi động lại thiết bị
    - `REQUEST_INSTALL_PACKAGES`: Mở trình cài đặt hệ thống khi người dùng chủ động chọn tải bản cập nhật APK
</details>

- <details><summary>🛠️ Tự biên dịch từ mã nguồn</summary>

  - **Yêu cầu**: Android Studio (khuyến nghị JDK `17`, Android SDK `37`, Build Tools `36.0.0`)
  - Clone mã nguồn và build bản Debug:

  ```bash
  git clone https://github.com/Qynklee/nhat-thoi.git
  cd nhat-thoi

  # Linux / macOS
  ./gradlew :app:assembleDebug

  # Windows
  gradlew.bat :app:assembleDebug
  ```

  - Cài đặt trực tiếp lên thiết bị hoặc máy ảo Android đang kết nối:

  ```bash
  ./gradlew :app:installDebug
  ```

  - Ký bản Release bằng khóa riêng: đặt khóa **ngoài** repo rồi thêm vào `local.properties` dòng `signing.properties=<đường dẫn>`. Tệp đó gồm `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Nếu thiếu, bản Release được ký bằng khóa debug và không cài đè lên bản đã phát hành được.
</details>

# 🔀 Khác gì so với bản gốc

Dựa trên Nhật Thời `v1.2.5`. Các thay đổi chính:

- Thêm sao lưu & khôi phục bằng tệp có mật khẩu
- Đổi tên, biểu tượng và `applicationId` (`vn.lichnhaminh.app`) nên cài song song được với bản gốc
- Kiểm tra bản cập nhật từ GitHub Releases của repo này
- Ký bản Release bằng khóa riêng

# 📜 Giấy phép

* [Apache License 2.0](/LICENSE)
* Giấy phép này không cấp quyền sử dụng nhãn hiệu, tên gọi hoặc biểu trưng (logo) của tác giả hay các cộng tác viên.
* Nghiêm cấm hành vi mạo danh nguồn gốc ứng dụng; mọi phiên bản chỉnh sửa cần được đánh dấu rõ ràng sự khác biệt so với bản gốc.

Mã nguồn gốc thuộc về tác giả [Nhật Thời](https://github.com/cuongnm71/nhat-thoi) và các cộng tác viên. Tác giả gốc yêu cầu, nếu bạn tạo bản nhánh (fork) và phát hành bản chỉnh sửa của riêng mình, vui lòng:

- Tôn trọng đầy đủ các điều khoản của [Apache License 2.0](/LICENSE)
- Tránh gây nhầm lẫn với ứng dụng **Nhật Thời**:
  - Đổi tên ứng dụng và nhãn widget trong [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml)
  - Thay đổi bộ biểu tượng ứng dụng trong [`app/src/main/res/drawable/ic_launcher_background.xml`](app/src/main/res/drawable/ic_launcher_background.xml), [`ic_launcher_foreground.xml`](app/src/main/res/drawable/ic_launcher_foreground.xml) và [`ic_launcher_monochrome.xml`](app/src/main/res/drawable/ic_launcher_monochrome.xml)
  - Tránh xung đột cài đặt song song: đổi `applicationId` trong [`app/build.gradle.kts`](app/build.gradle.kts)
