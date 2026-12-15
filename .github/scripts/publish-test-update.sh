#!/usr/bin/env bash
set -euo pipefail

write_summary() {
  {
    echo '## Isolated in-app test update'
    echo
    echo "**Status:** $1"
    echo
    echo "$2"
  } >> "$GITHUB_STEP_SUMMARY"
}

if [[ "${STABLE_SIGNING_ENABLED:-false}" != "true" ]]; then
  write_summary 'Not published' 'The persistent signing key is missing. Configure the four UNITYHUB_KEYSTORE_* secrets before using in-app test updates.'
  echo '::error::The test update cannot be published without the persistent signing key.'
  exit 1
fi

if [[ -z "${SUPABASE_URL:-}" && -f supabase-config.properties ]]; then
  SUPABASE_URL="$(awk -F= '$1 == "SUPABASE_URL" { sub(/^[^=]*=/, ""); print; exit }' supabase-config.properties)"
fi
if [[ "${SUPABASE_URL:-}" != https://* || -z "${SUPABASE_SECRET_KEY:-}" ]]; then
  write_summary 'Not published' 'Configure the UnityHub HTTPS SUPABASE_URL and a server-only SUPABASE_SECRET_KEY (or SUPABASE_SECRET_API_KEY) GitHub Actions secret. The APK artifact is still available for manual installation.'
  echo '::error::The isolated test updater needs the Supabase HTTPS URL and a server-only secret API key.'
  exit 1
fi

SUPABASE_AUTH_HEADERS=(-H "apikey: $SUPABASE_SECRET_KEY")
if [[ "$SUPABASE_SECRET_KEY" == sb_secret_* ]]; then
  :
elif [[ "$SUPABASE_SECRET_KEY" == eyJ* ]]; then
  JWT_PAYLOAD_PART="$(printf '%s' "$SUPABASE_SECRET_KEY" | cut -d '.' -f 2 | tr '_-' '/+')"
  case $((${#JWT_PAYLOAD_PART} % 4)) in
    2) JWT_PAYLOAD_PART+='==' ;;
    3) JWT_PAYLOAD_PART+='=' ;;
    0) ;;
    *) JWT_PAYLOAD_PART='' ;;
  esac
  JWT_PAYLOAD="$(printf '%s' "$JWT_PAYLOAD_PART" | base64 --decode 2>/dev/null || true)"
  JWT_ROLE="$(jq -r '.role // empty' <<< "$JWT_PAYLOAD" 2>/dev/null || true)"
  if [[ "$JWT_ROLE" != service_role ]]; then
    write_summary 'Rejected' 'The configured legacy key is not a service_role JWT. Use a Supabase secret API key.'
    echo '::error::The test publisher refuses a non-service_role JWT.'
    exit 1
  fi
  SUPABASE_AUTH_HEADERS+=(-H "Authorization: Bearer $SUPABASE_SECRET_KEY")
else
  write_summary 'Rejected' 'The configured key is not a Supabase secret API key.'
  echo '::error::Use a Supabase sb_secret_... key, never the publishable/anon key.'
  exit 1
fi

if [[ ! "${GITHUB_RUN_NUMBER:-}" =~ ^[0-9]+$ ]]; then
  echo '::error::GitHub Actions did not provide a valid run number.'
  exit 1
fi
RUN_NUMBER=$((10#$GITHUB_RUN_NUMBER))
if (( RUN_NUMBER < 1 || RUN_NUMBER > 1000000 )); then
  echo '::error::The test build run number is outside the supported version-code range.'
  exit 1
fi

APK_PATH='app/build/outputs/apk/debug/app-debug.apk'
if [[ ! -f "$APK_PATH" ]]; then
  echo '::error::The test APK is missing.'
  exit 1
fi

BASE_VERSION_CODE="$(jq -r '.latestVersionCode // empty' app-updates/release-notes.json)"
BASE_VERSION_NAME="$(jq -r '.latestVersionName // empty' app-updates/release-notes.json)"
if [[ ! "$BASE_VERSION_CODE" =~ ^[1-9][0-9]*$ || -z "$BASE_VERSION_NAME" ]]; then
  echo '::error::The base app version is missing or invalid.'
  exit 1
fi

VERSION_CODE="$((100000 + RUN_NUMBER))"
VERSION_NAME="${BASE_VERSION_NAME}-test.${RUN_NUMBER}"
FILE_NAME="UnityHub-${VERSION_NAME}.apk"
DOWNLOAD_PATH="releases/${VERSION_CODE}/${FILE_NAME}"
APK_SHA256="$(sha256sum "$APK_PATH" | awk '{print $1}')"
APK_SIZE="$(stat -c '%s' "$APK_PATH")"
if [[ ! "$APK_SIZE" =~ ^[0-9]+$ ]] || (( APK_SIZE < 1 || APK_SIZE > 104857600 )); then
  echo '::error::The test APK is empty or exceeds UnityHub update download limits.'
  exit 1
fi
STORAGE_BASE="${SUPABASE_URL%/}/storage/v1"
BUCKET='unityhub-updates-test'

BASE_RELEASE="$(jq -c --argjson code "$BASE_VERSION_CODE" '.releases[] | select(.versionCode == $code)' app-updates/release-notes.json)"
if [[ -z "$BASE_RELEASE" ]]; then
  echo '::error::The base release notes are missing for this test build.'
  exit 1
fi
CHANGES="$(jq -c '.changes' <<< "$BASE_RELEASE")"


# Keep the isolated PR channel bounded. The public manifest's current APK and the
# five newest release APKs are retained; only older objects in this test bucket
# are removed. Stable update storage is never listed or modified here.
BUCKET_EXISTS='false'
PRUNED_COUNT=0
ALL_OBJECTS='[]'
LIST_CURSOR=''
LIST_PAGE=0
LIST_RESPONSE="$RUNNER_TEMP/test-bucket-list.json"

LIST_BODY="$(jq -nc '{prefix:"releases/",limit:1000}')"
LIST_STATUS="$(curl -sS -o "$LIST_RESPONSE" -w '%{http_code}' -X POST "$STORAGE_BASE/object/list-v2/$BUCKET" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$LIST_BODY")"
if [[ "$LIST_STATUS" == '404' ]]; then
  echo "The isolated test bucket does not exist yet; no historical test objects need pruning."
elif [[ "$LIST_STATUS" == '200' ]]; then
  BUCKET_EXISTS='true'
  while :; do
    if ! jq -e 'type == "object" and (.objects | type == "array") and (.hasNext | type == "boolean")' "$LIST_RESPONSE" > /dev/null; then
      cat "$LIST_RESPONSE"
      echo '::error::The Storage list-v2 response was incomplete; refusing to prune test objects.'
      exit 1
    fi

    PAGE_OBJECTS="$(jq -c '.objects' "$LIST_RESPONSE")"
    if ! jq -e 'all(.[]; (.name | type == "string") and (.name | test("^releases/[0-9]+/UnityHub-[^/]+\\.apk$")))' <<< "$PAGE_OBJECTS" > /dev/null; then
      echo '::error::The test bucket contains an unexpected object path; refusing to prune it.'
      exit 1
    fi
    ALL_OBJECTS="$(jq -cn --argjson current "$ALL_OBJECTS" --argjson page "$PAGE_OBJECTS" '$current + $page')"

    HAS_NEXT="$(jq -r '.hasNext' "$LIST_RESPONSE")"
    if [[ "$HAS_NEXT" != 'true' ]]; then
      break
    fi

    NEXT_CURSOR="$(jq -er '.nextCursor | select(type == "string" and length > 0)' "$LIST_RESPONSE")"
    if [[ "$NEXT_CURSOR" == "$LIST_CURSOR" ]]; then
      echo '::error::Storage list-v2 returned a repeated cursor; refusing to prune a partial listing.'
      exit 1
    fi
    LIST_CURSOR="$NEXT_CURSOR"
    LIST_PAGE=$((LIST_PAGE + 1))
    if (( LIST_PAGE > 1000 )); then
      echo '::error::Storage list-v2 exceeded the safe pagination limit.'
      exit 1
    fi

    LIST_BODY="$(jq -nc --arg cursor "$LIST_CURSOR" '{prefix:"releases/",limit:1000,cursor:$cursor}')"
    LIST_STATUS="$(curl -sS -o "$LIST_RESPONSE" -w '%{http_code}' -X POST "$STORAGE_BASE/object/list-v2/$BUCKET" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$LIST_BODY")"
    if [[ "$LIST_STATUS" != '200' ]]; then
      cat "$LIST_RESPONSE"
      echo '::error::Could not finish listing the isolated test bucket; no objects were pruned.'
      exit 1
    fi
  done
else
  cat "$LIST_RESPONSE"
  echo '::error::Could not list the isolated test bucket before publishing.'
  exit 1
fi

if [[ "$BUCKET_EXISTS" == 'true' && "$(jq 'length' <<< "$ALL_OBJECTS")" -gt 0 ]]; then
  CURRENT_MANIFEST_STATUS="$(curl -sS -o "$RUNNER_TEMP/current-test-manifest.json" -w '%{http_code}' "$STORAGE_BASE/object/public/$BUCKET/manifest.json")"
  ACTIVE_TEST_APK=''
  if [[ "$CURRENT_MANIFEST_STATUS" == '200' ]]; then
    if ! jq -e '.schemaVersion == 1 and (.releases | type == "array" and length > 0)' "$RUNNER_TEMP/current-test-manifest.json" > /dev/null; then
      echo '::error::The existing test manifest is malformed; refusing to prune its referenced APK.'
      exit 1
    fi
    ACTIVE_TEST_APK="$(jq -er '.releases[0].downloadPath | select(type == "string" and test("^releases/[0-9]+/UnityHub-[^/]+\\.apk$"))' "$RUNNER_TEMP/current-test-manifest.json")"
    if ! jq -e --arg active "$ACTIVE_TEST_APK" 'any(.[]; .name == $active)' <<< "$ALL_OBJECTS" > /dev/null; then
      echo '::error::The existing test manifest references an APK absent from the Storage listing; refusing to prune.'
      exit 1
    fi
  elif [[ "$CURRENT_MANIFEST_STATUS" != '404' ]]; then
    cat "$RUNNER_TEMP/current-test-manifest.json"
    echo '::error::Could not read the existing test manifest; refusing to prune test objects.'
    exit 1
  fi

  KEEP_PATHS="$(jq -cn --arg active "$ACTIVE_TEST_APK" --argjson objects "$ALL_OBJECTS" '([ $objects | sort_by(.created_at // .updated_at // "") | reverse | .[:5] | map(.name) ] + (if $active == "" then [] else [$active] end)) | unique')"
  STALE_PATHS="$(jq -cn --argjson objects "$ALL_OBJECTS" --argjson keep "$KEEP_PATHS" '[ $objects[].name as $name | select(($keep | index($name)) == null) | $name ]')"
  PRUNED_COUNT="$(jq 'length' <<< "$STALE_PATHS")"

  if (( PRUNED_COUNT > 1000 )); then
    echo '::error::The test bucket has more than 1,000 stale APKs; refusing an oversized delete request.'
    exit 1
  fi

  if (( PRUNED_COUNT > 0 )); then
    DELETE_BODY="$(jq -nc --argjson paths "$STALE_PATHS" '{prefixes:$paths}')"
    DELETE_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-prune.json" -w '%{http_code}' -X DELETE "$STORAGE_BASE/object/$BUCKET" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$DELETE_BODY")"
    if [[ "$DELETE_STATUS" != '200' ]]; then
      cat "$RUNNER_TEMP/test-prune.json"
      echo '::error::The Storage API could not prune old APKs from the isolated test bucket.'
      exit 1
    fi

    VERIFY_BODY="$(jq -nc '{prefix:"releases/",limit:1000}')"
    VERIFY_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-prune-verify.json" -w '%{http_code}' -X POST "$STORAGE_BASE/object/list-v2/$BUCKET" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$VERIFY_BODY")"
    if [[ "$VERIFY_STATUS" != '200' ]] || ! jq -e --argjson stale "$STALE_PATHS" --arg active "$ACTIVE_TEST_APK" '
      . as $listing |
      ($listing.hasNext == false) and
      (all($stale[]; . as $path | ([$listing.objects[].name] | index($path)) == null)) and
      (if $active == "" then true else any($listing.objects[]; .name == $active) end)
    ' "$RUNNER_TEMP/test-prune-verify.json" > /dev/null; then
      cat "$RUNNER_TEMP/test-prune-verify.json"
      echo '::error::The test bucket cleanup could not be verified; refusing to publish a new manifest.'
      exit 1
    fi
  fi
