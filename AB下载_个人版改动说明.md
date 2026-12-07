# AB 下载管理器 · 个人自用版改动说明

版本 9.9.9，应用名「下载」，包名 `com.abdownloadmanager.android`，minSdk 26，仅打包 arm64-v8a，**已开启 R8 混淆与裁剪**（2026-12-05 起，见第十四节；此前版本未开启）。

改造目标：这款软件原本是「浏览器 + 下载 + 分类 + 扫码 + 自动更新」的全家桶，个人自用不需要这些；把它收敛成「只负责下载」的单一工具，同时保证系统框架（类名、方法名）保持原样，方便之后在 MT 管理器里继续改。

---

## 一、构建配置

**文件**：`android/app/build.gradle.kts`

- 版本号写死：`versionCode = 999`、`versionName = "9.9.9"`。原来是读 `gradle/libs.versions.toml` 里的版本，改成常量，避免改一处漏一处。
- 新增 ABI 拆分：`splits.abi { isEnable = true; reset(); include("arm64-v8a"); isUniversalApk = false }`。只出 arm64 一个包，安装包因此少掉 armeabi-v7a、x86、x86_64 三套原生库。
- 删除四个依赖：`androidx.camera.camera2`、`androidx.camera.camera-compose`、`androidx.camera.camera-lifecycle`、`com.google.zxing:core`。这四个只服务扫码，扫码功能已整体删掉，工程内零引用。
- `buildTypes` 里的 release 配置**保持原样**：没有 `isMinifyEnabled`、没有 `isShrinkResources`、没有自定义 proguard 规则。工程根目录也没有新增 `proguard-rules.pro`。

> 也就是说，包体只靠「删依赖 + 只出 arm64」这两项瘦下来，没有混淆，MT 里能正常搜到类名。
>
> （此句描述的是当时状态。2026-12-05 起已补开 R8 混淆与裁剪，见第十四节。）

---

## 二、应用清单

**文件**：`android/app/src/main/AndroidManifest.xml`

- 删掉 `<uses-permission android:name="android.permission.CAMERA"/>`。
- `BrowserActivity` 从「对外可打开网页」改成 `android:exported="false"`，去掉它的 `VIEW + http/https` 过滤器，也不再有 `@string/app_browser` 这个标题。这样系统浏览器候选列表里不会再冒出这个 App。
  - 但这个类本身**没有删**。原因：启动时 `AppRepository` 会调用 `PackageManager.setComponentEnabledSetting` 去操作 `BrowserIconInLauncher` 这个 activity-alias，类被删会崩。
- 删掉 `ScannerActivity`（`pages.qrcode.ScannerActivity`）的声明。
- 在 `AddDownloadActivity` 上补了两组 intent-filter，用来接第三方浏览器的「分享 / 打开链接」：
  - `VIEW` + `http` / `https` + `DEFAULT` + `BROWSABLE`
  - `SEND` + `text/plain`
  - 这就是 Via 这类浏览器长按链接「用其他应用打开」、或点分享选「下载」时能进来的通道。

---

## 三、名字

- `android/app/src/main/res/values/strings.xml`：`app_name` 由 `AB Download Manager` 改为「下载」，`app_short_name` 由 `AB DM` 改为「下载」。
- `shared/resources/.../locales/zh_CN.properties`、`en_US.properties`：`app_title=下载`。主界面顶部标题读的是这个 key，不是 Android 的 `app_name`，两处都要改才彻底。
- 其余 26 个语言包（de、ja、ru、fr 等）已从仓库删除，只留 `zh_CN` 与 `en_US` 两份，减少无效资源。

---

## 四、主界面与菜单

**文件**：`HomeComponent.kt`、`HomePage.kt`、`AndroidDownloadActions.kt`、`RenderStatusFilterMenu.kt`、`ui/MainComponent.kt`、`ui/MainContent.kt`

- 主菜单（三点菜单）删掉：打开浏览器、分主机设置、整个「帮助」子菜单（含检查更新）。现在只剩：全部停止、删除、开始队列、停止队列、设置。
- 删除 `addMenu` 里的「扫码添加」入口，以及 `onQRCodeScanned()` 这个函数。
- `HomePage.kt` 删掉扫码启动器 `rememberQrCodeScannerLauncher` 与 `ScanQRCode` 分支。
- 下载项右键/长按菜单删掉「移动到分类」和「复制为二维码」。
- 筛选面板删掉分类列表 `Categories(...)`，只保留按状态筛选。
- `MainComponent.kt`：删掉 `updaterComponent` 的创建，构造函数改为传三个页面管理器（关于、开源许可、翻译者）。
- `MainContent.kt`：删掉 `UpdaterSheet` 的挂载。检查更新从此不再触发，也不会再弹「有新版本 1.11.4」。

---

## 五、设置页

**文件**：`AndroidSettingsComponent.kt`、`AndroidSettings.kt`、`ABDMPermissions.kt`

删掉的设置项：

