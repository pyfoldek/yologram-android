#!/bin/bash
# Builds the arm64 APK on the Yologram server, in a container that yields to everything else running there.
# usage: Tools/build-on-server.sh [gradle task]   (default: the .beta package, minified)
set -euo pipefail
HOST=${YOLOGRAM_BUILD_HOST:-root@193.33.167.81}
DIR=/opt/yologram-build
TASK=${1:-:TMessagesProj_App:assembleAfatDebug}
cd "$(dirname "$0")/.."
rsync -az --delete --exclude=.git --exclude=build --exclude=.gradle --exclude=.kotlin --exclude=.cxx --exclude=.DS_Store \
  --exclude=/TMessagesProj/jni --exclude=/TMessagesProj/jniLibs --exclude=/TMessagesProj_Modules/media --exclude=/TMessagesProj_Modules/jlatexmath --exclude=/server/data --exclude=/local.properties --exclude=/TMessagesProj_Modules/media/local.properties \
  ./ "$HOST:$DIR/src/"
ssh "$HOST" "docker rm -f yologram-build >/dev/null 2>&1; nice -n 10 docker run --rm --name yologram-build \
  --memory=5g --memory-swap=6500m --cpus=3 --cpu-shares=256 --oom-score-adj=900 \
  -v $DIR/src:/src -v $DIR/sdk:/sdk -v $DIR/gradle-home:/gradle-home -e CHAQUOPY_PYTHON=/usr/local/bin/python3.11 \
  yologram-builder bash ./gradlew $TASK -PprebuiltNative --no-daemon --console=plain --max-workers=3 \
  -Dorg.gradle.jvmargs='-Xmx3700m -XX:MaxMetaspaceSize=768m -XX:+UseSerialGC' -Pkotlin.compiler.execution.strategy=in-process"