fi

BUCKET_BODY="$(jq -nc --arg id "$BUCKET" '{id:$id,name:$id,public:true,allowed_mime_types:["application/vnd.android.package-archive","application/json"]}')"
BUCKET_UPDATE_BODY="$(jq -nc '{public:true,file_size_limit:null,allowed_mime_types:["application/vnd.android.package-archive","application/json"]}')"
BUCKET_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-bucket.json" -w '%{http_code}' -X POST "$STORAGE_BASE/bucket" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$BUCKET_BODY")"
if [[ "$BUCKET_STATUS" == '409' ]] || jq -e '.code == "BucketAlreadyExists"' "$RUNNER_TEMP/test-bucket.json" > /dev/null 2>&1; then
  UPDATE_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-bucket-update.json" -w '%{http_code}' -X PUT "$STORAGE_BASE/bucket/$BUCKET" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' --data "$BUCKET_UPDATE_BODY")"
  if [[ "$UPDATE_STATUS" != '200' && "$UPDATE_STATUS" != '201' ]]; then
    cat "$RUNNER_TEMP/test-bucket-update.json"
    echo '::error::Could not configure the isolated test update bucket.'
    exit 1
  fi
elif [[ "$BUCKET_STATUS" != '200' && "$BUCKET_STATUS" != '201' ]]; then
  cat "$RUNNER_TEMP/test-bucket.json"
  echo '::error::Could not create the isolated test update bucket.'
  exit 1
