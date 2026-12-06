package com.silenteyes.clonelauncher;

// Service chạy trong tiến trình có quyền shell (do Shizuku khởi động).
interface IShellService {

    // Mã giao dịch 16777114 do Shizuku quy định cho lệnh huỷ service.
    void destroy() = 16777114;

    // Chạy một lệnh, trả về "mã thoát" ở dòng đầu, các dòng sau là output (gộp cả stderr).
    String exec(in String[] cmd) = 1;
}
