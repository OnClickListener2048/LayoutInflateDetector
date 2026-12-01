# LayoutInflateDetector

[![Build](https://github.com/OnClickListener2048/LayoutInflateDetector/actions/workflows/build.yml/badge.svg)](https://github.com/OnClickListener2048/LayoutInflateDetector/actions/workflows/build.yml)

一个用于 Android 开发阶段的延迟加载布局检测工具：拦截 `LayoutInflater`，自动发现 `ViewStub` 和初始 `visibility` 为 `GONE` / `INVISIBLE` 的 View，并记录它们在 View 树中的位置，帮助定位可以按需加载的布局。

## 功能

- **自动拦截**：通过 `LayoutInflater.Factory2` 在 inflate 过程中扫描每一个被创建的 View，无需修改布局文件或业务代码。
- **两类检测**：
  - `ViewStub`：天然的延迟加载容器；
  - 初始 `GONE` / `INVISIBLE` 的 View：通常是按需显示的布局，可以考虑改成 `ViewStub` 或其他延迟加载方式。
- **层级路径**：每条记录都带有 `Root/父容器[id/...]/目标View` 形式的路径，方便定位到具体布局。
- **可运行 Demo**：仓库内的 `app` 模块包含一个可直接运行的示例。

## 环境要求

- JDK 17
- Android Gradle Plugin 8.10.x（见 `gradle/libs.versions.toml`）
- `minSdk` 24

## 项目结构

```text
detector/    检测库（LayoutInflateInterceptor、LayoutDetector）
app/         可直接运行的 Demo
```

## 集成到你的项目

### 1. 引入 `detector` 模块

把本仓库的 `detector` 目录复制到你的工程，在 `settings.gradle(.kts)` 中加入：

```kotlin
include(":detector")
```

然后在 `app` 模块中依赖它：

```kotlin
dependencies {
    implementation(project(":detector"))
}
```

### 2. 在 inflate 之前安装拦截器

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 传 Activity（不要传 Application），并且要放在 setContentView/inflate 之前
        LayoutInflateInterceptor.install(this)
        setContentView(R.layout.activity_main)

        val detected = LayoutDetector.getDetectedLayouts()
        detected.forEach { Log.d("LayoutDetector", it.toString()) }
    }
}
```

Java 写法：

```java
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LayoutInflateInterceptor.install(this);
        setContentView(R.layout.activity_main);

        for (DelayedLoadableLayoutInfo info : LayoutDetector.getDetectedLayouts()) {
            Log.d("LayoutDetector", info.toString());
        }
    }
}
```

### 3. 读取结果

- `LayoutDetector.getDetectedLayouts()`：返回当前已检测到的列表；
- `LayoutDetector.clearDetectedLayouts()`：清空结果，例如在每个 Activity 开始前调用，只统计当前页面。

也可以不安装拦截器，直接扫描一棵已经 inflate 好的 View 树：

```java
LayoutDetector.detectDelayedLoadableLayouts(
        context, R.layout.activity_main, "activity_main", rootView, "Root");
```

## Demo

```bash
./gradlew :app:installDebug
```

打开 App 后，界面和 Logcat（tag `LayoutInflateDetectorDemo`）会显示检测结果。Demo 布局 `demo_delayed.xml` 包含 1 个 `ViewStub` 和 1 个初始 `GONE` 的 View，正常情况下应检测到 2 条记录。

## 检测规则与局限

- 只统计**安装拦截器之后**、通过该 inflater 创建的 View；已经 inflate 完成的页面不会补扫。
- 依赖反射读取 `LayoutInflater` 的 `mFactory2` / `mFactory` 字段，不同 ROM 或未来 Android 版本可能变化；如果字段读取失败，会回退为直接创建 View 并继续检测。
- `GONE` / `INVISIBLE` 只是「可能被延迟显示」的启发式判断，无法确认后续是否真的会显示。
- 因为无法从 `Factory2` 拿到当前布局的资源 ID，记录里的根布局信息以当前 View 的 ID/类名代替；需要准确布局名时请使用 `detectDelayedLoadableLayouts(...)` 手动传入。

## License

MIT — see [LICENSE](LICENSE).
