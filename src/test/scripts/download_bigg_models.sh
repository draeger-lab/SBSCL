#!/bin/bash
#################################################
# Download BiGG Models (SBML XML) for testing
#
# Usage:
#   source ./src/test/scripts/download_bigg_models.sh [model_id ...]
#   bash   ./src/test/scripts/download_bigg_models.sh [model_id ...]
#
# When no model IDs are passed, downloads all models listed in
# src/test/resources/bigg/bigg_reference_solutions.csv (falling back
# to the BiGG Models v2 API if the CSV is not present).
#################################################

_bigg_is_sourced() {
  [[ "${BASH_SOURCE[0]}" != "${0}" ]]
}

_bigg_download_file() {
  local url="$1"
  local dest="$2"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL --retry 3 --retry-delay 2 -o "$dest" "$url"
  elif command -v wget >/dev/null 2>&1; then
    wget -q --tries=3 -O "$dest" "$url"
  else
    echo "Error: neither 'curl' nor 'wget' is installed." >&2
    return 1
  fi
}

_bigg_fetch_stdout() {
  local url="$1"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL --retry 3 --retry-delay 2 "$url"
  elif command -v wget >/dev/null 2>&1; then
    wget -q --tries=3 -O - "$url"
  else
    echo "Error: neither 'curl' nor 'wget' is installed." >&2
    return 1
  fi
}

_bigg_main() {
  local script_dir bigg_dir models_dir ref_csv
  local base_url="https://bigg.ucsd.edu/static/models"
  local api_url="https://bigg.ucsd.edu/api/v2/models"

  script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)" || return 1
  mkdir -p "$script_dir/../resources/bigg" || return 1
  bigg_dir="$(cd "$script_dir/../resources/bigg" && pwd)" || return 1
  models_dir="$bigg_dir/models"
  ref_csv="$bigg_dir/bigg_reference_solutions.csv"

  if ! command -v gzip >/dev/null 2>&1; then
    echo "Error: 'gzip' is required to decompress BiGG model archives." >&2
    return 1
  fi

  mkdir -p "$models_dir" || return 1

  local -a model_ids=()
  if [[ $# -gt 0 ]]; then
    local arg
    for arg in "$@"; do
      model_ids+=("${arg%.xml}")
    done
  elif [[ -f "$ref_csv" ]]; then
    local line id
    while IFS=',' read -r line _ || [[ -n "$line" ]]; do
      id="$(printf '%s' "$line" | tr -d '\r' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
      id="${id%.xml}"
      [[ -n "$id" ]] && model_ids+=("$id")
    done < "$ref_csv"
  else
    local api_json id
    api_json="$(_bigg_fetch_stdout "$api_url")" || return 1
    while IFS= read -r id; do
      [[ -n "$id" ]] && model_ids+=("$id")
    done < <(
      printf '%s' "$api_json" \
        | grep -oE '"bigg_id"[[:space:]]*:[[:space:]]*"[^"]+"' \
        | sed -E 's/.*"([^"]+)"$/\1/'
    )
  fi

  local total="${#model_ids[@]}"
  if [[ "$total" -eq 0 ]]; then
    echo "Error: no BiGG model IDs found to download." >&2
    return 1
  fi

  local count=0 downloaded=0 skipped=0 failed=0
  local model_id target_xml tmp_gz tmp_xml
  for model_id in "${model_ids[@]}"; do
    count=$((count + 1))
    target_xml="$models_dir/${model_id}.xml"

    if [[ -s "$target_xml" ]]; then
      skipped=$((skipped + 1))
      continue
    fi

    tmp_gz="$models_dir/${model_id}.xml.gz.tmp"
    tmp_xml="$models_dir/${model_id}.xml.tmp"
    rm -f "$tmp_gz" "$tmp_xml"

    echo "[$count/$total] Downloading ${model_id}.xml ..."
    if _bigg_download_file "${base_url}/${model_id}.xml.gz" "$tmp_gz" \
      && gzip -dc "$tmp_gz" > "$tmp_xml" \
      && [[ -s "$tmp_xml" ]]; then
      mv -f "$tmp_xml" "$target_xml"
      rm -f "$tmp_gz"
      downloaded=$((downloaded + 1))
    else
      echo "Error: failed to download or decompress ${model_id}." >&2
      rm -f "$tmp_gz" "$tmp_xml"
      failed=$((failed + 1))
    fi
  done

  if [[ "$failed" -gt 0 ]]; then
    echo "Completed with $failed failure(s) ($downloaded downloaded, $skipped already present)." >&2
    return 1
  fi

  export BIGG_MODELS_PATH="$models_dir"
  echo "BiGG models ready ($downloaded downloaded, $skipped already present)."
  echo "$BIGG_MODELS_PATH"
}

if _bigg_is_sourced; then
  _bigg_main "$@"
  _bigg_status=$?
  unset -f _bigg_is_sourced _bigg_download_file _bigg_fetch_stdout _bigg_main
  return "$_bigg_status"
else
  set -eo pipefail
  _bigg_main "$@"
fi
