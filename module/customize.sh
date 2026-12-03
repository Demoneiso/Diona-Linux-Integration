#!/system/bin/sh
ui_print "*******************************"
ui_print " Diona Linux Integration"
ui_print "*******************************"
case "$(getprop ro.product.cpu.abi)" in arm64-v8a) ;; *) abort "ARM64 is required" ;; esac
[ "$(id -u)" = "0" ] || abort "Root privileges are required"
ui_print "ABI check passed. Installing systemless module files."
