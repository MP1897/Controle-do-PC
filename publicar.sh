#!/usr/bin/env bash
# No PC: sudo pacman -S git github-cli && gh auth login   (depois: bash publicar.sh)
set -e
cd "$(dirname "$0")"
R=MP1897/Controle-do-PC
gh repo view $R >/dev/null 2>&1 || gh repo create $R --public
gh auth setup-git
[ -d .git ] || git init -q -b main
git remote get-url origin >/dev/null 2>&1 || git remote add origin https://github.com/$R.git
if git fetch -q origin main 2>/dev/null; then git reset -q origin/main; fi
git add .gitignore AndroidManifest.xml README.md build.sh publicar.sh src res
git commit -qm "Controle do PC" || echo "Nada novo para enviar"
git push -u origin main
echo "Pronto. Acompanhe em https://github.com/$R/actions"
