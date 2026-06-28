// 顶层构建文件：只声明插件版本，apply false 表示在这里不应用，由 :app 模块应用
plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
