<div align="center">

# 🛍️ Seller — Nay Lãi Bao Nhiêu

**Ứng dụng Android quản lý cửa hàng, kho hàng hóa, doanh thu và tiền lãi theo ngày hoàn toàn offline.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-JVM%2011-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![MinSDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-0288D1?style=for-the-badge)
![TargetSDK](https://img.shields.io/badge/Target%20SDK-37-EC458E?style=for-the-badge)
![Offline](https://img.shields.io/badge/Database-Room%20SQLite%20(Offline)-15803D?style=for-the-badge)

</div>

---

## 📖 Giới thiệu

**Seller (Nay Lãi Bao Nhiêu)** giúp chủ shop, người bán hàng nhỏ lẻ hoặc người quản lý nhiều gian hàng theo dõi nhanh **vốn nhập**, **tồn kho**, **doanh thu** và **tiền lãi thực tế** theo từng ngày. Toàn bộ dữ liệu và hình ảnh sản phẩm được lưu trữ cục bộ trên thiết bị, hoạt động hoàn toàn **offline**, không cần Internet và không phụ thuộc máy chủ bên ngoài.

---

## ✨ Tính năng nổi bật

### 1. 🏪 Quản lý nhiều phiếu / cửa hàng
- Tạo, chỉnh sửa tên/mô tả và xóa nhiều **phiếu quản lý** riêng biệt (theo từng cửa hàng, chi nhánh hoặc nhóm hàng).
- Mỗi thẻ phiếu hiển thị trực quan: số mặt hàng, tổng số lượng còn lại, số bảng ngày đã ghi nhận, cùng **Doanh thu** và **Lãi** tách riêng hai bên.
- Thanh tìm kiếm ẩn/hiện mượt mà ngay trên thanh công cụ.

### 2. 📅 Bảng bán hàng theo tháng & tự động chuyển ngày
- Hiển thị tổng **Doanh thu**, **Lãi** toàn phiếu và tóm tắt tồn kho hiện tại.
- Lưới lịch theo từng tháng với thống kê tổng kết theo tháng và đánh dấu ngày hôm nay.
- **Bộ lọc theo tháng/năm**: cho phép chọn nhanh bất kỳ tháng/năm nào qua hộp thoại hoặc xem lại tất cả các tháng.
- **Tự động chuyển bảng khi qua 00:00**: luôn tạo sẵn bảng cho ngày mới mà không làm lẫn giao dịch giữa các ngày.

### 3. 🧾 Chi tiết bán hàng theo ngày & gộp đơn thông minh
- Tự động **cộng dồn số lượng, doanh thu và tiền lãi** cho các giao dịch cùng mặt hàng trong ngày (hiển thị gọn theo từng mặt hàng, hỗ trợ nhiều mức giá bán khác nhau).
- Chạm vào một dòng để chỉnh sửa số lượng, đơn giá, đổi mặt hàng hoặc xóa dòng — **tự động bù trừ / hoàn trả tồn kho** chính xác trong 1 transaction.
- Thanh tổng kết cuối màn hình tự thích ứng:
  - **Ngày hôm nay**: hiển thị DT/Lãi kèm nút **Ghi bán hàng**.
  - **Các ngày đã qua**: ẩn nút ghi bán hàng và dàn ngang DT — Lãi sang hai bên với kích thước lớn dễ đọc.

### 4. ⚡ Hộp thoại ghi bán hàng nhiều mặt hàng
- Cho phép ghi nhận **1 hoặc nhiều mặt hàng** trong cùng một lần bán.
- Tích hợp **tìm kiếm mặt hàng** (hỗ trợ tiếng Việt có dấu và không dấu), hiển thị tồn kho, giá bán và trạng thái *Đang chọn / Đã thêm*.
- Kiểm tra tồn kho gộp nếu cùng mặt hàng xuất hiện ở nhiều dòng; tính sẵn **tổng doanh thu & tổng lãi** của cả đơn ngay trước khi lưu.

### 5. 📦 Quản lý kho hàng hóa & ảnh sản phẩm
- Thẻ thống kê 3 chỉ số đầu màn hình: **Tổng nhập** (tổng giá trị vốn đã nhập = `số lượng nhập × giá gốc`), **Tổng doanh thu** và **Tổng lãi**, kèm dòng hiển thị riêng tổng số **Mặt hàng** và số lượng **Còn lại**.
- Thêm / sửa / xóa mặt hàng với tên, số lượng, giá gốc, giá bán (tự tính lãi dự kiến/sp) và nút **+ Nhập kho** nhanh.
- Hỗ trợ chụp ảnh bằng **Camera** hoặc chọn ảnh từ máy (tự xoay EXIF và nén tối ưu lưu nội bộ).
- Chạm vào **ảnh mặt hàng** để mở trình xem ảnh toàn màn hình hỗ trợ **phóng to/thu nhỏ 2 ngón tay (1x–4x), chạm đúp để zoom nhanh và kéo di chuyển**; chạm vào thẻ mặt hàng để mở menu thao tác.
- Tìm kiếm nhanh theo tên hàng từ icon kính lúp trên toolbar.

### 6. 💾 Sao lưu, chuyển dữ liệu & Cài đặt
- **Xuất / Nhập dữ liệu (`.json`)**: đóng gói toàn bộ phiếu, hàng hóa, **ảnh sản phẩm (Base64)**, tồn kho, bảng ngày và lịch sử bán hàng để lưu trữ hoặc gửi qua Zalo / Gmail / Drive.
- Hỗ trợ 2 chế độ khi nhập dữ liệu từ máy khác: **Thay thế toàn bộ** hoặc **Gộp thêm vào máy**.
- **Đa ngôn ngữ**: chuyển đổi tức thì giữa **Tiếng Việt** và **English**.
- **Xóa toàn bộ dữ liệu**: dọn sạch database và toàn bộ ảnh/cache khi cần thiết lập lại từ đầu.
- Hỗ trợ **Edge-to-Edge** và **Splash Screen API** cho chuyển cảnh khởi động mượt mà trên Android 12+.

---

## 🛠️ Công nghệ & Thư viện sử dụng

| Thành phần | Công nghệ / Thư viện |
| :--- | :--- |
| **Ngôn ngữ** | Kotlin (Java 11 bytecode target) |
| **Kiến trúc** | MVVM + Repository Pattern (`ViewModel`, `StateFlow`, `SharedFlow`) |
| **Giao diện** | XML Views, ViewBinding, Material Components 3 (`Material3`), `RecyclerView` (`ListAdapter` + `DiffUtil`) |
| **Cơ sở dữ liệu** | Room (`2.8.5`) + KSP (`2.3.15`) với Transaction đảm bảo tính nhất quán tồn kho |
| **Bất đồng bộ** | Kotlin Coroutines & Flow (`repeatOnLifecycle`) |
| **Sao lưu JSON** | Gson (`2.15.0`) + `ActivityResultContracts` + `FileProvider` |
| **Khởi động & UI** | `androidx.core:core-splashscreen` (`1.2.0`), `enableEdgeToEdge()`, `WindowInsetsCompat` |
| **Kiểm thử** | JUnit 4 (`testDebugUnitTest`), Espresso |

---

## 🗄️ Cấu trúc cơ sở dữ liệu (Room)

Database `nay_lai_bao_nhieu.db` gồm 4 bảng chính:

```
stores (1) ──────────< products (N)
   │                        │ (SET_NULL khi xóa SP)
   │                        ▼
   └──────< daily_sheets (1) ────< sale_entries (N)
```

- **`stores`**: Thông tin phiếu quản lý / cửa hàng (`id`, `name`, `description`, `createdAt`).
- **`products`**: Mặt hàng trong kho (`id`, `storeId`, `name`, `initialQuantity`, `remainingQuantity`, `costPrice`, `sellingPrice`, `imagePath`, `createdAt`).
- **`daily_sheets`**: Bảng bán hàng theo ngày (`id`, `storeId`, `dateKey` định dạng `yyyy-MM-dd`, `createdAt`).
- **`sale_entries`**: Chi tiết giao dịch bán hàng (`id`, `sheetId`, `storeId`, `productId`, `productName`, `quantity`, `costPrice`, `sellingPrice`, `revenue`, `profit`, `note`, `soldAt`).

---

## 📂 Cấu trúc thư mục dự án

```text
app/src/main/java/com/pro/naylaibaonhieu/
├── NayLaiApplication.kt            # Khởi tạo Database, Repositories & Locale
├── MainActivity.kt
├── splash/                         # Màn hình khởi động (SplashScreen API)
├── home/                           # Danh sách phiếu quản lý, tìm kiếm, CRUD phiếu
├── store_detail/                   # Chi tiết phiếu, lưới lịch tháng, lọc tháng/năm,
│                                   # chi tiết ngày & dialog ghi bán hàng
├── product/                        # Quản lý kho hàng hóa, nhập kho, tìm kiếm, ảnh SP
├── backup/                         # Xuất / nhập dữ liệu JSON (kèm ảnh) & chia sẻ file
├── settings/                       # Ngôn ngữ (VI/EN), sao lưu, xóa dữ liệu, thông tin app
├── common/                         # ViewModelFactory, CurrencyFormatter, DateUtils,
│                                   # EdgeToEdgeHelper, ImageStorageHelper, ZoomableImageView...
└── data/
    ├── database/                   # AppDatabase & các DAO (Store, Product, DailySheet, SaleEntry)
    ├── model/                      # Entity, UI summary models & BackupData models
    └── repository/                 # StoreRepository, ProductRepository, DailySheetRepository, BackupRepository
```

---

## 🚀 Hướng dẫn cài đặt & Build

### Yêu cầu môi trường
- **Android Studio**: bản hỗ trợ **AGP `9.5.3`** & **Android SDK 37** (`compileSdk = 37`, `minSdk = 26`).
- **JDK**: Java 11 trở lên.

### Các bước chạy dự án
1. **Clone repository:**
   ```bash
   git clone <repository-url>
   cd Seller
   ```
2. **Mở dự án trong Android Studio** và đợi Gradle đồng bộ xong, hoặc build trực tiếp bằng dòng lệnh:
   ```bash
   # Trên Windows (PowerShell / CMD)
   .\gradlew.bat assembleDebug

   # Trên macOS / Linux
   ./gradlew assembleDebug
   ```
3. **Chạy Unit Test:**
   ```bash
   .\gradlew.bat testDebugUnitTest
   ```
4. **Cài đặt APK Debug lên thiết bị / máy ảo:**
   ```bash
   .\gradlew.bat installDebug
   ```

---

## 📄 Ghi chú

- **Quyền sử dụng**: Chỉ yêu cầu quyền `CAMERA` (không bắt buộc phần cứng camera) khi người dùng chọn chụp ảnh sản phẩm.
- **Quyền riêng tư**: Toàn bộ dữ liệu và hình ảnh được lưu nội bộ trên thiết bị, không thu thập hay gửi dữ liệu ra bên ngoài.
