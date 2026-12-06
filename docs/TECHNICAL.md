# Ghi chú kỹ thuật

Tài liệu dành cho người muốn hiểu vì sao Clone Launcher cần tồn tại và nó hoạt động thế nào. Người dùng bình thường chỉ cần đọc [README](../README.md).

## Clone profile là gì

Từ Android 14, Android có loại profile `android.os.usertype.profile.CLONE`: một "người dùng phụ" chạy song song với người dùng chính (user 0). App trong đó có vùng dữ liệu riêng, nên đăng nhập được tài khoản thứ hai, nhưng dùng chung APK và một phần bộ nhớ (ảnh, file) với máy chính.

Mỗi hãng tự quyết định **app nào được phép nhân bản**. Danh sách khác nhau theo hãng và theo firmware từng vùng. Ví dụ cùng chạy Android 17, razr bản Mỹ nhân bản được Zalo còn Motorola Signature bản Việt Nam thì không.

Khi tạo clone profile, Android còn tự bật một bộ app hệ thống tối thiểu mà profile cần, ví dụ bàn phím (để gõ chữ trong app nhân bản) và Google Play Services (để nhận thông báo đẩy). Bộ này do hãng quy định trong `/system/etc/sysconfig`.

## Launcher Motorola lọc app nhân bản thế nào

Kết quả đọc bytecode của `Launcher3QuickStep.apk` trên Motorola Signature (Android 17, firmware Việt Nam):

- `Utilities.getSupportedCloneApps(ctx)` trả về `ctx.getResources().getStringArray(0x0107000e)`. Đây là một **string-array của framework** (gói `android`), tức danh sách cho phép.
- `LoaderTask.loadAllApps`: với app thuộc profile có userType `android.os.usertype.profile.CLONE`, nếu tên gói không nằm trong danh sách thì bỏ qua, nên app không hiện trong ngăn kéo ứng dụng.
- `LoaderTask.loadWorkspace`: mọi mục trên màn hình chính thuộc clone user mà tên gói ngoài danh sách đều bị `markDeleted("Unsupported cloning application")`. Vì vậy **shortcut do chính app trong clone profile tạo ra cũng bị xoá** khi launcher nạp lại.
- `AddWorkspaceItemsTask` và `WidgetsModel$WidgetValidityCheck` cũng lọc theo danh sách này.
- Cờ bỏ qua bộ lọc là `Utilities.PRC_BUILD`, đọc từ thuộc tính hệ thống `ro.product.is_prc`. Thuộc tính `ro.*` là chỉ đọc, không root thì không sửa được.
- Gói `MotoSettingsAppCloneOverlay.apk` chỉ chứa bool `config_cloned_apps_page_enabled` cho `com.android.settings` (bật trang Cloned apps), **không chứa danh sách**.

Kết luận: không root thì không sửa được danh sách cho phép. Lệnh `cmd overlay fabricate` qua ADB chỉ ghi đè được giá trị đơn lẻ, không ghi đè được mảng (điều này chưa thử thực tế).

Work Profile (loại `MANAGED`) không bị bộ lọc này, nên Island hay Shelter vẫn hiện icon. Nhưng work profile nặng hơn, kèm nhiều app hệ thống, và tách biệt dữ liệu với máy chính.

## Cách Clone Launcher lách qua

Bộ lọc chỉ xét **icon thuộc user nào**. Vì vậy:

1. Shortcut ghim ra màn hình chính thuộc **user 0**, do Clone Launcher tạo (`ShortcutManager.requestPinShortcut`). Launcher không lọc nó.
2. Bấm shortcut sẽ mở `TrampolineActivity` (theme `NoDisplay`, không giao diện).
3. Activity này gọi API công khai `LauncherApps.startMainActivity(component, cloneUser, null, null)` để mở app trong clone profile, rồi `finish()`.

Không cần quyền đặc biệt nào. Clone profile cùng nhóm profile với user 0 nên Android cho phép (đã kiểm chứng trên Android 15 và 17).

