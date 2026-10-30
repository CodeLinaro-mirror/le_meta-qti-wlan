inherit linux-kernel-base deploy

DESCRIPTION = "QTI WLAN platform driver"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/files/common-licenses/${LICENSE};md5=801f80980d171dd6425610833a22dbe6"

DEPENDS += "virtual/kernel qmi-framework"
do_unpack[deptask] = "do_populate_sysroot"

FILESPATH =+ "${WORKSPACE}:"
SRC_URI = "file://wlan/platform/"

S = "${UNPACKDIR}/wlan/platform"

do_configure[depends] = "virtual/kernel:do_shared_workdir"

do_configure[noexec] = "1"

MODULE_NAME = "wlan-platform"

MODULE_ICNSS = "cnss_prealloc.ko cnss_utils.ko cnss_nl.ko cnss_plat_ipc_qmi_svc.ko wlan_firmware_service.ko icnss2.ko"
MODULE_CNSS = "cnss_prealloc.ko cnss_utils.ko cnss_nl.ko cnss_plat_ipc_qmi_svc.ko wlan_firmware_service.ko cnss2.ko"

MODULE_LIST = "${MODULE_CNSS}"
MODULE_LIST:qcs40x = "${MODULE_ICNSS}"
MODULE_LIST:qcm2290-mtp = "${MODULE_ICNSS}"

WLAN_VAR = ""
WLAN_VAR:qcs40x = "qcs40x"
WLAN_VAR:qcm2290-mtp = "qcs40x"
WLAN_VAR:kalama = "kalama-le"

DDK_BUILD_ENABLED = ""
DDK_BUILD_ENABLED:kalama = "true"

KERNEL_VERSION = "${@get_kernelversion_file("${STAGING_KERNEL_BUILDDIR}")}"
EXT_MODULES = "${@os.path.relpath("${S}", "${KERNEL_PLATFORM_PATH}")}"
# Keep the historical layout for machines that do not define this variable.
KERNEL_BUILD_CONFIG ?= "msm-kernel/${KERNEL_CONFIG}"

EXT_COMPILE_CONFIG = " "
EXT_COMPILE_CONFIG:append:kalama = " CONFIG_PCIE_SWITCH_NTN3=y "
EXT_COMPILE_CONFIG:append:qrb5165 = " CONFIG_PCI_MSM=m "
EXT_COMPILE_CONFIG:append:qcs40x = " CONFIG_PCI_MSM=m "
EXT_COMPILE_CONFIG:append:qcm2290-mtp = " CONFIG_PCI_MSM=m "

do_compile[depends] += "virtual/kernel:do_shared_workdir"
do_compile[cleandirs] += "${WORKDIR}/out/${KERNEL_DEFCONFIG}"
do_compile[file-checksums] += "${KERNEL_PLATFORM_PATH}/build/build_module.sh:True"
do_compile() {
    cd ${KERNEL_PLATFORM_PATH}
    VARIANT=${KERNEL_DEFCONFIG_VARIANT} \
    BUILD_CONFIG=${KERNEL_BUILD_CONFIG} \
    EXT_MODULES=${EXT_MODULES} \
    KERNEL_KIT=${KERNEL_PREBUILT_PATH} \
    MODULE_OUT=${S} \
    OUT_DIR=${WORKDIR}/out/${KERNEL_DEFCONFIG} \
    INPLACE_COMPILE=y \
    KERNEL_UAPI_HEADERS_DIR=${STAGING_KERNEL_BUILDDIR} \
    TARGET_BOARD_PLATFORM=${WLAN_VAR} \
    ENABLE_DDK_BUILD=${DDK_BUILD_ENABLED} \
    ./build/build_module.sh \
    ${EXT_COMPILE_CONFIG} \
    WLAN_BASEMACHINE=${WLAN_VAR}
}

wlan_platform_artifact_error() {
    bbwarn "$1"
    bbwarn "Expected modules: ${MODULE_LIST}"
    bbwarn "Source and wrapper MODULE_OUT: ${S}"
    bbwarn "Kernel build configuration: ${KERNEL_BUILD_CONFIG}"
    bbfatal "wlan-platform artifact validation failed; inspect ${T}/log.do_compile for skipped compilation, DDK selection or distribution failures"
}

# Prefer the flat DDK distribution; accept a unique legacy nested output.
wlan_platform_find_module() {
    if [ -f "${S}/$1" ]; then
        module_src="${S}/$1"
    else
        module_src=$(find "${S}" -path "${S}/unstripped" -prune -o \
            -type f -name "$1" -print) || wlan_platform_artifact_error "Cannot search ${S} for $1"
        if [ -z "$module_src" ]; then
            wlan_platform_artifact_error "Missing required module $1; staged unstripped copies are not build outputs"
        elif [ ! -f "$module_src" ]; then
            wlan_platform_artifact_error "Ambiguous or invalid nested outputs for $1: $module_src"
        fi
    fi
}

wlan_platform_validate_modules() {
    [ -n "${MODULE_LIST}" ] || wlan_platform_artifact_error "MODULE_LIST is empty"
    for module in ${MODULE_LIST}; do
        wlan_platform_find_module "$module"
        [ -s "$module_src" ] || wlan_platform_artifact_error "Module is empty: $module_src"
    done
    [ -s "${S}/Module.symvers" ] || wlan_platform_artifact_error "Missing or empty ${S}/Module.symvers"
}

# A successful wrapper exit is not proof that WLAN compilation ran.
do_compile[postfuncs] += "wlan_platform_validate_modules"
do_install[prefuncs] += "wlan_platform_validate_modules"

do_install() {
    install -d "${S}/unstripped"
    install -d "${D}${nonarch_base_libdir}/modules/${KERNEL_VERSION}"

    for module in ${MODULE_LIST}; do
        wlan_platform_find_module "$module"
        install -m 0755 "$module_src" "${S}/unstripped/$module"
        ${STRIP} --strip-debug "${S}/unstripped/$module" \
            -o "${D}${nonarch_base_libdir}/modules/${KERNEL_VERSION}/$module"
    done

    install -m 0644 -D "${S}/Module.symvers" \
        "${D}${base_libdir}/modules/${KERNEL_VERSION}/cnsswlan-kernel/Module.symvers"
}

do_deploy() {
    install -d "${DEPLOYDIR}/kernel_modules"
    for module in ${MODULE_LIST}; do
        install -m 0755 "${S}/unstripped/$module" "${DEPLOYDIR}/kernel_modules/$module"
    done
}

addtask do_deploy after do_install

FILES:${PN} += "${sysconfdir}/*"
FILES:${PN} += "${nonarch_base_libdir}/modules/${KERNEL_VERSION}/*"
FILES:${PN}:append:qcm2290-mtp-32 = " ${base_libdir}/modules/${KERNEL_VERSION}/cnsswlan-kernel/Module.symvers "
FILES:${PN}:append:qcm4325-mtp-32 = " ${base_libdir}/modules/${KERNEL_VERSION}/cnsswlan-kernel/Module.symvers "
