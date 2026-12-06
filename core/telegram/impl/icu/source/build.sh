#!/bin/zsh
set -euo pipefail
ICU=79.1
PACKAGE=${0:A:h:h}
SOURCE=${0:A:h}
WORK=${ICU_BUILD_DIR:-$HOME/.cache/kotogram-icu}
mkdir -p $WORK && cd $WORK

[ -d emsdk ] || git clone --depth 1 https://github.com/emscripten-core/emsdk.git
(cd emsdk && ./emsdk install latest >/dev/null && ./emsdk activate latest >/dev/null)
source emsdk/emsdk_env.sh >/dev/null 2>&1

RELEASE=https://github.com/unicode-org/icu/releases/download/release-$ICU
[ -f icu4c-$ICU-sources.tgz ] || curl -sSLO $RELEASE/icu4c-$ICU-sources.tgz
[ -f icu4c-$ICU-data.zip ] || curl -sSLO $RELEASE/icu4c-$ICU-data.zip
rm -rf icu host wasm && tar xzf icu4c-$ICU-sources.tgz
rm -rf icu/source/data && unzip -q icu4c-$ICU-data.zip -d icu/source

mkdir host && (cd host &&
  ICU_DATA_FILTER_FILE=$SOURCE/filter.json ../icu/source/runConfigureICU MacOSX --disable-tests --disable-samples \
    --disable-extras --with-data-packaging=archive >configure.log 2>&1 &&
  make -j8 >make.log 2>&1)

mkdir wasm && (cd wasm &&
  icu_cv_host_frag=mh-linux emconfigure ../icu/source/configure --host=wasm32-unknown-emscripten \
    --with-cross-build=$WORK/host --enable-static --disable-shared --disable-extras --disable-tools --disable-tests \
    --disable-samples --disable-dyload --with-data-packaging=archive CFLAGS=-Oz CXXFLAGS=-Oz >configure.log 2>&1 &&
  mkdir -p lib bin &&
  emmake make -j8 -C stubdata >make.log 2>&1 &&
  emmake make -j8 -C common >>make.log 2>&1 &&
  emmake make -j8 -C i18n >>make.log 2>&1)

emcc -Oz -std=c11 -c $SOURCE/translit.c -I icu/source/common -I icu/source/i18n -o wasm/translit.o
em++ -Oz wasm/translit.o wasm/lib/libicui18n.a wasm/lib/libicuuc.a wasm/stubdata/libicudata.a \
  -sMODULARIZE=1 -sEXPORT_ES6=1 -sEXPORT_NAME=createTranslit -sALLOW_MEMORY_GROWTH=1 -sENVIRONMENT=web \
  -sEXPORTED_FUNCTIONS=_translit_init,_translit_transform,_malloc,_free -sEXPORTED_RUNTIME_METHODS=HEAPU8,HEAPU16 \
  -o $PACKAGE/icu-translit.js
cp host/data/out/icudt${ICU%%.*}l.dat $PACKAGE/
cp icu/LICENSE $PACKAGE/LICENSE
