#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
TEMP_ROOT="$(mktemp -d)"
trap 'rm -rf "$TEMP_ROOT"' EXIT

MOCK_BIN="$TEMP_ROOT/bin"
WORKSPACE="$TEMP_ROOT/workspace"
RUNNER_TEMP_DIR="$TEMP_ROOT/runner"
mkdir -p "$MOCK_BIN" "$WORKSPACE/.github/scripts" \
  "$WORKSPACE/app/build/outputs/apk/debug" "$WORKSPACE/app-updates" \
  "$RUNNER_TEMP_DIR"

cp "$ROOT_DIR/.github/scripts/publish-test-update.sh" "$WORKSPACE/.github/scripts/"
cat > "$WORKSPACE/app-updates/release-notes.json" <<'JSON'
{
  "latestVersionCode": 72,
  "latestVersionName": "0.72.0",
  "releases": [
    {
      "versionCode": 72,
      "versionName": "0.72.0",
      "changes": ["UnityHub test fixture release"]
    }
  ]
}
JSON
APK_PATH="$WORKSPACE/app/build/outputs/apk/debug/app-debug.apk"
printf 'offline mocked UnityHub APK fixture\n' > "$APK_PATH"

MOCK_CURRENT_MANIFEST="$TEMP_ROOT/current-test-manifest.json"
MOCK_OBJECTS_BEFORE="$TEMP_ROOT/test-objects-before.json"
MOCK_OBJECTS_AFTER="$TEMP_ROOT/test-objects-after.json"
MOCK_DELETE_BODY="$TEMP_ROOT/delete-request.json"
MOCK_PRUNED_MARKER="$TEMP_ROOT/pruned.marker"

cat > "$MOCK_CURRENT_MANIFEST" <<'JSON'
{"schemaVersion":1,"latestVersionCode":100001,"latestVersionName":"0.72.0-test.1","minimumSupportedVersionCode":1,"releases":[{"versionCode":100001,"versionName":"0.72.0-test.1","downloadPath":"releases/100001/UnityHub-0.72.0-test.1.apk"}]}
JSON
cat > "$MOCK_OBJECTS_BEFORE" <<'JSON'
{"hasNext":false,"nextCursor":null,"folders":[],"objects":[
{"name":"releases/100001/UnityHub-0.72.0-test.1.apk","id":"object-1","created_at":"2026-12-01T00:00:00Z"},
{"name":"releases/100002/UnityHub-0.72.0-test.2.apk","id":"object-2","created_at":"2026-12-02T00:00:00Z"},
{"name":"releases/100003/UnityHub-0.72.0-test.3.apk","id":"object-3","created_at":"2026-12-03T00:00:00Z"},
{"name":"releases/100004/UnityHub-0.72.0-test.4.apk","id":"object-4","created_at":"2026-12-04T00:00:00Z"},
{"name":"releases/100005/UnityHub-0.72.0-test.5.apk","id":"object-5","created_at":"2026-12-05T00:00:00Z"},
{"name":"releases/100006/UnityHub-0.72.0-test.6.apk","id":"object-6","created_at":"2026-12-06T00:00:00Z"},
{"name":"releases/100007/UnityHub-0.72.0-test.7.apk","id":"object-7","created_at":"2026-12-07T00:00:00Z"}
]}
JSON
cat > "$MOCK_OBJECTS_AFTER" <<'JSON'
{"hasNext":false,"nextCursor":null,"folders":[],"objects":[
{"name":"releases/100001/UnityHub-0.72.0-test.1.apk","id":"object-1","created_at":"2026-12-01T00:00:00Z"},
{"name":"releases/100003/UnityHub-0.72.0-test.3.apk","id":"object-3","created_at":"2026-12-03T00:00:00Z"},
{"name":"releases/100004/UnityHub-0.72.0-test.4.apk","id":"object-4","created_at":"2026-12-04T00:00:00Z"},
{"name":"releases/100005/UnityHub-0.72.0-test.5.apk","id":"object-5","created_at":"2026-12-05T00:00:00Z"},
{"name":"releases/100006/UnityHub-0.72.0-test.6.apk","id":"object-6","created_at":"2026-12-06T00:00:00Z"},
{"name":"releases/100007/UnityHub-0.72.0-test.7.apk","id":"object-7","created_at":"2026-12-07T00:00:00Z"}
]}
JSON

cat > "$MOCK_BIN/curl" <<'CURL'
#!/usr/bin/env bash
set -euo pipefail