Shortcut lưu **serial** của profile, không lưu user ID, và mỗi lần mở đều tìm lại activity của gói qua `getActivityList(pkg, user)`. Nhờ vậy app cập nhật đổi tên activity cũng không làm hỏng icon. Nếu bản nhân bản cũ bị xoá và tạo lại, app tự tìm clone profile khác đang có gói đó.

## User ID

User chính luôn là 0. User và profile tạo thêm bắt đầu từ 10, mỗi lần lấy số trống tiếp theo. ID của user đã xoá **không được dùng lại ngay**, nên trên máy từng có work profile hay bản nhân bản cũ, clone profile có thể mang ID 11, 12, 13... Một số hãng còn dành riêng dải ID: Samsung dùng 95 cho Dual Messenger, 150 cho Secure Folder; Xiaomi dùng 999 cho Dual Apps.

Vì vậy app luôn đọc ID thực tế của máy, không bao giờ ghi cứng số 10.

## Shizuku

Thêm app vào user khác (`pm install-existing --user N <gói>`) hay tạo profile (`pm create-user`) cần quyền mà app thường không có, chỉ ADB (quyền shell, uid 2000) hoặc root mới có. Shizuku cho app dùng quyền đó ngay trên điện thoại, thông qua Gỡ lỗi không dây.

- `ShellService` là một UserService của Shizuku, chạy trong tiến trình riêng có quyền shell, giao tiếp qua `IShellService.aidl`. Mã giao dịch `destroy = 16777114` do Shizuku quy định.
- Các lệnh app dùng:
  - Tạo bản nhân bản: `pm create-user --profileOf 0 --user-type android.os.usertype.profile.CLONE Clone`, rồi `am start-user -w N`. Lưu ý cờ là `--profileOf`, không phải `--profile-of`.
  - Thêm app: `pm install-existing --user N <gói>`. Lệnh dùng lại APK có sẵn, không tải lại.
  - Gỡ app: `pm uninstall --user N <gói>`. App ở máy chính không bị ảnh hưởng.
  - Tắt gỡ lỗi: `settings put global development_settings_enabled 0; settings put global adb_wifi_enabled 0; settings put global adb_enabled 0`. Lệnh này làm Shizuku dừng giữa chừng, nên app không dựa vào kết quả lệnh mà đọc lại Settings để kiểm tra.

## Bẫy API đã gặp

- `LauncherApps.isPackageEnabled(pkg, user)` trả về true cho app hệ thống đã bị `pm uninstall --user`. Phải xem `getApplicationInfo(...).flags and FLAG_INSTALLED`.
- `LauncherActivityInfo.getFirstInstallTime()` trả giá trị vô nghĩa (khoảng tháng 4/1970) cho app trong clone, không dùng được để phân biệt app có sẵn. App dùng quy tắc đơn giản: có `ApplicationInfo.FLAG_SYSTEM` là app hệ thống.
- Shortcut đã bị tắt (`disableShortcuts`) mà ghim lại cùng id thì launcher tạo icon trùng. Cách xử lý: tìm shortcut đã ghim theo gói, nếu có thì bật lại và `updateShortcuts` thay vì xin ghim mới.
- `installDebug` của Gradle cài app cho **mọi user**, kể cả clone, nên app tự lọc gói của chính nó khỏi danh sách.
- Trên Sony (Android 15), trang ẩn `Settings$ClonedAppsListActivity` mở được nhưng báo "No apps", tức máy không có danh sách nhân bản. Phải tạo bản nhân bản bằng Shizuku.

## Build

```powershell
# Windows, dùng JDK đi kèm Android Studio
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
```

Bản release cần file `keystore.properties` ở thư mục gốc (không có trong repo):

```properties
storeFile=đường/dẫn/tới/khoa.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Thiếu file này thì `assembleRelease` vẫn chạy nhưng APK không được ký. Nếu bật R8 (`isMinifyEnabled = true`) phải giữ lớp `ShellService`, vì Shizuku khởi tạo nó qua tên lớp.

Icon được tạo bằng `tools/make_icons.py` từ ảnh trong thư mục `res/`:

```
python tools/make_icons.py "res/Glossy Duplicate Apps Orbit Icon.png" app/src/main/res <thư mục xem trước>
```
