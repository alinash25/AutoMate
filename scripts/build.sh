#!/usr/bin/env bash
# Збірка AutoMate з каталогу, шлях до якого містить не-ASCII символи.
#
# AGP відмовляється конфігурувати проєкт, якщо в шляху є кириличні символи
# ("Your project path contains non-ASCII characters"), а каталог курсу
# називається "D:\2026 new\програмування мобільних додатків\...". Тому джерело
# лишається на місці, а збірка виконується в ASCII-копії під $TMPDIR, куди
# код синхронізується перед кожним запуском.
#
# Використання:
#   ./scripts/build.sh                  # :app:assembleDebug
#   ./scripts/build.sh :app:testDebugUnitTest
set -euo pipefail

SRC="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${TMPDIR:-/tmp}/automate-build"

if [ "$#" -eq 0 ]; then
    TASKS=(":app:assembleDebug")
else
    TASKS=("$@")
fi

export JAVA_HOME="${JAVA_HOME:-C:/Program Files/Android/Android Studio/jbr}"
export ANDROID_HOME="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}"

mkdir -p "$WORK"

# Джерела переносяться через tar: rsync у git-bash на Windows немає.
# Виключається все, що генерується збіркою або важить багато. Каталоги build/
# і .gradle/ у робочій копії не чистяться, тому збірки інкрементальні.
#
# Перед копіюванням дзеркало джерел очищається (app/src, docs, scripts,
# backend/app, корінь gradle-конфігів): tar лише додає і перезаписує файли, а
# видалені в джерелі файли інакше лишалися б у дзеркалі й ламали збірку
# (наприклад, видалений екран дав би Redeclaration).
rm -rf "$WORK/app/src" "$WORK/docs" "$WORK/scripts" "$WORK/backend/app"

( cd "$SRC" && tar -cf - \
    --exclude='./build' \
    --exclude='./app/build' \
    --exclude='./.gradle' \
    --exclude='./.git' \
    --exclude='./backend/.venv' \
    --exclude='__pycache__' \
    . ) | ( cd "$WORK" && tar -xf - )

cd "$WORK"
"$JAVA_HOME/bin/java" \
    -classpath "gradle/wrapper/gradle-wrapper.jar" \
    org.gradle.wrapper.GradleWrapperMain "${TASKS[@]}"

# Артефакти повертаються в джерело, щоб APK, звіти тестів і схеми Room лежали
# поряд з кодом, а не лишалися в тимчасовому каталозі.
for out in app/build/outputs app/build/reports app/schemas; do
    if [ -d "$WORK/$out" ]; then
        mkdir -p "$SRC/$out"
        cp -r "$WORK/$out/." "$SRC/$out/"
    fi
done

echo "Готово. Робоча копія: $WORK"
