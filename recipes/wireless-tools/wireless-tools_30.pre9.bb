SUMMARY = "Tools for the Linux Standard Wireless Extension Subsystem"
HOMEPAGE = "https://hewlettpackard.github.io/wireless-tools/Tools.html"
LICENSE = "GPL-2.0-only & (LGPL-2.1-only | MPL-1.1 | BSD-3-Clause)"
LICENSE:seraph = "GPL-2.0-only & (LGPL-2.1-only | MPL-1.1)"
LIC_FILES_CHKSUM = "file://COPYING;md5=94d55d512a9ba36caa9b7df079bae19f"
SECTION = "base"

SRC_URI = "https://hewlettpackard.github.io/wireless-tools/wireless_tools.${PV}.tar.gz \
	   file://100-fix-iwpriv-limit.patch"
SRC_URI[md5sum] = "ca91ba7c7eff9bfff6926b1a34a4697d"
SRC_URI[sha256sum] = "abd9c5c98abf1fdd11892ac2f8a56737544fe101e1be27c6241a564948f34c63"

S = "${UNPACKDIR}/wireless_tools.30"

EXTRA_OEMAKE = "-e 'BUILD_SHARED=y' \
		'INSTALL_DIR=${D}${base_sbindir}' \
		'INSTALL_LIB=${D}${libdir}'"

do_install() {
	oe_runmake PREFIX=${D} install-bin
}
FILES:${PN} = "${base_sbindir}/*"

INSANE_SKIP:${PN}:seraph = "usrmerge"
FILES:${PN}:seraph = "${sbindir}/iwlist \
                      ${sbindir}/iwconfig \
                      ${sbindir}/iwpriv \
                      ${sbindir}/iwgetid \
                      ${sbindir}/iwspy \
                      ${sbindir}/iwevent \
                      ${sbindir}/ifrename"
