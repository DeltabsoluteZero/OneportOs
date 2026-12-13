#!/system/bin/sh
# OnePort OS Phone Kernel Container Switcher (Experimental)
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

echo "[OnePort] Kernel: $(uname -r) ($(uname -m))"

# Ensure loop device & mount point
mkdir -p "$MNT_DIR"
if mountpoint -q "$MNT_DIR" 2>/dev/null; then
  echo "[OnePort] Already mounted at $MNT_DIR, reusing..."
else
  mount -o loop,rw,noatime "$IMG_PATH" "$MNT_DIR" || {
    echo "[OnePort] ERROR: Failed to loop-mount $IMG_PATH"
    exit 3
  }
fi

# Phone kernel virtual filesystems & Android binder bridges
for d in proc sys dev dev/pts dev/shm tmp run; do
  mkdir -p "$MNT_DIR/$d"
done

mountpoint -q "$MNT_DIR/proc" || mount -t proc proc "$MNT_DIR/proc"
mountpoint -q "$MNT_DIR/sys" || mount --bind /sys "$MNT_DIR/sys"
mountpoint -q "$MNT_DIR/dev" || mount --bind /dev "$MNT_DIR/dev"
mountpoint -q "$MNT_DIR/dev/pts" || mount -t devpts devpts "$MNT_DIR/dev/pts" -o gid=5,mode=620
mountpoint -q "$MNT_DIR/tmp" || mount -t tmpfs tmpfs "$MNT_DIR/tmp" -o mode=1777

# Bind binderfs if present on newer Android kernels (5.10+ / 6.x)
if [ -d /dev/binderfs ]; then
  mkdir -p "$MNT_DIR/dev/binderfs"
  mountpoint -q "$MNT_DIR/dev/binderfs" || mount --bind /dev/binderfs "$MNT_DIR/dev/binderfs"
fi

# Check SELinux state (container bridges often need permissive or custom policy)
if command -v getenforce >/dev/null 2>&1; then
  echo "[OnePort] SELinux: $(getenforce)"
fi

echo "[OnePort] Container $OS_ID mounted & phone kernel bridges bound at $MNT_DIR."
exit 0
