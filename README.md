# NEXUS Launcher

\<p align="center">
&#x20; \<strong>A modern Android launcher with a customizable, AMOLED-inspired interface.\</strong>
\</p>

\<p align="center">
&#x20; Kotlin · Jetpack Compose · Material 3 · Android
\</p>

---

## Giới thiệu

**NEXUS Launcher** là một dự án Android Launcher được phát triển bằng Kotlin và Jetpack Compose, hướng đến trải nghiệm màn hình chính hiện đại, tối giản, có khả năng tùy biến cao và lấy cảm hứng từ phong cách desktop Linux như Hyprland.

Dự án tập trung vào giao diện AMOLED, hiệu ứng chuyển động mượt mà, các bảng điều khiển nổi và khả năng tùy chỉnh sâu trải nghiệm sử dụng Android.

NEXUS Launcher được phát triển với định hướng kết hợp sự linh hoạt của một desktop environment với tính tiện dụng của Android Launcher.

## ✨ Tính năng

### 🏠 Home Screen

- Màn hình chính có khả năng tùy biến.
- Hỗ trợ quản lý và sắp xếp widget.
- Floating Dock với phong cách desktop.
- Các thành phần giao diện có thể tùy chỉnh.
- Hỗ trợ chỉnh sửa bố cục màn hình chính.

### 🎨 Theme & Appearance

- Giao diện AMOLED Dark.
- Các chế độ sáng và tối.
- Hệ thống màu sắc và thiết kế tùy chỉnh.
- Tùy chỉnh wallpaper.
- Các thành phần giao diện sử dụng thiết kế bo góc và hiệu ứng trong suốt.
- Hệ thống design tokens để duy trì tính nhất quán.

### ⚡ Control Center

- Bảng điều khiển nhanh dạng nổi.
- Các điều khiển hệ thống được tích hợp trong giao diện launcher.
- Thanh điều chỉnh độ sáng.
- Giao diện theo phong cách desktop.

### 📱 App Drawer

- Ngăn kéo ứng dụng.
- Giao diện hiển thị ứng dụng tùy chỉnh.
- Tích hợp với hệ thống điều hướng của launcher.

### 🔔 Notification Center

- Trung tâm thông báo.
- Giao diện bảng thông báo dạng overlay.
- Các thành phần giao diện được thiết kế đồng nhất với hệ thống.

### 🎵 Media Center

- Giao diện điều khiển media.
- Tích hợp với hệ thống phát nội dung đa phương tiện của Android.

### 🖥️ Desktop Mode

- Giao diện desktop tích hợp.
- Floating interface và các thành phần dạng cửa sổ.
- Định hướng mở rộng trải nghiệm Android theo phong cách desktop.

### 🧩 Widget System

- Quản lý widget trên màn hình chính.
- Hỗ trợ tùy chỉnh bố cục widget.
- Cơ chế chỉnh sửa và sắp xếp widget.

### ⚙️ System Integration

- Tích hợp một số chức năng hệ thống Android.
- Quản lý quyền Modify System Settings.
- Theo dõi trạng thái quyền hệ thống.
- Hỗ trợ xử lý khác biệt giữa các nhà sản xuất thiết bị.

### 📊 System Monitor

- Các thành phần giám sát thông tin hệ thống.
- Giao diện hiển thị thông tin thiết bị.
- Định hướng mở rộng các công cụ quản lý hệ thống.

> Lưu ý: Các tính năng đang được phát triển và hoàn thiện. Mức độ hoạt động thực tế có thể khác nhau tùy phiên bản ứng dụng, phiên bản Android và thiết bị.

## 🛠️ Công nghệ sử dụng

| Thành phần                 | Công nghệ             |
| -------------------------- | --------------------- |
| Ngôn ngữ                   | Kotlin                |
| UI Framework               | Jetpack Compose       |
| UI Components              | Material 3            |
| Build System               | Gradle                |
| Android Build Plugin       | Android Gradle Plugin |
| Runtime                    | Android Runtime (ART) |
| State Management           | Compose State         |
| Theme System               | Custom Design System  |
| Web Demo / Source Explorer | React + TypeScript    |

### Toolchain

Các phiên bản được sử dụng trong cấu hình phát triển hiện tại:

- JDK 17
- Kotlin 2.1.0
- Android Gradle Plugin 8.8.0
- Compose BOM 2025.01.01
- Gradle Wrapper 8.10.2

Các phiên bản trên có thể được cập nhật trong quá trình phát triển.

## 📂 Cấu trúc dự án

```text
NEXUSLauncher/
│
├── android/
│   ├── app/
│   │   └── src/
│   │       └── main/
│   │           ├── java/
│   │           ├── kotlin/
│   │           │   └── com/nexus/launcher/
│   │           │       ├── core/
│   │           │       ├── feature/
│   │           │       ├── MainActivity.kt
│   │           │       └── NexusApplication.kt
│   │           │
│   │           ├── res/
│   │           └── AndroidManifest.xml
│   │
│   ├── gradle/
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── gradlew
│
├── src/
│   └── data/
│       └── androidProject.ts
│
├── package.json
└── README.md
```

### Android source organization

- `core/`: Các thành phần nền tảng, thiết kế, theme, tiện ích và quản lý quyền.
- `feature/`: Các tính năng chính của launcher, được tổ chức theo từng module giao diện.
- `MainActivity.kt`: Activity chính của ứng dụng.
- `NexusApplication.kt`: Application class.

## 🚀 Bắt đầu

### 1. Yêu cầu hệ thống

Để build Android project, cần chuẩn bị:

