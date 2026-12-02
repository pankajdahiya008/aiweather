#!/bin/sh
# Slingshot on-save hook: fast, non-mutating guard for JavaScript and Java files.
# The hook intentionally reports guidance instead of rewriting developer files.
set -eu

changed_file="${1:-}"
case "$changed_file" in
  *.java)
    printf '%s\n' "Slingshot hook: Java change detected; run mvn test before commit." ;;
  *.js|*.jsx|*.css)
    printf '%s\n' "Slingshot hook: frontend change detected; run npm run build in frontend." ;;
  *)
    printf '%s\n' "Slingshot hook: saved file does not require a project-specific check." ;;
esac