method='GET'
output_file=''
data_binary=''
url=''
print_status='false'

while [[ $# -gt 0 ]]; do
  case "$1" in
    -X)
      method="$2"
      shift 2
      ;;
    -o)
      output_file="$2"
      shift 2
      ;;
    -w)
      print_status='true'
      shift 2
      ;;
    --data-binary|--data)
      data_binary="$2"
      shift 2
      ;;
    -H)
      shift 2
      ;;
    -*)
      shift
      ;;
    https://*)
      url="$1"
      shift
      ;;
    *)
      shift
      ;;
  esac
done

if [[ -z "$url" ]]; then
  echo 'mock curl did not receive a URL' >&2
  exit 2
fi

printf '%s %s\n' "$method" "$url" >> "$MOCK_CURL_LOG"
status='200'
body='{}'
readback='false'

case "$method $url" in
  "GET https://"*"/storage/v1/object/public/unityhub-updates-test/manifest.json")
    readback='true'
    if [[ -z "$output_file" ]]; then
      echo 'missing output file for existing manifest' >&2
      exit 2
    fi
    cp "$MOCK_CURRENT_MANIFEST" "$output_file"
    ;;
  "POST https://"*"/storage/v1/object/list-v2/unityhub-updates-test")
    readback='true'
    if [[ -f "$MOCK_PRUNED_MARKER" ]]; then
      cp "$MOCK_OBJECTS_AFTER" "$output_file"
    else
      cp "$MOCK_OBJECTS_BEFORE" "$output_file"
    fi
    ;;
  "DELETE https://"*"/storage/v1/object/unityhub-updates-test")
    if [[ "$data_binary" != '{"prefixes":["releases/100002/UnityHub-0.72.0-test.2.apk"]}' ]]; then
      echo "unexpected Storage deletion body: $data_binary" >&2
      exit 2
    fi
    printf '%s' "$data_binary" > "$MOCK_DELETE_BODY"
    touch "$MOCK_PRUNED_MARKER"
    status='200'
    body='[]'
    ;;
  "POST https://"*"/storage/v1/bucket")
    status='409'
    body='{"code":"BucketAlreadyExists"}'
    ;;
  "PUT https://"*"/storage/v1/bucket/unityhub-updates-test")
    status='200'
    ;;
  "POST https://"*"/storage/v1/object/unityhub-updates-test/releases/"*)
    status='200'
    ;;
  "POST https://"*"/storage/v1/object/unityhub-updates-test/manifest.json")
    status='200'
    data_path="$(printf '%s' "$data_binary" | cut -c 2-)"
    if [[ "$data_binary" != @* || ! -f "$data_path" ]]; then
      echo 'mock curl could not read the manifest upload body' >&2
      exit 2
    fi
    cp "$data_path" "$MOCK_PUBLISHED_MANIFEST"
    ;;
  "GET https://"*"/storage/v1/object/public/unityhub-updates-test/manifest.json?cacheBust="*)
    readback='true'
    if [[ ! -f "$MOCK_PUBLISHED_MANIFEST" || -z "$output_file" ]]; then
      echo 'mock curl could not read back the uploaded manifest' >&2
      exit 2
    fi
    cp "$MOCK_PUBLISHED_MANIFEST" "$output_file"
    ;;
  *)
    status='500'
    body='{"error":"unexpected_mock_request"}'
    ;;
esac

if [[ -n "$output_file" && "$readback" != 'true' ]]; then
  printf '%s' "$body" > "$output_file"
fi

if [[ "$print_status" == 'true' ]]; then
  printf '%s' "$status"
else
  printf '%s' "$body"
fi
CURL
chmod +x "$MOCK_BIN/curl"

export PATH="$MOCK_BIN:$PATH"
export RUNNER_TEMP="$RUNNER_TEMP_DIR"
export GITHUB_STEP_SUMMARY="$TEMP_ROOT/step-summary.md"
export MOCK_CURL_LOG="$TEMP_ROOT/curl-requests.log"
export MOCK_PUBLISHED_MANIFEST="$TEMP_ROOT/published-manifest.json"
export MOCK_CURRENT_MANIFEST="$MOCK_CURRENT_MANIFEST"
export MOCK_OBJECTS_BEFORE="$MOCK_OBJECTS_BEFORE"
export MOCK_OBJECTS_AFTER="$MOCK_OBJECTS_AFTER"
export MOCK_DELETE_BODY="$MOCK_DELETE_BODY"
export MOCK_PRUNED_MARKER="$MOCK_PRUNED_MARKER"
export SUPABASE_URL='https://mock-storage.invalid'
export SUPABASE_SECRET_KEY='sb_secret_mock_test_key'
export GITHUB_RUN_NUMBER='867'
export GITHUB_HEAD_REF='feat/test-publisher-offline-check'
export GITHUB_SHA='0123456789abcdef0123456789abcdef01234567'
: > "$MOCK_CURL_LOG"
: > "$GITHUB_STEP_SUMMARY"