- Linux, Windows hoặc macOS.
- JDK 17.
- Android SDK.
- Android SDK Platform và Build Tools phù hợp với cấu hình Gradle.
- ADB nếu muốn cài trực tiếp lên điện thoại.
- Git.

Có thể sử dụng Android Studio hoặc terminal để build dự án.

### 2. Clone repository

```bash
git clone https://github.com/asd123009asd/Nexus-launcher.git

cd Nexus-launcher
```

### 3. Thiết lập Java

Trên Linux sử dụng OpenJDK 17:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH
```

Kiểm tra:

```bash
java -version
```

### 4. Build Android APK

Đi vào thư mục Android:

```bash
cd android
```

Cấp quyền thực thi cho Gradle Wrapper nếu cần:

```bash
chmod +x gradlew
```

Build Debug APK:

```bash
./gradlew assembleDebug
```

Build sạch trước khi biên dịch lại:

```bash
./gradlew clean
./gradlew assembleDebug
```

### 5. Lấy APK

Sau khi build thành công, APK Debug được tạo tại:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

## 📲 Cài đặt lên điện thoại Android

### Sử dụng ADB

Bật USB debugging trên điện thoại và kết nối với máy tính.

Kiểm tra thiết bị:

```bash
adb devices
```

Cài đặt ứng dụng:

```bash
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

Khởi động ứng dụng:

```bash
adb shell monkey -p com.nexus.launcher.debug 1
```

### Thiết lập Launcher mặc định

Sau khi cài đặt, người dùng có thể chọn NEXUS Launcher làm ứng dụng Home mặc định thông qua phần cài đặt ứng dụng mặc định của Android.

Tên và vị trí tùy chọn có thể khác nhau giữa các nhà sản xuất.

## 🔐 Permissions

Một số tính năng của NEXUS Launcher cần quyền đặc biệt của Android.

Ví dụ:

**Modify System Settings**

Quyền `android.permission.WRITE_SETTINGS` được sử dụng cho những chức năng cần thay đổi thiết lập hệ thống, chẳng hạn điều chỉnh độ sáng màn hình.

Người dùng phải chủ động cấp quyền trong phần Special App Access của Android.

NEXUS Launcher không tự động có quyền này chỉ bằng cách khai báo trong AndroidManifest.xml.

Các quyền khác sẽ được yêu cầu tùy theo tính năng và phiên bản Android.

## 📱 Device Compatibility

NEXUS Launcher được phát triển với mục tiêu hỗ trợ nhiều thiết bị Android.

Thiết bị được sử dụng làm mục tiêu kiểm thử:

| Thiết bị          | Phiên bản hệ điều hành |
| ----------------- | ---------------------- |
| OPPO Reno 15 F 5G | ColorOS 17             |

Khả năng tương thích với từng thiết bị, phiên bản Android và giao diện tùy biến của nhà sản xuất cần được kiểm tra thực tế.

Các phiên bản ColorOS, One UI, HyperOS và Android gốc có thể có cách quản lý quyền và xử lý ứng dụng nền khác nhau.

## 🔧 Development Workflow

Dự án sử dụng Git và GitHub để quản lý mã nguồn.

Đồng bộ mã nguồn mới nhất:

```bash
git pull --ff-only origin main
```

Kiểm tra thay đổi:

```bash
git status
```

Thêm thay đổi:

```bash
git add .
```

Tạo commit:

```bash
git commit -m "describe your changes"
```

Đẩy thay đổi lên GitHub:

```bash
git push origin main
```

**Khuyến nghị:** Build và kiểm thử các thay đổi trước khi commit lên nhánh chính.

## 🗺️ Development Roadmap

Các hướng phát triển của NEXUS Launcher:

- [x] Core launcher architecture.
- [x] Home screen and customization foundation.
- [x] Widget and overlay components.
- [x] Theme and design system foundation.
- [x] Control Center and system UI components.
- [x] Initial ColorOS compatibility work.
- [ ] Runtime stabilization across Android devices.
- [ ] Complete ColorOS 17 device testing.
- [ ] Improve animation and interaction performance.
- [ ] Further optimize memory and battery usage.
- [ ] Improve accessibility and responsiveness.
- [ ] Prepare a stable public release.

Roadmap có thể thay đổi tùy theo kết quả kiểm thử và quá trình phát triển.

## 🤝 Contributing

Mọi đóng góp nhằm cải thiện NEXUS Launcher đều được hoan nghênh.

Quy trình đóng góp cơ bản:

1. Fork repository.
2. Tạo branch riêng cho tính năng hoặc bản sửa lỗi.
3. Thực hiện thay đổi.
4. Build và kiểm thử.
5. Tạo Pull Request mô tả rõ những gì đã thay đổi.

Hãy cố gắng giữ mã nguồn dễ đọc, phân chia tính năng hợp lý và tránh thay đổi những thành phần không liên quan.

## 📄 License

Hiện tại repository chưa công bố tệp LICENSE riêng.

Cho đến khi giấy phép chính thức được bổ sung, không nên mặc định rằng mã nguồn được phép sử dụng, phân phối hoặc thương mại hóa tự do.

## 👨‍💻 Project

**NEXUS Launcher**

GitHub Repository:

[https://github.com/asd123009asd/Nexus-launcher](https://github.com/asd123009asd/Nexus-launcher)

Developed with Kotlin, Jetpack Compose and a passion for customizable Android experiences.

---

\<p align="center">   \<strong>NEXUS Launcher\</strong>   \<br/>   \<i>Redefine your Android home screen.\</i> \</p>