- 语言选择（语言固定了，见下）
- 开机自启
- 按分类存储、限速、速度限制、分主机设置、加载时禁止添加
- 代理、DNS、User-Agent、忽略 SSL 证书、使用服务器 Last-Modified、稀疏文件分配
- 电池优化、相机权限
- 浏览器集成（原本就是注释状态，保持）

保留的：下载线程数、文件跟踪、扩展名、取消时删除残片等纯下载相关项，以及权限分组里必需的存储/通知两项。

底部新增「帮助」四项，直接写在设置页末尾，用 `helpRow()` 拼 `NavigatableConfigurable`：

- 关于、开源许可、翻译者、赞助

`AndroidSettings.kt` 里删掉了 `ignoreBatteryOptimizations()` 和 `cameraPermission()` 两个函数。之前误加过一段 `helpGroup()`，它引用了不存在的资源键 `Res.string.project_website` 和错误包名 `com.abdownloadmanager.shared.util.URLOpener`，就是连续三次编译失败的那三行报错来源，现已整段删除。

`ABDMPermissions.kt` 删掉 `BatteryOptimizationPermission` 和 `cameraPermission` 两个权限定义。

---

## 六、新建下载流程

**文件**：`AddSingleDownloadPage.kt`、`AddMultiItemPage.kt`、`AddDownloadActivity.kt`

- 单链接页：删掉「使用分类」勾选框、分类下拉、新建分类按钮。现在只有一个地址框和下载按钮。
- 批量下载页：删掉「保存到分类」选项。
- `AddDownloadActivity`：解析外部传入链接时，`intent.data` 为空就再读一次 `Intent.EXTRA_TEXT`。有些浏览器分享的不是 data URI 而是纯文本，不做这层兜底会拿到空链接。

---

## 七、分类系统

**文件**：`shared/app/.../util/category/DefaultCategories.kt`

整份重写为「空实现」：

- `getDefaultCategories()` 返回 `emptyList()`
- `getCategoryOfFileName()` 返回 `null`

原版首次启动会在下载目录下自动建 Compressed、Documents、Music、Programs、Video、Other 六个文件夹。改完之后所有文件都直接落在默认下载目录，不再分子目录。构造参数 `icons`、`getDefaultDownloadFolder` 保留但标注 `@Suppress("unused")`，避免上层调用点报错要改一堆。

---

## 八、首次启动

**文件**：`InitialSetupComponent.kt`

删掉欢迎页里的语言选择项，进去直接是权限引导。

---

## 九、默认值

- `DownloadSettings.kt`：`DEFAULT_THREAD_COUNT` 由 `8` 改为 `100`。
- `DefaultAppSettings.android.kt`：
  - `defaultDownloadFolder` 覆盖为 `/storage/emulated/0/下载文件`
  - 新增 `override val language: String? get() = "zh_CN"`，语言强制简体中文

---

## 十、删掉的文件和目录

- `android/.../pages/qrcode/`（整个扫码页面包）
- `android/.../pages/updater/`（整个自动更新包）
- `android/.../pages/onboarding/permissions/BatteryOptimizationUtil.kt`
- `shared/resources/.../locales/` 下除 `zh_CN.properties`、`en_US.properties` 外的 26 个语言文件

---

## 十一、编译链路

- `.github/workflows/build-apk.yml`：JDK 25（JetBrains 发行版），执行 `./gradlew :android:app:assembleRelease --no-daemon --stacktrace`，失败也把 `build.log` 传成 artifact；`grep` 只抽 `e:` / `Unresolved reference` / `What went wrong` 这类关键行，方便一眼定位。
- `.github/workflows/apply-changes.yml`：解压根目录所有 `*.zip`（排除 `.github/*`），顺手删残留目录，最后 `git add -A` 提交。**必须排除 `.github/*`**，因为 `GITHUB_TOKEN` 没有 workflows 写权限，带上会被 remote rejected。
- 之前反复「绿色但没变化」的根因：老版工作流只认 `abdm_fix1.zip` / `abdm_all.zip`，文件不存在就一个都没解压，`git commit || true` 又把空提交吞掉，`git push` 报 up-to-date，于是显示成功。新版改成 `for Z in *.zip` 并去掉 `|| true`，才会真的报红。

---

## 十二、明确没做的事

- 没开 R8 / 混淆，没开资源压缩。类名、方法名、包名全部原样，MT 管理器里可以直接搜 `HomeComponent`、`AndroidSettings` 这类名字定位。（2026-12-05 已变更：补开了 R8 混淆与裁剪，见第十四节。）
- 没改下载引擎的核心逻辑（分段、连接数算法、断点续传原样）。
- 没动签名：仍用工程自带 debug 配置之外的 release 签名方式，装的时候和你之前那版一致（同源覆盖安装）。

## 十三、已知风险 / 待确认

- Via 唤起只有代码依据，真机未实测。能保证的路径是「长按链接 → 用其他应用打开」和「分享链接 → 选下载」。Via 设置里那个「下载管理」下拉是否会列出本 App，取决于它自己的白名单，代码层面保证不了。
- 100 线程对手机而言偏激进，遇到站点限流可能反而慢；要稳可以改回 32 或 16。
- 分类删干净后，旧版已经建出来的那六个分类文件夹不会自动消失，需要手动删。

