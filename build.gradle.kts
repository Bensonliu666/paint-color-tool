// Top-level build file
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

// 中文路径会导致Android测试类加载失败，将构建输出重定向到纯英文路径
// 注意：必须与源码同盘符，否则 KSP/Room 生成代码跨盘计算相对路径会报错
allprojects {
    layout.buildDirectory.set(file("E:/ColorToolBuild/${project.name}"))
}
