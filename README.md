# GrindstoneEnchanter

Paper 26.2向けのKotlinプラグインです。

砥石の上スロットにエンチャント済みアイテム、下スロットに通常の本（`BOOK`）を置くと、結果スロットにエンチャント本を表示します。結果を取り出すと、次の処理を行います。

- 上スロットのアイテムからエンチャントをすべて除去
- 下スロットの本を1冊消費
- 取り出したエンチャント本をプレイヤーへ渡す

## ビルド

Paper 26.2のサーバー実行にはJava 25以上が必要です。このプラグインのクラスファイルはJava 21向けに生成します。

```powershell
$env:JAVA_HOME = $env:JAVA25_HOME
./gradlew.bat build
```

生成物は`build/libs/GrindstoneEnchanter-1.0.0.jar`です。Paperサーバーの`plugins`フォルダへコピーして使用してください。
