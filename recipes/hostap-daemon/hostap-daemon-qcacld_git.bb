inherit pkgconfig ${@'logging' if d.getVar('DISTRO_CODENAME') in ['kirkstone', 'langdale', 'mickledore', 'nanbield'] else ''}

include hostap-daemon.inc

PR = "${INC_PR}.2"
PV = "6.0"
PACKAGE_ARCH = "${MACHINE_ARCH}"
MACHINE_CONFIG = "${BASEMACHINE}"
MACHINE_CONFIG:pineapple = "kalama"
MACHINE_CONFIG:qcm2290-mtp = "kalama"

FILESPATH =+ "${WORKSPACE}:"
SRC_URI = "file://external/wpa_supplicant_8/"
SRC_URI += "file://${MACHINE_CONFIG}/"
SRC_URI:append:ar-sg1 += "file://${MACHINE}/"
SRC_URI += "file://misc/"
DEPENDS = "pkgconfig libnl openssl wpa-supplicant-8-lib liblog"

LDFLAGS +="-L${RECIPE_SYSROOT}/usr/lib -llog"
CFLAGS:append:neo +="-DCONFIG_ANDROID_LOG"
CFLAGS:append:seraph +="-DCONFIG_ANDROID_LOG"

S = "${UNPACKDIR}/external/wpa_supplicant_8/hostapd/"
PATCH_DIR = "${UNPACKDIR}/external/wpa_supplicant_8/"

do_configure() {
    if [ "$(ls -A "${UNPACKDIR}/${MACHINE_CONFIG}")" ]
    then
        bbwarn "============================================================"
        bbwarn "picking ${UNPACKDIR}/${MACHINE_CONFIG}"
        bbwarn "============================================================"
        install -m 0644 ${UNPACKDIR}/${MACHINE_CONFIG}/defconfig-qcacld .config
        echo "CFLAGS +=\"-I${STAGING_INCDIR}/libnl3 ${DEBUG_PREFIX_MAP}\"" >> .config
    else
        bbwarn "============================================================"
        bbwarn "picking ${UNPACKDIR}/misc"
        bbwarn "============================================================"
        install -m 0644 ${UNPACKDIR}/misc/defconfig-qcacld .config
        echo "CFLAGS +=\"-I${STAGING_INCDIR}/libnl3 ${DEBUG_PREFIX_MAP}\"" >> .config
    fi
}

do_configure:ar-sg1() {
    bbwarn "============================================================"
    bbwarn "picking ${UNPACKDIR}/${MACHINE}"
    bbwarn "============================================================"
    install -m 0644 ${UNPACKDIR}/${MACHINE}/defconfig-qcacld .config
    echo "CFLAGS +=\"-I${STAGING_INCDIR}/libnl3 ${DEBUG_PREFIX_MAP}\"" >> .config
}

do_configure:append:sdxlemur() {
    echo "CONFIG_WEP=y" >> .config
}

do_configure:append:neo() {
    echo "LIBS_c +=-llog" >> .config
    echo "LIBS +=-llog" >> .config
}

do_configure:append:seraph() {
    echo "LIBS_c +=-llog" >> .config
    echo "LIBS +=-llog" >> .config
}

do_patch() {
    cd ${PATCH_DIR}

    if [ "$(ls -A "${UNPACKDIR}/${MACHINE_CONFIG}")" ]
    then
        bbwarn "============================================================"
        bbwarn "picking ${UNPACKDIR}/${MACHINE_CONFIG}"
        bbwarn "============================================================"
        patch -p1 < ${UNPACKDIR}/${MACHINE_CONFIG}/hostapd_driver_cmd.patch
    else
        bbwarn "============================================================"
        bbwarn "picking ${UNPACKDIR}/misc"
        bbwarn "============================================================"
        patch -p1 < ${UNPACKDIR}/misc/hostapd_driver_cmd.patch
    fi
}

do_patch:ar-sg1() {
    cd ${PATCH_DIR}

    bbwarn "============================================================"
    bbwarn "picking ${UNPACKDIR}/${MACHINE}"
    bbwarn "============================================================"
    patch -p1 < ${UNPACKDIR}/${MACHINE}/hostapd_driver_cmd.patch
}