---

## 十四、2026-12-05 追加：开启 R8（混淆 + 极限裁剪），10.89 MB → 2.36 MB

### 做了什么

**文件一：`android/app/build.gradle.kts`**

- `buildTypes` 里补上此前完全缺失的 `release` 段：`isMinifyEnabled = true`、`isShrinkResources = true`，规则文件指向 `proguard-android-optimize.txt` 加工程自己的 `proguard-rules.pro`。
- 注意这里**没有设 `signingConfig`**，签名仍由原有的 `SignApkTask`（`createReleaseSignedBinaryRelease`）在后一步统一完成。
- `defaultConfig` 加 `resourceConfigurations += listOf("zh", "en")`，剔除依赖库自带的几十种语言的 Android 资源。应用界面文字本来写在 Kotlin 代码里，不受影响。
- 新增 `packaging { resources { excludes += ... } }`，剔掉 `META-INF` 下的许可证文本、`*.version`、`DEPENDENCIES`、`DebugProbesKt.bin`、`kotlin-tooling-metadata.json` 等运行时用不到的文件。
- **故意没删 `*.kotlin_module`**：那是 Kotlin 反射查顶层函数的索引，删掉万一某个依赖靠反射调用就会找不到，而它总共才几 KB，不值得冒险。

**文件二：`android/app/proguard-rules.pro`（新建）**

- `-allowaccessmodification`、`-repackageclasses ''`：让 R8 能改访问修饰符、把改名后的类塞进根包，压得更狠。
- 保留 `Signature`、`InnerClasses`、`EnclosingMethod`、各类 `*Annotation*`：反射和序列化依赖这些属性。
- **故意不保留 `SourceFile`、`LineNumberTable`**：那两项是 dex 里的行号表和源文件名，纯调试用途。不写 `-keepattributes` 就等于让 R8 剥掉，dex 会再小一点。代价是崩溃时堆栈只能定位到哪个方法，配合 `mapping.txt` 也还原不出行号。
- kotlinx.serialization 的序列化器 keep 规则、枚举的 `values()`/`valueOf()`、`Parcelable.Creator`、清单里声明的 Activity/Service 等组件。
- 一批 `-dontwarn`：`org.conscrypt.**`、`org.bouncycastle.**`、`org.openjsse.**`、`org.slf4j.**`、`javax.annotation.**`、`kotlinx.parcelize.**`。

**文件三：`.github/workflows/build-apk.yml`**

- 构建后多打印 APK 实际大小（`du -h`）。
- 多上传一个 `mapping` artifact（`android/app/build/outputs/mapping/release/mapping.txt`），只存在 GitHub 上，不占手机空间，保留 30 天。

### 第一次构建为什么失败

报错只有两行，都在 `:android:app:minifyReleaseWithR8`：

```
Missing class org.immutables.value.Value$Default
  (referenced from: io.lindstrom.m3u8.model.DateRange.endOnNext() ...)
Missing class org.immutables.value.Value$Immutable
```

`io.lindstrom.m3u8` 是解析 HLS 播放列表用的库，它的模型类由 Immutables 注解处理器在编译期生成，生成结果里仍带着 `@Value.Default`、`@Value.Immutable` 的引用，但注解包只是 `compileOnly`，运行时根本不存在。不开 R8 时没人检查，一开就被当成缺类直接中止。

修法是补一行 `-dontwarn org.immutables.**`，只关这个包的缺类检查，不影响任何运行时行为。改完重跑即通过。

日志里那一大串 `WARNING: R8: An error occurred when parsing kotlin metadata` 是 R8 自带解析器比 Kotlin 2.5 旧造成的，属于警告，不影响产物，无需处理。

### 结果

- APK：10.89 MB → **2.36 MB**，降幅约 78%。
- Artifacts 三个：`apk`、`build-log`、`mapping`（浏览器可能把它机翻显示成「制图」）。
- 装上后实测运行正常，下载主流程、设置页、关于页均可用。

### 代价与风险

- 类名、方法名、包名全部变成单字母，**MT 管理器里按名字搜 `HomeComponent`、`AndroidSettings` 这条路断了**。这是开启混淆的必然结果，已确认接受。
- 行号被剥掉，崩溃时只能看到混淆后的方法名，无行号可看。
- 裁剪力度很大，少走的分支若被误删，编译阶段发现不了，只有真机跑到才暴露。抽查过的路径如上，其余功能用得少了要留意。
- `mapping.txt` 只保留 30 天，过期自动清除；要长期留就下载一份存网盘。它是混淆包里唯一能把 `a.b.c` 还原成真实类名的东西。

### 想回滚

- 体积优化：把 `buildTypes` 里的 `release { ... }` 整块删掉、`resourceConfigurations` 那行删掉，即回到本节之前的状态。`proguard-rules.pro` 留着不起作用，不必删。`packaging` 块可留可删。
- 工作流里的打印和 mapping 上传不影响构建，删不删都行。

> （注：部分内容由豆包 AI 生成）