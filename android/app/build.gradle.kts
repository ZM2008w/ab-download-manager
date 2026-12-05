import buildlogic.CiUtils
import buildlogic.createCompileSdkVersion
import buildlogic.versioning.convertToVersionCode
import buildlogic.versioning.getAppName
import buildlogic.versioning.getAppVersion
import buildlogic.versioning.getAppVersionString
import buildlogic.versioning.getApplicationPackageName
import com.android.build.api.artifact.SingleArtifact
import com.mikepenz.aboutlibraries.plugin.DuplicateMode
import com.mikepenz.aboutlibraries.plugin.DuplicateRule
import ir.amirab.installer.InstallerTargetFormat
import ir.amirab.plugin.common_android.task.SignApkTask
import ir.amirab.plugin.common_android.task.androidEnableFileTypesGeneratorForManifest
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import java.util.Properties

plugins {
    id(Plugins.Android.application)
    id(MyPlugins.androidBase)
    id(MyPlugins.composeAndroid)
    id(Plugins.ksp)
    id(Plugins.Kotlin.serialization)
    id(Plugins.aboutLibraries)
    id(Plugins.aboutLibrariesAndroid)
}
android {
    compileSdk {
        version = createCompileSdkVersion(libs.versions.androidCompileSdk)
    }
    defaultConfig {
        minSdk = 26
        targetSdk = compileSdk
        applicationId = getApplicationPackageName()
        versionCode = 999
        versionName = "9.9.9"
        // 只保留中文与英文的 Android 资源：依赖库（androidx 等）自带几十种语言的
        // 翻译，这里把它们全部剔除。应用自己界面上的文字是 Kotlin 代码里的字符串，
        // 不受这一行影响。想恢复多语言：把这行删掉。
        resourceConfigurations += listOf("zh", "en")
    }
    namespace = "com.abdownloadmanager.android"
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_short_name", "AB DM - Debug")
        }
        release {
            // === 体积优化：混淆 + 极限裁剪 ===
            // 这个工程此前 release 完全没配 R8（minifyEnabled 默认 false），
            // 所有依赖库的代码原样进 dex。开启后会删掉没人调用、没被清单或
            // 资源引用的类与方法，并把剩下的类改名压短，这是本包体积的主要来源。
            // 代价：类名变成 a/b/c，MT 里按名字找代码不可用（已确认接受）。
            // 想恢复原样：把下面整个 release 块删掉即可（proguard-rules.pro 留着无害）。
            isMinifyEnabled = true
            // 资源裁剪必须与代码裁剪同时开，否则 AGP 直接报错。
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 注意：这里不设 signingConfig。APK 由 SignApkTask
            // （createReleaseSignedBinaryRelease）在后一步统一签名。
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    // === 剔除打进包里的无用元数据 ===
    // 这些文件运行时用不到，只是第三方库附带的许可证文本、版本标记、
    // 协程调试探针等。单个都只有几 KB，加起来几百 KB。
    // 想恢复：把整个 packaging 块删掉。
    packaging {
        resources {
            excludes += setOf(
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/LICENSE.md",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/NOTICE.md",
                "META-INF/DEPENDENCIES",
                "META-INF/*.version",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/INDEX.LIST",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json"
            )
        }
    }
}

dependencies {
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.decompose.jbCompose)
    implementation(libs.aboutLibraries.core)
    
    
    implementation(project(":shared:app"))
    ksp(libs.arrow.opticKsp)
}

aboutLibraries {
    export {
        prettyPrint = true
    }
    library {
        mergePlatformArtifacts = true
        duplicationMode = DuplicateMode.MERGE
        duplicationRule = DuplicateRule.SIMPLE
    }
}

androidEnableFileTypesGeneratorForManifest(
    targetActivityClass = ".pages.add.AddDownloadActivity",
    fileTypesFile = project.layout.projectDirectory.file("filetypes.txt")
)


// ======= begin of GitHub action stuff
val ciDir = CiUtils.getCiDir(project)
androidComponents.onVariants { variant ->
    tasks.register(
        "createReleaseSignedBinary${variant.name.uppercaseFirstChar()}",
        SignApkTask::class
    ) {
        inputDir.set(variant.artifacts.get(SingleArtifact.APK))
        outputDIr.set(project.layout.buildDirectory.dir("generatedSignedApks"))
        platformToolsVersion.set("36.1.0")
        keystoreUri.set(provider {
            getFromEnvOrProperties("ABDM_KEYSTORE_FILE")
        })
        keystorePassword.set(provider {
            getFromEnvOrProperties("ABDM_KEYSTORE_FILE_PASSWORD")
        })
        keyPassword.set(provider {
            getFromEnvOrProperties("ABDM_KEYSTORE_KEY_PASSWORD")
        })
        keyAlias.set(provider {
            getFromEnvOrProperties("ABDM_KEYSTORE_KEY_ALIAS")
        })
    }
}

val androidBinaries = tasks.register("androidBinaries") {
    val signedApks = tasks.named("createReleaseSignedBinaryRelease")
        .map { task ->
            task.outputs.files.singleFile
        }
    inputs.dir(signedApks)
    outputs.dir(ciDir.binariesDir)
    doLast {
        // at the moment we only have one apk
        // if I decided to add multiple targets (arm64 x64 etc..)
        // ... I need to extract arch and use forEach instead of first
        val signedApk = requireNotNull(signedApks.get().listFiles()) {
            "No items found inside folder"
        }.first { it.name.endsWith(".apk") }
        val outputFileName = CiUtils.getTargetFileName(
            getAppName(),
            getAppVersion(),
            InstallerTargetFormat.Apk,
            null,
        )
        CiUtils.copyAndHashToDestination(
            src = signedApk,
            destinationFolder = ciDir.binariesDir.get().asFile,
            name = outputFileName,
        )
    }
}

tasks.register(CiUtils.getCreateBinaryFolderForCiTaskName()) {
    dependsOn(androidBinaries)
}


private val localProperties by lazy {
    val file = project.rootProject.projectDir.resolve("local.properties")
    file.inputStream().use {
        Properties().apply { load(it) }
    }
}

fun getFromEnvOrProperties(key: String): String? {
    val string = (System.getenv(key)?.takeIf { it.isNotEmpty() }
        ?: localProperties.getProperty(key))
    return string
}
