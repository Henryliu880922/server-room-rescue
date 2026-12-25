#!/usr/bin/env zsh
set -euo pipefail

# 固定用三個「終端機」視窗：匯出 AAB、單元測試、GitHub 上傳。
#
#   ./open_terminals.zsh          開好三個視窗，已經開著的不會重開
#   ./open_terminals.zsh aab      在「匯出 AAB」視窗匯出
#   ./open_terminals.zsh test     在「單元測試」視窗跑測試
#   ./open_terminals.zsh github   在「GitHub 上傳」視窗推上 GitHub
#
# 用視窗標題認視窗，不會動到其他終端機視窗。跑完都會回到命令列。
PROJECT_DIR="/Users/liubinghong/AndroidStudioProjects/ServerRoomRescue"

# 參數：標題、要執行的指令（空白就只開視窗）、第幾個視窗
run_in_window() {
  osascript - "$1" "$2" "$3" "$PROJECT_DIR" <<'APPLESCRIPT'
on run argv
  set {theTitle, theCommand, theIndex, theFolder} to argv
  tell application "Terminal"
    set theTab to missing value
    set theWindow to missing value
    repeat with w in windows
      try
        repeat with t in tabs of w
          if custom title of t is theTitle then
            set theTab to contents of t
            set theWindow to contents of w
          end if
        end repeat
      end try
    end repeat

    if theTab is missing value then
      set theTab to do script "cd " & quoted form of theFolder & " && clear"
      set custom title of theTab to theTitle
      set title displays custom title of theTab to true
      -- 最前面的不一定是新視窗，所以用 tty 找
      set theTty to tty of theTab
      repeat with w in windows
        try
          if tty of tab 1 of w is theTty then set theWindow to contents of w
        end try
      end repeat
      set stagger to ((theIndex as integer) - 1) * 60
      set position of theWindow to {60 + stagger, 80 + stagger}
      delay 1
    else if theCommand is not "" and busy of theTab then
      error "「" & theTitle & "」視窗還在執行，等它跑完再試" number 1000
    end if

    if theCommand is not "" then
      do script theCommand in theTab
      set index of theWindow to 1
      activate
    end if
  end tell
end run
APPLESCRIPT
}

aab()    { run_in_window "機房救火｜匯出 AAB" "$1" 1 }
tests()  { run_in_window "機房救火｜單元測試" "$1" 2 }
github() { run_in_window "機房救火｜GitHub 上傳" "$1" 3 }

case "${1:-}" in
  "")     aab ""; tests ""; github "" ;;
  aab)    aab "./build_play_release.zsh" ;;
  test)   tests "./run_unit_tests.zsh" ;;
  github) github "./push_github.zsh" ;;
  *)      echo "用法：./open_terminals.zsh [aab|test|github]"; exit 1 ;;
esac
