#!/system/bin/sh
# OnePort OS Container Switcher Script (Experimental)
# Requires KernelSU / Magisk root (uid=0)

IMG_PATH="$1"
OS_ID="$2"
MNT_DIR="/data/local/oneport/mnt/$OS_ID"

if [ -z "$IMG_PATH" ] || [ -z "$OS_ID" ]; then
  echo "[OnePort] ERROR: Usage: oneport-switch.sh <img_path> <os_id>"
  exit 1
fi

if [ ! -f "$IMG_PATH" ]; then
  echo "[OnePort] ERROR: Image not found at $IMG_PATH"
  exit 2
fi

mkdir -p "$MNT_DIR"
echo "[OnePort] Mounting $IMG_PATH -> $MNT_DIR"
mount -o loop,rw "$IMG_PATH" "$MNT_DIR" || exit 3

echo "[OnePort] Binding host kernel interfaces (proc, sys, dev, binder)..."
mount --bind /proc "$MNT_DIR/proc"
mount --bind /sys "$MNT_DIR/sys"
mount --bind /dev "$MNT_DIR/dev"

echo "[OnePort] Container $OS_ID staged. Ready for SurfaceFlinger/Wayland handoff."
exit 0
