# Paper Server 26.2

Paper 26.2 Build 112と、ビルド済みの`GrindstoneEnchanter`プラグインを配置しています。

1. Minecraft EULAを確認する（`eula.txt`は同意済みの`eula=true`に設定済み）
2. PowerShellで`./start.ps1`を実行する
3. サーバーコンソールで`op <プレイヤー名>`を実行する（必要な場合）

Java 25の場所は、既定では次を使用します。

`C:\Users\daruks\.jdks\jdk-25.0.4`

場所が異なる場合は、環境変数`JAVA25_HOME`にJava 25のインストール先を設定してください。

起動時にプロジェクトの`build/libs/GrindstoneEnchanter-1.0.0.jar`を`plugins`へコピーするため、ビルド後はそのまま起動できます。サーバー本体はPaper公式の26.2 Build 112です。ワールド、ログ、設定、EULAファイルはGit管理対象外です。
