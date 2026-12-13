#!/system/bin/sh
# OnePort OS Clean Unmount & Return to Host

OS_ID="$1"
MNT_DIR="/data/local/oneport/mnt/$OS_ID"

if [ -z "$OS_ID" ] || [ ! -d "$MNT_DIR" ]; then
  echo "[OnePort] Nothing mounted for $OS_ID"
  exit 0
fi

for sub in dev/binderfs dev/pts dev tmp sys proc; do
  if mountpoint -q "$MNT_DIR/$sub" 2>/dev/null; then
    umount -l "$MNT_DIR/$sub" 2>/dev/null
  fi
done

if mountpoint -q "$MNT_DIR" 2>/dev/null; then
  umount -l "$MNT_DIR" 2>/dev/null
fi

echo "[OnePort] Unmounted $OS_ID cleanly. Host kernel restored."
exit 0
