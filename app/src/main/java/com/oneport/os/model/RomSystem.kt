package com.oneport.os.model

enum class BadgeTone {
    AMBER,   // Unofficial Port
    RED,     // Not Recommended
    PURPLE,  // No Device Test Yet
    MINT     // Addable / Stable Base
}

enum class InstallStatus {
    AVAILABLE,
    READY
}

data class RomSystem(
    val id: String,
    val name: String,
    val version: String,
    val category: String,
    val base: String,
    val sizeGb: Double,
    val badgeText: String,
    val badgeTone: BadgeTone,
    val warningNote: String,
    val testedDevices: List<String>,
    val mirrorUrl: String = "",
    val status: InstallStatus = InstallStatus.AVAILABLE,
    val imagePath: String = "",
    val isCustom: Boolean = false
)

data class ProbeState(
    val rootGranted: Boolean = false,
    val kernelVersion: String = "unknown",
    val selinuxMode: String = "unknown",
    val hasBinderFs: Boolean = false,
    val batteryPct: Int = 0,
    val tempCelsius: Float = 0f,
    val screenLockEnabled: Boolean = true,
    val riskyOverride: Boolean = false,
    val freeSpaceGb: Double = 0.0
) {
    fun safetyIssues(): List<String> {
        val issues = mutableListOf<String>()
        if (!rootGranted) issues.add("Root access (KernelSU/Magisk) not detected.")
        if (batteryPct < 30) issues.add("Battery is $batteryPct% (requires >= 30%).")
        if (tempCelsius >= 42f) issues.add("Device temperature is ${tempCelsius}°C (must be < 42°C).")
        if (screenLockEnabled && !riskyOverride) {
            issues.add("Host screen lock is set. Disable PIN/Pattern or enable Risky Override.")
        }
        return issues
    }
}

object DefaultCatalog {
    const val DEFAULT_MIRROR_BASE = "https://github.com/DeltabsoluteZero/OneportOs/releases/download/images"

    val systems = listOf(
        RomSystem(
            id = "ztos-unofficial",
            name = "ztOS (Unofficial Port)",
            version = "BETA-1.3 • GSI 0.2.3",
            category = "Unofficial Port",
            base = "Arch Linux ARM + ztMETRO Shell",
            sizeGb = 3.4,
            badgeText = "Unofficial Port",
            badgeTone = BadgeTone.AMBER,
            warningNote = "Unofficial community port of ztMETRO (Windows Phone 8.1 look & motion) on Arch Linux ARM. OpenGL C shell runs via host binder bridge; camera HAL and modem sleep may be unstable.",
            testedDevices = listOf("Galaxy S9 (starlte) base", "Unverified on S25/S26 GSI"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/ztos-unofficial.img",
            status = InstallStatus.READY,
            imagePath = "/data/local/oneport/ztos-unofficial.img"
        ),
        RomSystem(
            id = "nothing-arch-desktop",
            name = "Nothing Arch (Full Desktop)",
            version = "2026.12 • Hyprland / Plasma",
            category = "Desktop",
            base = "Arch Linux ARM64 • Dot-Matrix UI",
            sizeGb = 4.8,
            badgeText = "Not Recommended",
            badgeTone = BadgeTone.RED,
            warningNote = "NOT RECOMMENDED for phone screens. Full desktop compositor inside an Android container causes heavy RAM pressure, rapid battery drain, thermal throttling, and tiny touch targets unless docked to an external monitor.",
            testedDevices = listOf("Desktop / DeX Mode Only"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/nothing-arch-desktop.img"
        ),
        RomSystem(
            id = "oneui-95-test",
            name = "One UI 9.5 (Test Experiment)",
            version = "9.5.0-lab • Android 17+",
            category = "Experimental",
            base = "Samsung Experimental Lab Build",
            sizeGb = 5.4,
            badgeText = "No Device Test Yet",
            badgeTone = BadgeTone.PURPLE,
            warningNote = "NO DEVICE TESTED YET. Early experimental test build. SELinux contexts, RIL/modem, and Knox-adjacent bridges are completely unverified. Back up everything and disable screen lock before testing.",
            testedDevices = listOf("None — Zero hardware reports"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/oneui-95-test.img"
        ),
        RomSystem(
            id = "hyperos-3-gsi",
            name = "HyperOS 3 (GSI Port)",
            version = "3.0.4 • MysticGSI",
            category = "Addable OS",
            base = "Android 17 Container Image",
            sizeGb = 4.2,
            badgeText = "Addable Port",
            badgeTone = BadgeTone.MINT,
            warningNote = "Community MysticGSI container port. Supports guest-isolated PIN lock without touching host One UI encryption.",
            testedDevices = listOf("S25 Ultra", "S26+", "Z Fold7"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/hyperos-3-gsi.img"
        ),
        RomSystem(
            id = "plasma-mobile-gentoo",
            name = "Plasma Mobile (Gentoo/Arch)",
            version = "6.3 • Wayland",
            category = "Addable OS",
            base = "Linux Mobile + OpenRC / Systemd",
            sizeGb = 2.9,
            badgeText = "Linux Mobile",
            badgeTone = BadgeTone.MINT,
            warningNote = "Lightweight Wayland mobile shell with native Linux terminal, Portage/Pacman tooling, and hardware-accelerated blur.",
            testedDevices = listOf("Container Wayland Bridge"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/plasma-mobile.img"
        ),
        RomSystem(
            id = "lineage-24-gsi",
            name = "LineageOS 24 (OneLineage)",
            version = "24.1 • Clean AOSP",
            category = "Addable OS",
            base = "AOSP + MysticGSI",
            sizeGb = 3.1,
            badgeText = "Stable Base",
            badgeTone = BadgeTone.MINT,
            warningNote = "Minimal AOSP base derived from OneLineage session scripts. Fast boot and low thermal overhead.",
            testedDevices = listOf("S25 Series", "S26 Series", "Fold6–8"),
            mirrorUrl = "$DEFAULT_MIRROR_BASE/lineage-24-gsi.img"
        )
    )
}
