#!/usr/bin/env bash
# Uploads an APK to AppGallery Connect, sets the store listing in each language, and can submit it for review.
#
# Usage: appgallery-upload.sh <file.apk>
# Environment:
#   AGC_CLIENT_ID, AGC_CLIENT_SECRET  an AppGallery Connect API client (Users and permissions > API key > Connect API)
#   AGC_APP_ID                        the app's ID in AppGallery Connect
#   AGC_SUBMIT                        "true" to submit for review after the upload (default: false)
#   LISTING_DIR                       the per-language listings: <lang>/name.txt, short.txt, description.txt and
#                                     whatsnew.txt (default: store/listing)
set -euo pipefail

apk=${1:?usage: $0 <file.apk>}
: "${AGC_CLIENT_ID:?}" "${AGC_CLIENT_SECRET:?}" "${AGC_APP_ID:?}"
submit=${AGC_SUBMIT:-false}
listing=${LISTING_DIR:-store/listing}
api=https://connect-api.cloud.huawei.com/api

# Fails on any answer whose ret.code isn't 0, and prints it
check() {
  local what=$1 body=$2
  if [[ $(jq -r '.ret.code // 0' <<<"$body") != 0 ]]; then
    echo "::error::$what failed: $body" >&2
    return 1
  fi
}

echo "Getting an access token"
token=$(curl -sS --fail-with-body "$api/oauth2/v1/token" \
  -H 'Content-Type: application/json' \
  -d "$(jq -n --arg id "$AGC_CLIENT_ID" --arg secret "$AGC_CLIENT_SECRET" \
        '{grant_type: "client_credentials", client_id: $id, client_secret: $secret}')" \
  | jq -r '.access_token // empty')
[[ -n $token ]] || { echo "::error::No access token: check AGC_CLIENT_ID and AGC_CLIENT_SECRET" >&2; exit 1; }
echo "::add-mask::$token"
auth=(-H "client_id: $AGC_CLIENT_ID" -H "Authorization: Bearer $token")

name=$(basename "$apk")
size=$(stat -c %s "$apk")

echo "Asking where to upload $name ($size bytes)"
body=$(curl -sS --fail-with-body -G "$api/publish/v2/upload-url/for-obs" "${auth[@]}" \
  --data-urlencode "appId=$AGC_APP_ID" \
  --data-urlencode "fileName=$name" \
  --data-urlencode "contentLength=$size")
check "Getting the upload URL" "$body"
url=$(jq -r '.urlInfo.url' <<<"$body")
object=$(jq -r '.urlInfo.objectId' <<<"$body")
mapfile -t headers < <(jq -r '.urlInfo.headers // {} | to_entries[] | "-H\n\(.key): \(.value)"' <<<"$body")

echo "Uploading"
curl -sS --fail-with-body -X PUT "$url" "${headers[@]}" --upload-file "$apk" >/dev/null

echo "Attaching the file to the app"
body=$(curl -sS --fail-with-body -X PUT "$api/publish/v2/app-file-info?appId=$AGC_APP_ID" "${auth[@]}" \
  -H 'Content-Type: application/json' \
  -d "$(jq -n --arg name "$name" --arg url "$object" '{fileType: 5, files: [{fileName: $name, fileDestUrl: $url}]}')")
check "Attaching the file" "$body"

# Each text and its limit in AppGallery
text() {
  local file=$1 max=$2
  [[ -f $file ]] || { echo "::warning::$file is missing" >&2; return 1; }
  local value
  value=$(<"$file")
  value=${value%$'\n'}
  (( ${#value} <= max )) || { echo "::warning::$file has ${#value} characters, over AppGallery's $max" >&2; return 1; }
  printf '%s' "$value"
}

# store/listing/<folder> -> AppGallery language code. A language the store page doesn't have yet is added: AppGallery
# needs its name for that, so the whole listing is sent every time, which also keeps the store in step with the repo
declare -A langs=([en]=en-US [fr]=fr-FR [ar]=ar)
for folder in en fr ar; do
  lang=${langs[$folder]} dir="$listing/$folder"
  [[ -d $dir ]] || continue
  if ! { app_name=$(text "$dir/name.txt" 64) && brief=$(text "$dir/short.txt" 80) \
      && desc=$(text "$dir/description.txt" 8000) && news=$(text "$dir/whatsnew.txt" 500); }; then
    echo "::warning::Skipped the $lang listing: set it by hand in AppGallery Connect"
    continue
  fi
  echo "Setting the $lang listing"
  body=$(curl -sS --fail-with-body -X PUT "$api/publish/v2/app-language-info?appId=$AGC_APP_ID" "${auth[@]}" \
    -H 'Content-Type: application/json' \
    -d "$(jq -n --arg lang "$lang" --arg name "$app_name" --arg brief "$brief" --arg desc "$desc" --arg news "$news" \
          '{lang: $lang, appName: $name, briefInfo: $brief, appDesc: $desc, newFeatures: $news}')") || true
  # The file is already up by now: a bad text shouldn't lose it, so it only warns
  check "The $lang listing" "$body" || echo "::warning::Set the $lang listing by hand in AppGallery Connect"
done

if [[ $submit != true ]]; then
  echo "Uploaded. Not submitted: review the draft in AppGallery Connect and submit it there."
  exit 0
fi

# AppGallery checks the file after the upload, and refuses to submit until it's done
for attempt in {1..10}; do
  echo "Submitting for review (attempt $attempt)"
  body=$(curl -sS -X POST "$api/publish/v2/app-submit?appId=$AGC_APP_ID" "${auth[@]}")
  if check "Submitting" "$body" 2>/dev/null; then
    echo "Submitted for review."
    exit 0
  fi
  echo "Not yet: $body"
  sleep 60
done
echo "::error::Still couldn't submit after 10 minutes: submit it in AppGallery Connect" >&2
exit 1
