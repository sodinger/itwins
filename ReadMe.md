Luyten
======
**One of the Best**  
Java Decompiler Gui for Procyon  
Apache License, Version 2.0

> 本项目为二次开发 Fork，版权归属、许可证与修改记录见下方「二次开发说明」。

[![Releases](https://img.shields.io/github/downloads/deathmarine/luyten/total.svg)](https://github.com/deathmarine/Luyten/releases)
## Compilation
*****

We use maven to handle our dependencies.

* Install [Maven 3](https://maven.apache.org/download.html)
* Clone this repo and: `mvn clean install`

## Screenshot
![Screen](https://i.imgur.com/phc59W6.png)
![Screen](src/resources/screenshot/ScreenShot_1.png)

### Downloads
[Releases](https://github.com/deathmarine/Luyten/releases/latest)  

### Bugs/Suggestions
[Issues](https://github.com/deathmarine/Luyten/issues)  


## Powered by 
*****

### Procyon
&copy; 2015 Mike Strobel  
[https://bitbucket.org/mstrobel/procyon/overview](https://bitbucket.org/mstrobel/procyon/overview)  
[Apache License](https://github.com/deathmarine/Luyten/blob/master/src/distfiles/Procyon.License.txt)  


### RSyntaxTextArea
&copy; 2012 Robert Futrell  
[https://bobbylight.github.io/RSyntaxTextArea/](https://bobbylight.github.io/RSyntaxTextArea/)
[All Rights Reserved](https://github.com/deathmarine/Luyten/blob/master/src/distfiles/RSyntaxTextArea.License.txt)

## 二次开发说明
*****

本项目基于 [deathmarine/Luyten](https://github.com/deathmarine/Luyten) 进行二次开发，原始版权归 Deathmarine 所有，遵循 Apache License 2.0，详见 `license.txt`。

- 当前维护者 / 二次开发者：`Sodinger`
- 新增及修改部分版权：`Copyright (c) 2026, Sodinger`
- 本项目许可证：Apache License 2.0（与上游保持一致；如需调整，请先确认上游 Apache 2.0 的署名与许可证义务仍然保留）
- 第三方依赖声明：`THIRD-PARTY-NOTICES`
- 上游原始许可证：`license.txt`

### 修改记录
> 按时间倒序记录本 fork 相对上游的变更。
1. 2026-12-16：
 - launch4j 运行时 JRE 范围调整为最低 11、最高 27；Maven 编译目标仍保持 Java 11，兼容最低 JDK 11。
 - 再次修复 Find / Find All 弹窗空白：移除 GroupLayout，改用 BorderLayout/GridLayout，并将弹窗绑定到主窗口、显示时置顶。
 - 右侧 Code 代码页签新增右键「定位」菜单：右击页签即可在左侧 Structure 树中展开、选中并滚动到对应的类/文件节点；抽出 `findTreeNodePathForOpenFile()` 复用节点路径匹配逻辑，直接打开单个文件时回退定位到树根节点。涉及 `src/us/deathmarine/luyten/Model.java` 及三个 `messages*.properties`（新增 `tab.locate` 中英文文案）。
 - 右侧 Code 页签右键菜单在「定位」下方用分隔线增加「关闭左侧 / 关闭右侧 / 关闭全部」：`Model` 新增 `closeTabsToLeft()` / `closeTabsToRight()` / `closeAllTabs()`，从右往左关闭以保持索引稳定；三个 `messages*.properties` 新增对应中英文文案。
2. 2026-12-07：
 - 新增 `FilenameExtension` 文件扩展名常量接口，涉及硬编码修改；

3. 2026-12-05：
 - 修复从 pom.xml description 读取的窗口标题中文乱码：`ProjectInfoTool` 改为按 UTF-8 读取 `project-info.properties`（原 `Properties.load(InputStream)` 按 ISO-8859-1 解码）。
 - 新增 Settings > Preferences 界面：中/英文单选项（默认英文）与字符编码集下拉框（UTF-8/GBK/ISO-8859-1 等，默认 UTF-8）；偏好持久化到 `LuytenPreferences`，状态栏编码下拉框同步使用完整编码列表。
 - 新增 `resources/i18n/messages*.properties` 语言资源包（英文默认 + 显式英文 + 简体中文）及 `I18n` UTF-8 加载工具；暂不改造现有界面文本，留待后续接入。
 - 每次启动时在 Code 区域居中展示项目信息欢迎页（图标、artifactId/版本、作者、项目主页），复用 About 面板；欢迎内容直接占据 Code 区域，不产生 Welcome 标题或页签占位。
 - Structure 区域字体改为与 Code 区域一致（主题字体 + 偏好字号），主题切换、Ctrl+滚轮和字体对话框调整后同步更新。
 - Code 区域最后一个 tab 关闭后重新显示欢迎界面；关闭单个类 tab 时自动收起 Structure 中对应的类节点。
 - 移除每次编译都会联网下载 macOS stub 的 `download-maven-plugin`，打包改为直接使用 `src/resources/universalJavaApplicationStub.sh`，避免构建因网络下载长时间挂起。
 - 引入 FlatLaf 3.8，启动时切换为全局扁平化外观（失败回退系统 L&F）；状态栏左右区域移除 BevelBorder 改为扁平边框；移除自定义 `RoundedTabbedPaneUI` 和 `BasicTabbedPaneUI`，统一由 FlatLaf 绘制页签；欢迎页改为直接放在内容区，消除启动时的空白页签头。
 - 修复状态栏左右区域分隔条无法拖动：移除固定返回 400 的 `getDividerLocation()`/`getLastDividerLocation()` 重写；初始位置改为与 Structure/Code 分隔条一致的左侧宽度。
 - Code 页签关闭按钮改用 FlatLaf 的 `FlatTabbedPaneCloseIcon` 圆形关闭图标。
 - 弃用applyStructureFont并注释其字体同步逻辑，Structure区域不再跟随Code字体变化
 - Code 页签关闭按钮改用自定义红色叉图标（`RedCrossCloseIcon`）。
 - 修复 FlatLaf 下 Find / Find All 弹窗空白：布局从 `rootPane` 改为 `contentPane`。
 - 增强 `itwins.log` 发布版排查能力：记录打开/关闭/另存/全部保存/查找等用户操作，异常弹窗统一写 error 日志，资源关闭失败不再静默忽略。
 - 实现语言选择功能：Preferences 对话框文本与全部菜单项改为从 i18n 资源包读取，切换语言后自动重建菜单栏即时生效。
 - 修复语言切换后 Structure/Code 区域标题未转换：统一使用 `area.structure` / `area.code` 资源键，并在 `MainWindow.onLanguageChanged()` 中刷新默认视图和所有已打开模型。
 - 新增双击方法名跳转：双击反编译代码中的可导航方法名即可跳到声明位置，跨类时自动打开/复用对应类 tab；不可导航时保留同名单词高亮。
 - 双击方法跳转时同步定位左侧 Structure 树：按完整方法签名展开并选中声明类的方法节点，成员未加载时等待懒加载完成后再选中。
 - 修复切换 JAR 页签时窗口标题不变：标题只显示当前 JAR 名；右侧 Code 页签名称不再进入 TITLE，Code 页签切换不影响标题。
 - 窗口标题改为读取 i18n 资源键 `app.title`，不再直接使用 pom 的 description；语言切换时同步刷新 TITLE。
 - Help 菜单新增“日志查看”：读取 `itwins.log` 最近内容并在只读文本页签中显示，避免大日志一次性占满内存。
4. 2026-12-04：
 - 品牌切换为 ITwins：`pom.xml`（及生成的 `dependency-reduced-pom.xml`）中 artifactId 改为 `luyten.itwins`，补充项目描述、URL、开发者、组织与创建年份等元数据，并统一 UTF-8 编译编码配置。
 - 新增图标资源 `src/resources/itwins.png`；About 对话框改用新图标（128×128 缩放），标题显示 artifactId 与版本，增加作者信息和可点击的项目主页链接。
 - 扩展 `project-info.properties` 与 `ProjectInfoTool`：新增 author、description、url、organization.name、inceptionYear 属性及对应的读取方法。
 - 修复 exe 启动报 “A Java Exception has occurred.”：launch4j 最低 JRE 版本由 1.8 提升到 11（rsyntaxtextarea 4.0.2 等依赖为 Java 11 字节码），避免选中旧版 JRE 抛 UnsupportedClassVersionError。
 - 新增 `LogUtil`：接管 `System.out`/`System.err` 并记录未捕获异常，日志写入运行文件（jar/exe）同目录的 `itwins.log`；记录启动、退出与单实例转发事件。
 - 修复 Debug > List JVM Classes 在 Java 9+ 报 `NoSuchFieldException: classes`：改用 `getDeclaredFields0` 读取未过滤字段并兼容 ArrayList/Vector；launch4j 增加 `--add-opens=java.base/java.lang=ALL-UNNAMED`，IDE 调试需在 Run Configuration 的 VM options 中加同名参数；不可用时只输出一行提示并在结果中说明，不再打印异常堆栈或弹异常框。
5. 2026-12-04：
 - 在右下状态栏增加 UTF-8 / GBK 编码选择器，编码偏好持久化；打开文本类条目时按所选编码解码，切换编码时用保留的原始字节重新解码当前 tab；另存为按当前编码写出。反编译 tab 内容为 Unicode 字符串，切换编码仅影响保存。
 - 修复切换到 GBK 后字符串已正确解码但编辑区仍显示乱码的问题：切换后强制刷新当前可见编辑区并重绘，字体不支持中文时回退到可用中文字体。
 - 调整右下状态栏编码下拉框的位置与内边距，并加宽下拉框。
 - 清理撤销字体回退时 `OpenFile.java` 残留的重复导入和游离代码，恢复文件结构。
 - 改用 `FontUtil.createFont` 设置字体：保留原主字体（Cascadia Code / Consolas 等）及 RSyntaxTextArea 的 CJK 回退字形，不再直接替换默认字体；原始文本设置改到 EDT 执行，避免切换 GBK 后渲染缓存仍显示乱码。
 - 点击树中 class 的方法成员时复用已打开的 class tab，不再因 jar entry 路径与导航路径不同而重复打开 tab。
 - 同步更新 `MainWindow.java`、`Model.java`、`OpenFile.java`、`FileSaver.java`、`LuytenPreferences.java` 的文件头修改记录。
 - 支持.jsp文件和.properties文件语法高亮。
 - 增加setStyleByFileName方法，支持自动识别文件类型。
6. 2026-12-03：
 - 新增 `OpenFile.java` 双击单词高亮：双击后精确匹配当前文件中所有完整同名词并高亮显示，单击或内容刷新时自动清除旧高亮；同步补充该文件头修改声明。
 - 左侧结构树支持在 class 节点下展开字段与方法成员：首次展开时按 Procyon 元数据懒加载，显示 F/S 与方法标记，点击成员可跳转到声明；方法图标按可见性区分颜色（public 绿、protected 橙、private 红、包私有蓝灰）；同步更新 `Model.java`、`TreeNodeUserObject.java`、`CellRenderer.java`、`TreeUtil.java`、`DecompilerLinkProvider.java` 的文件头修改记录。
7. 2026-12-02：
 - 修复 `MainWindow.java` 中使用 Ctrl+W / Close File 关闭文件时顶层 jar 标签未同步移除的问题：关闭文件时同步删除对应 `jarsTabbedPane` 标签、清空后恢复默认标签，并增加空选中模型与未打开文件的保护； 
 - 修复 `Luyten.java` 退出时 shutdown hook 关闭单实例 `ServerSocket` 导致 `SocketException: Socket closed` 被当作错误弹窗的问题：新增退出标志并忽略主动关闭产生的预期异常，同时让异常对话框在 EDT 上显示；同步更新相关文件头修改记录。
8. 2026-11-30：
 - 完善二次开发变更记录：为所有改动/新增文件补齐文件头说明，并细化 `MainWindow.java` 的窗口图标、状态栏、jar 标签页与字段 final 等记录；
 - 未激活 tab 按标题/组件生成稳定的浅色背景以便区分。
9. 2026-11-29：
 - 优化标签页 UI：激活 tab 高亮、所有 tab 圆角、自定义图标 tab 组件并去掉黑色描边；
 - 修复 Windows 下误运行 `LuytenOsx` 导致的 `RuntimeException: Unimplemented`。
10. 2026-11-26：
 - 完成二次开发基础改造：修改 artifactId/版本、升级 rsyntaxtextarea 与 Procyon 依赖、升级构建插件、编译级别调整为 1.8、新增 Maven 资源过滤与 `project-info.properties` 版本读取。
11. 2026-11-26：
 - 品牌与界面调整：新增 Sodinger 图标资源、重做 About 对话框、更换树节点和 tab 图标、调整 MainWindow 状态栏与快捷键。

### 修改源文件的标注规范
根据 Apache License 2.0 第 4(b) 条，**每个被改动过的源文件都必须带有“已修改”的显著声明**。建议在每个改动文件的顶部加入如下注释块，并把占位符替换为实际信息：

```java
/*
 * Modified by Sodinger on 2026-11-29:
 * - <一句话说明本次修改，可列多条>
 * - <例如：修复 Windows 下误调用 AppleJavaExtensions 导致 RuntimeException: Unimplemented>
 *
 * Originally Copyright (c) 2019, Deathmarine.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Modifications Copyright (c) 2026, Sodinger.
 * Licensed under the same Apache License, Version 2.0.
 */
```

对于**新增文件**，把首行改为：

```java
/*
 * Created by Sodinger on 2026-11-29.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0.
 */
```

实际示例可参见 `src/us/deathmarine/luyten/LuytenOsx.java`（修改文件）和 `src/us/deathmarine/luyten/SystemInfo.java`（新增文件）。
