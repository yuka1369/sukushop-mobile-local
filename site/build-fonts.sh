#!/bin/sh
# ページで使う文字だけを含む軽いフォントを作る。index.html の文章を変えたら実行する。
# 使い方：sh site/build-fonts.sh <Google Fonts から取得した ttf のフォルダ>（要 fonttools, brotli）
set -eu
src=$1; here=$(cd "$(dirname "$0")" && pwd)
make() { pyftsubset "$src/$1.ttf" --text-file="$here/index.html" --unicodes=U+20-7E,U+3041-30FF --layout-features='*' --flavor=woff2 --output-file="$here/fonts/$2.woff2"; }
make ZenMaruGothic-Bold maru-bold
make ZenKakuGothicNew-Regular kaku-regular
make ZenKakuGothicNew-Bold kaku-bold
