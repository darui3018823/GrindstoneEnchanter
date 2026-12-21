# Grindstone Enchanter

## バージョン規則

.NETの4桁の慣習に合わせ、バージョンは次の形にする。

```text
{MinecraftMajor}.{MinecraftMinor}.{MinecraftPatch}.{BuildNum}
```

- 最初の3つは、そのjarが対象とするMinecraftの版をそのまま使う。
  - パッチ番号のない版は`0`で埋める。Minecraft 26.3向けは`26.3.0.x`、26.4.1向けは`26.4.1.x`。
- `BuildNum`は、同じMinecraftの版に対して何回目に出したビルドかを表す。`0`から始める。
  - 修正でも機能追加でも、配布するたびに1つ上げる。
  - 対象のMinecraftの版が上がったら`0`に戻す。
  - 既存の番号を上書きして使い回さない。
- 手で書くのは`gradle.properties`の`build_number`だけ。`version`は`build.gradle`が`minecraft_version`と`build_number`から組み立てる。
- 複数のMinecraftの版を同時に出すときは、全部のjarで同じ`BuildNum`を使う。
  - 例: `build_number=0`なら、26.3向けは`26.3.0.0`、26.4.1向けは`26.4.1.0`。

## リリース

- タグは`v`に、いちばん新しいMinecraftの版向けのバージョンを付けたものにする(例: `v26.4.1.0`)。
- タグをpushすると`.github/workflows/release.yml`が対応するすべての版のjarをビルドし、GitHub Releaseに載せる。タグとjarのバージョンが合わないとワークフローは失敗する。
- リリース前に`build_number`を上げ、そのコミットにタグを付ける。

## 対応するMinecraftの版

- `gradle.properties`の`minecraft_version`が既定の版(今は26.3)。他の版は`-Pminecraft_version`などで上書きしてビルドする。
- 対応する版の一覧は`.github/workflows/build.yml`と`.github/workflows/release.yml`のmatrix / ステップ。版を足したり減らしたりするときは両方を直す。