fail() {
  echo "FAIL: $1" >&2
  exit 1
}

expect_preflight_failure() {
  local case_name="$1"
  shift
  : > "$MOCK_CURL_LOG"
  if (cd "$WORKSPACE" && env "$@" bash .github/scripts/publish-test-update.sh) \
      > "$TEMP_ROOT/$case_name.log" 2>&1; then
    fail "$case_name unexpectedly succeeded"
  fi
  if [[ -s "$MOCK_CURL_LOG" ]]; then
    fail "$case_name reached the mocked Storage API before rejecting its inputs"
  fi
}

expect_preflight_failure missing-signing-key STABLE_SIGNING_ENABLED=false
expect_preflight_failure publishable-key-rejected \
  STABLE_SIGNING_ENABLED=true SUPABASE_SECRET_KEY=sb_publishable_not_for_upload
expect_preflight_failure invalid-run-number \
  STABLE_SIGNING_ENABLED=true GITHUB_RUN_NUMBER=not-a-number

mv "$APK_PATH" "$APK_PATH.moved"
expect_preflight_failure missing-apk STABLE_SIGNING_ENABLED=true GITHUB_RUN_NUMBER=868
mv "$APK_PATH.moved" "$APK_PATH"

TEST_RUN_NUMBER='867'
EXPECTED_VERSION_CODE="$((100000 + TEST_RUN_NUMBER))"
EXPECTED_VERSION_NAME="0.72.0-test.$TEST_RUN_NUMBER"
EXPECTED_SHA256="$(sha256sum "$APK_PATH" | awk '{print $1}')"
EXPECTED_SIZE="$(stat -c '%s' "$APK_PATH")"
: > "$MOCK_CURL_LOG"

(
  cd "$WORKSPACE"
  env STABLE_SIGNING_ENABLED=true bash .github/scripts/publish-test-update.sh
)

[[ -f "$MOCK_PUBLISHED_MANIFEST" ]] || fail 'the mock publisher did not capture the manifest'
jq -e \
  --argjson code "$EXPECTED_VERSION_CODE" \
  --arg name "$EXPECTED_VERSION_NAME" \
  --arg sha "$EXPECTED_SHA256" \
  --argjson size "$EXPECTED_SIZE" \
  '
    .schemaVersion == 1 and
    .latestVersionCode == $code and
    .latestVersionName == $name and
    (.releases | length) == 1 and
    .releases[0].versionCode == $code and
    .releases[0].versionName == $name and
    .releases[0].downloadPath == ("releases/" + ($code | tostring) + "/UnityHub-" + $name + ".apk") and
    (.releases[0].sha256 | ascii_downcase) == $sha and
    .releases[0].sizeBytes == $size
  ' "$MOCK_PUBLISHED_MANIFEST" > /dev/null || fail 'the published manifest did not match the APK fixture'

[[ -f "$MOCK_DELETE_BODY" ]] || fail 'the publisher did not prune stale test APKs'
jq -e '.prefixes == ["releases/100002/UnityHub-0.72.0-test.2.apk"]' "$MOCK_DELETE_BODY" > /dev/null ||
  fail 'the publisher did not restrict deletion to the stale APK while retaining the active and five newest APKs'
[[ -f "$MOCK_PRUNED_MARKER" ]] || fail 'the publisher did not verify the pruned object listing'

grep -F 'unityhub-updates-test' "$MOCK_CURL_LOG" > /dev/null ||
  fail 'the publisher did not use the isolated test bucket'
if grep -Eq '/unityhub-updates(/|$)' "$MOCK_CURL_LOG"; then
  fail 'the test publisher attempted to write to the stable update bucket'
fi

echo 'PASS: test publisher rejects unsafe inputs without network access, prunes only stale test APKs via the Storage API, retains the active manifest APK and five newest APKs, publishes to the isolated test bucket, and verifies the read-back manifest.'