fi

APK_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-apk-upload.json" -w '%{http_code}' -X POST "$STORAGE_BASE/object/$BUCKET/$DOWNLOAD_PATH" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/vnd.android.package-archive' -H 'Cache-Control: public, max-age=31536000, immutable' -H 'x-upsert: true' --data-binary "@$APK_PATH")"
if [[ "$APK_STATUS" != '200' && "$APK_STATUS" != '201' ]]; then
  cat "$RUNNER_TEMP/test-apk-upload.json"
  echo '::error::The isolated UnityHub test APK could not be uploaded.'
  exit 1
fi

jq -n \
  --argjson versionCode "$VERSION_CODE" \
  --arg versionName "$VERSION_NAME" \
  --arg releasedAt "$(date -u +'%Y-%m-%dT%H:%M:%SZ')" \
  --arg summary "Pull-request preview from ${GITHUB_HEAD_REF:-branch} at ${GITHUB_SHA:0:12}." \
  --arg downloadPath "$DOWNLOAD_PATH" \
  --arg sha256 "$APK_SHA256" \
  --argjson sizeBytes "$APK_SIZE" \
  --argjson changes "$CHANGES" \
  '{schemaVersion:1,latestVersionCode:$versionCode,latestVersionName:$versionName,minimumSupportedVersionCode:1,releases:[{versionCode:$versionCode,versionName:$versionName,releasedAt:$releasedAt,summary:$summary,changes:$changes,downloadPath:$downloadPath,sha256:$sha256,sizeBytes:$sizeBytes}]}' \
  > "$RUNNER_TEMP/test-manifest.json"

