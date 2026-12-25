# 背景音樂

- 檔案：`app/src/main/res/raw/music.ogg`（2 分 52 秒，整首循環）
- 曲名與作者：Menu Loop，Umplix
- 來源：https://opengameart.org/content/menu-loop-0
- 授權：CC0，來源頁註明不必標示作者。2026-12-25 確認。
- 處理：原檔 `menu_loop.wav`（66 MB）轉成 Ogg Vorbis，沒有剪短。

## 換歌

把新的音檔轉成 Ogg，用同樣的檔名 `music.ogg` 蓋掉即可，程式不用改，並更新上面的來源與授權：

```
ffmpeg -i 新歌.wav -c:a libvorbis -q:a 1 music.ogg
```

音量在 `Music.java` 的 `VOLUME`。
