# 墨匣 (Moxia) · 全能写作 · 导图 · 参考书架工作台 (Android v200)

## v200 修复目录无法上下滑动版
1. **彻底修复阅读器目录无法上下滑动**：移除 v195 在侧边抽屉列表（`#readerTocBody`、`#readerAnnBody`、`#readerBookmarksBody`）上添加的 `content-visibility: auto`，解决 Android WebView 抽屉内滚动高度计算锁死的问题，并强制补全 `overflow-y: auto`、`min-height: 0` 与 `flex: 1 1 auto`，恢复目录/批注/书签顺滑上下滚动。
2. **完整保留 v184–v199 固定签名证书（免卸载覆盖安装）、AZW3/MOBI 真磁盘流式无乱码解析、TXT 边界编码修复、目录原位定位搜索与 120Hz 流畅优化**。