MANIFEST_STATUS="$(curl -sS -o "$RUNNER_TEMP/test-manifest-upload.json" -w '%{http_code}' -X POST "$STORAGE_BASE/object/$BUCKET/manifest.json" "${SUPABASE_AUTH_HEADERS[@]}" -H 'Content-Type: application/json' -H 'Cache-Control: public, max-age=60' -H 'x-upsert: true' --data-binary "@$RUNNER_TEMP/test-manifest.json")"
if [[ "$MANIFEST_STATUS" != '200' && "$MANIFEST_STATUS" != '201' ]]; then
  cat "$RUNNER_TEMP/test-manifest-upload.json"
  echo '::error::The isolated UnityHub test manifest could not be published.'
  exit 1
fi

if ! curl -fsS "$STORAGE_BASE/object/public/$BUCKET/manifest.json?cacheBust=$(date +%s)" -o "$RUNNER_TEMP/published-test-manifest.json"; then
  echo '::error::The published test manifest could not be read back from public Storage.'
  exit 1
fi
if ! jq -e \
  --argjson versionCode "$VERSION_CODE" \
  --arg versionName "$VERSION_NAME" \
  --arg downloadPath "$DOWNLOAD_PATH" \
  --arg sha256 "$APK_SHA256" \
  --argjson sizeBytes "$APK_SIZE" \
  --argjson changes "$CHANGES" \
  '
    .schemaVersion == 1 and
    .latestVersionCode == $versionCode and
    .latestVersionName == $versionName and
    .minimumSupportedVersionCode == 1 and
    (.releases | length) == 1 and
    .releases[0].versionCode == $versionCode and
    .releases[0].versionName == $versionName and
    .releases[0].downloadPath == $downloadPath and
    (.releases[0].sha256 | ascii_downcase) == $sha256 and
    .releases[0].sizeBytes == $sizeBytes and
    .releases[0].changes == $changes
  ' "$RUNNER_TEMP/published-test-manifest.json" > /dev/null; then
  echo '::error::The published test manifest does not match the APK and release metadata uploaded by this workflow.'
  exit 1
fi

{
  echo '## Isolated in-app test update'
  echo
  echo '**Status:** Published successfully.'
  echo
  echo '- Channel: test'
  echo "- Version: ${VERSION_NAME} (${VERSION_CODE})"
  echo "- Source commit: ${GITHUB_SHA:0:12}"
  echo "- APK size: ${APK_SIZE} bytes"
  echo "- Storage bucket: ${BUCKET}"
} >> "$GITHUB_STEP_SUMMARY"
echo "Published isolated UnityHub test build ${VERSION_NAME} to ${BUCKET}."
