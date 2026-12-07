# Clone Launcher

[![Build](https://github.com/Saaitoo/CloneLauncher/actions/workflows/build.yml/badge.svg)](https://github.com/Saaitoo/CloneLauncher/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-green.svg)

**Dùng 2 tài khoản cho bất kỳ app nào trên một điện thoại (Zalo, Messenger, Telegram, game…), kể cả khi máy không cho nhân bản app đó.**

### [⬇ Tải APK mới nhất](https://github.com/Saaitoo/CloneLauncher/releases/latest)
Miễn phí · Android 14 trở lên · Hướng dẫn cài ở [phần dưới](#hướng-dẫn)

Từ Android 14, hệ thống đã có sẵn tính năng nhân bản app (clone profile). Nhưng trên các máy chạy Android gốc của Google như **Motorola, Sony, Pixel**, tính năng này bị giới hạn: máy chỉ cho nhân bản vài app trong danh sách của hãng, hoặc không có tính năng này trong Cài đặt. Kể cả khi đưa được app vào bản nhân bản, launcher của máy vẫn có thể chặn không cho hiện icon.

**Clone Launcher** mở khoá tính năng có sẵn đó: đưa bất kỳ app nào vào bản nhân bản và ghim icon của bản nhân bản ra màn hình chính. Không cần root, làm ngay trên điện thoại nhờ Shizuku.

Ví dụ thực tế: trên Motorola bản Việt Nam, mục nhân bản của máy có Facebook, WhatsApp, Viber nhưng không có Zalo. Với Clone Launcher, bạn có thêm icon "Zalo 2" để đăng nhập tài khoản Zalo thứ hai.

[English](README.en.md)

<!-- Ảnh chụp màn hình: đặt ảnh vào docs/screenshots/ rồi bỏ dấu chú thích dòng dưới.
<img src="docs/screenshots/setup.png" width="260"> <img src="docs/screenshots/clone-list.png" width="260"> <img src="docs/screenshots/home.png" width="260">
-->

## Tính năng

- **Nhân bản bất kỳ app nào**, kể cả app không có trong danh sách nhân bản của máy:
  - **Tạo bản nhân bản** (clone profile) ngay cả trên máy không có tính năng nhân bản trong Cài đặt, như Sony, Pixel.
  - **Thêm app vào bản nhân bản** chỉ với một nút bấm. App được nhân bản từ bản đang cài, không tải lại. Thêm nhiều app một lần được.
  - **Gỡ app khỏi bản nhân bản** khi không cần nữa.
- **Ghim icon bản nhân bản** (ví dụ "Zalo 2", "Messenger 2") ra màn hình chính. Launcher của máy không ẩn hay xoá được icon này.
- **Làm hết trên một điện thoại** nhờ Shizuku. Không cần PC, không cần root.
- **Không có Shizuku vẫn dùng được**: app chép sẵn lệnh ADB để bạn chạy trên PC.
- **Thiết lập 5 bước** ngay trong app, mỗi bước tự đánh dấu khi xong.
- **Cảnh báo gỡ lỗi**: app ngân hàng ở Việt Nam chặn máy bật Tuỳ chọn nhà phát triển, nên app nhắc và có nút tắt hết trong một lần.
- **Tự sửa icon hỏng**, ví dụ khi bản nhân bản bị tạo lại.
- **Tiếng Việt và tiếng Anh.**
- **Không xin quyền Internet**, mã nguồn mở.

## Máy phù hợp

- **Phù hợp:** máy Android gốc hoặc gần gốc, Android 14 trở lên: Motorola, Sony, Pixel…
- **Không hỗ trợ:** Samsung, do giới hạn riêng của Samsung về số profile.
- **Không cần dùng:** máy nội địa Trung Quốc (Xiaomi, OPPO, vivo, realme, Honor…), vì đã có sẵn tính năng nhân bản cho hầu hết app.

## Máy đã thử

| Máy | Android | Ghi chú |
|---|---|---|
| Motorola Signature (firmware Việt Nam) | 17 | Launcher gốc ẩn app nhân bản ngoài danh sách của hãng (ví dụ Zalo), Clone Launcher ghim được |
| Sony SO-53D | 15 | Máy không có mục nhân bản trong Cài đặt, tạo bằng Shizuku |

Máy bạn chạy được? Hãy [báo lại](../../issues/new?template=device_report.md) để mọi người biết.

## Tải về

Tải file APK mới nhất ở mục [**Releases**](../../releases/latest). Yêu cầu **Android 14 trở lên**.

Khi cài, máy có thể hỏi cho phép cài app từ nguồn bên ngoài, hoặc Play Protect cảnh báo vì app không tải từ Play Store. Đây là bình thường với app cài từ file APK.

## Hướng dẫn

Lần đầu mở app sẽ hỏi chọn ngôn ngữ. Sau đó app hiện thẻ **Thiết lập** gồm 5 bước, làm lần lượt từ trên xuống.

### Bước 1. Bật Shizuku

[Shizuku](https://shizuku.rikka.app/) (miễn phí) cho Clone Launcher quyền chạy lệnh hệ thống ngay trên điện thoại. Chỉ cần khi thêm hoặc gỡ app. **Icon nhân bản mở được mà không cần Shizuku.**

1. Cài Shizuku (nút **Cài Shizuku** trong app).
2. Kết nối Wi-Fi. Gỡ lỗi không dây bắt buộc phải có Wi-Fi.
3. Bật **Tuỳ chọn nhà phát triển**: vào Giới thiệu điện thoại, chạm 7 lần vào **Số bản dựng**. Rồi bật **Gỡ lỗi không dây**.
4. Lần đầu: trong Shizuku bấm **Ghép nối**. Trong Gỡ lỗi không dây chọn **Ghép nối thiết bị bằng mã**, rồi nhập mã 6 số vào thông báo của Shizuku. Chỉ làm một lần.
5. Trong Shizuku bấm **Bắt đầu**. Quay lại Clone Launcher, bấm **Cấp quyền**, chọn **Cho phép**.

Sau mỗi lần khởi động lại máy, Shizuku dừng. Chỉ cần bật lại khi muốn thêm hoặc gỡ app.

### Bước 2. Tạo bản nhân bản

Nếu máy đã có bản nhân bản thì bước này tự xong. Nếu chưa, có 2 cách:

- **Cách 1, bằng Shizuku** (mọi máy Android 14 trở lên): bấm **Tạo bản nhân bản**.
- **Cách 2, qua Cài đặt của máy** (máy có mục nhân bản, ví dụ Motorola): nhân bản một app có sẵn trong danh sách của máy, ví dụ Facebook. **Giữ lại bản nhân bản đó**, vì xoá đi thì máy có thể xoá luôn mọi app bạn đã thêm vào bản nhân bản.

### Bước 3. Thêm app

Mở tab **Thêm app**, tìm app muốn nhân bản (ví dụ "zalo"), bấm **Thêm**. Có thể tích nhiều app rồi thêm một lần. App được nhân bản từ bản đang cài, không tải lại, không cần đăng nhập Play Store.

### Bước 4. Ghim icon

Mở tab **Trong clone**, bấm **Ghim** cạnh app, đặt tên (mặc định là tên app kèm số 2, ví dụ "Zalo 2"), rồi chọn **Thêm** khi máy hỏi. Bấm icon là mở bản nhân bản, đăng nhập tài khoản thứ hai.

### Bước 5. Tắt gỡ lỗi

Bấm **Tắt hết ngay**. Xem lý do ở phần dưới.

## ⚠ Cảnh báo về app ngân hàng

Nhiều app ngân hàng và ví điện tử ở Việt Nam **phát hiện Tuỳ chọn nhà phát triển, Gỡ lỗi USB hoặc Gỡ lỗi không dây** và sẽ chặn đăng nhập hoặc chuyển tiền.

- Shizuku cần các chế độ này, nên làm xong các bước thì **hãy tắt ngay** bằng nút **Tắt hết ngay** ở bước 5. Nếu không được thì dùng **Mở cài đặt** để tắt thủ công.
- Tắt đi thì Shizuku dừng theo. Việc này **không sao**: icon nhân bản vẫn mở bình thường.

## Dùng với PC thay cho Shizuku

Khi Shizuku chưa chạy, nút **Thêm** đổi thành **Chép lệnh**. App chép sẵn lệnh đúng với máy của bạn, ví dụ với Zalo:

```
adb shell pm install-existing --user 10 com.zing.zalo
```

Dán vào PowerShell (hoặc Terminal) trên PC đang cắm máy, chạy, rồi quay lại app bấm **Làm mới**. Số `10` là ID của bản nhân bản, **mỗi máy có thể khác**, nên luôn dùng lệnh do app chép ra.

## Gỡ app và icon

- **Gỡ một app khỏi bản nhân bản:** tab **Trong clone**, bấm **⋮** cạnh app, chọn **Gỡ khỏi bản nhân bản**. App ở máy chính không bị ảnh hưởng, nhưng dữ liệu của bản nhân bản sẽ mất.
- **Xoá icon:** nhấn giữ icon trên màn hình chính, chọn **Xoá**.

> **Cẩn thận:** icon bản nhân bản (ví dụ "Zalo 2") là shortcut **của Clone Launcher**. Nhấn giữ icon rồi chọn **Thông tin ứng dụng** hay **Gỡ cài đặt** sẽ là của Clone Launcher, không phải của app nhân bản. Đây là giới hạn của Android. Muốn xem hoặc gỡ bản nhân bản, vào Clone Launcher, bấm **⋮** cạnh app.

### Gỡ Clone Launcher thì sao?

| Vẫn còn nguyên | Mất đi |
|---|---|
| Bản nhân bản và các app trong đó | Mọi icon nhân bản trên màn hình chính |
| Toàn bộ dữ liệu: tài khoản đã đăng nhập, tin nhắn | Quyền Shizuku đã cấp |
| Thông báo của app nhân bản (bấm vào vẫn mở được) | |

Cài lại Clone Launcher thì app tự nhận ra bản nhân bản cũ, bấm **Ghim** lại là xong, không cần đăng nhập lại.

Muốn xoá hẳn một app nhân bản thì gỡ nó **trước khi** gỡ Clone Launcher. Muốn xoá cả bản nhân bản: `adb shell pm remove-user N` (mọi app và dữ liệu trong đó sẽ mất).

## Câu hỏi thường gặp

**Bản nhân bản khác Work Profile (Island, Shelter) hay Private Space thế nào?**
Bản nhân bản nhẹ nhất: không có app quản lý chạy nền, luôn nhận thông báo, dùng chung ảnh và file với máy chính. Work Profile tách hẳn dữ liệu và kèm nhiều app hệ thống hơn. Private Space khoá lại thì app dừng, không nhận thông báo, nên không hợp cho app nhắn tin thứ hai.

**Vì sao trong bản nhân bản có sẵn Gboard, Play Store, Chrome...?**
Android tự bật các app hệ thống mà bản nhân bản cần, ví dụ bàn phím để gõ chữ, Google Play Services để nhận thông báo. Chúng dùng chung APK với máy chính nên không tốn thêm dung lượng cài đặt. Clone Launcher ẩn nhóm này và không cho gỡ để tránh gỡ nhầm.

**Vì sao ID bản nhân bản của tôi là 11 hay 13 chứ không phải 10?**
Android cấp ID tăng dần và không dùng lại ngay ID của profile đã xoá. Máy từng có work profile hay bản nhân bản cũ sẽ ra số lớn hơn. Không ảnh hưởng gì, app luôn đọc ID thực tế.

**Cập nhật app ở máy chính thì bản nhân bản có được cập nhật không?**
Có. Hai bản dùng chung một APK.

**Có an toàn không?**
App không xin quyền Internet và mã nguồn công khai ở đây. Quyền Shizuku chỉ dùng cho các lệnh liệt kê trong [ghi chú kỹ thuật](docs/TECHNICAL.md#shizuku).

## Nếu gặp lỗi

- Khi có lỗi, bấm **Chi tiết** ở thông báo dưới màn hình để xem log kỹ thuật.
- **Shizuku không bắt đầu được:** kiểm tra Wi-Fi và Gỡ lỗi không dây.
- **Bấm Ghim không thấy icon:** một số launcher đặt icon ở trang cuối màn hình chính.
- **Icon báo không mở được:** mở Clone Launcher, bấm **Sửa** ở thẻ icon hỏng.

Vẫn không được? [Mở issue](../../issues/new?template=bug_report.md) kèm log.

## Vì sao cần app này

Launcher gốc của Motorola chỉ hiện app nhân bản nằm trong danh sách cho phép của firmware, và còn xoá cả shortcut của app ngoài danh sách. Clone Launcher tạo icon thuộc người dùng chính, nên launcher không lọc. Bấm vào thì icon mở app trong bản nhân bản bằng API công khai của Android. Chi tiết xem [docs/TECHNICAL.md](docs/TECHNICAL.md).

## Build từ mã nguồn

Mở thư mục bằng Android Studio rồi bấm Run, hoặc:

```
./gradlew assembleDebug
```

Xem thêm phần Build trong [docs/TECHNICAL.md](docs/TECHNICAL.md#build).

## Giấy phép và lời cảm ơn

Mã nguồn phát hành theo giấy phép [MIT](LICENSE).

Cảm ơn [Shizuku](https://github.com/RikkaApps/Shizuku) của RikkaApps.
