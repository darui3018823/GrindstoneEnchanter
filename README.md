# GrindstoneEnchanter

Minecraft Java Edition 26.3 / 26.4.1向けのFabric Mod（Kotlin）です。サーバー側だけに入れれば動き、クライアントはバニラのままで使えます。シングルプレイでもクライアントに入れれば動きます。

砥石の上スロットにエンチャント済みアイテム、下スロットに通常の本（`BOOK`）を置くと、結果スロットにエンチャント本を表示します。結果を取り出すと、次の処理を行います。

- 上スロットのアイテムからエンチャントをすべて除去
- 下スロットの本を1冊消費
- 取り出したエンチャント本をプレイヤーへ渡す

### エンチャントを選んで取り出す

結果スロットを**右クリック**すると、選択画面が開きます（エンチャントが2種類以上あるとき）。欲しいものをクリックして複数選び、次のどちらかを押します。

- 砥石: 1種類ずつ別のエンチャント本にする（選んだ数だけ本を消費）
- 本: 選んだものを1冊のエンチャント本にまとめる（本を1冊消費）

選ばなかったエンチャントは元のアイテムに残ります。アイテムと余った本は、画面を閉じるとインベントリへ戻ります。

### エンチャント本を分解する

上スロットには、エンチャントが2種類以上入ったエンチャント本も置けます。右クリックの選択画面はアイテムと同じです。左クリックで取ると、先頭の1種類だけを別の本に分けます。すべて取り出したエンチャント本は普通の本に戻ります。

バニラの砥石と違い、経験値は出ません。それ以外の組み合わせ（修理や単体の研磨）はバニラどおりに動きます。

## 必要なもの

- Fabric Loader 0.20.1以上
- Fabric Language Kotlin 1.14.4以上
- Java 25

Fabric APIは使っていません。

## ビルド

```powershell
$env:JAVA_HOME = $env:JAVA25_HOME
# Minecraft 26.3（gradle.propertiesの既定）
./gradlew.bat build
# Minecraft 26.4.1
./gradlew.bat build -Pminecraft_version=26.4.1 -Pminecraft_dependency='~26.4'
```

生成物は`build/libs/grindstone-enchanter-26.3.0.1.jar`のように、`{MCMajor}.{MCMinor}.{MCPatch}.{BuildNum}`形式のバージョンが付いた名前になります（規則は`CLAUDE.md`参照）。サーバーの`mods`フォルダへ、Fabric Language Kotlinと一緒に入れてください。

### 既定を26.4.1へ移すとき

26.3対応が要らなくなったら、`gradle.properties`の`minecraft_version`を`26.4.1`、`minecraft_dependency`を`~26.4`にし、`.github/workflows/build.yml`と`.github/workflows/release.yml`から26.3の行を消してください。`src/mc26_3`も不要になります。

Minecraftの版でAPIが違う部分は`src/mc26_3/kotlin`と`src/mc26_4/kotlin`に分けています（26.4で`Slot`のコンストラクタに`Slot.Section`が増えたため）。ビルド時に`minecraft_version`に合う方だけが使われます。

## Paper版について

1.x系はPaper 26.2向けのプラグインでした。2.0.0からFabric Modとして書き直したため、Paper版のコードは削除しています。必要な場合はコミット`2312aa5`以前の履歴から取り出せます。
