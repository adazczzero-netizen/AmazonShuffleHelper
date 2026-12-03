全曲ランダム補助（試作ソース 0.1）

このZIPはAndroid StudioなしでGitHub ActionsからAPKをビルドするためのプロジェクトです。

【APKの作り方】
1. GitHubにサインインし、新しい空のリポジトリを作成します（例：AmazonShuffleHelper）。
2. このZIPをPCで展開します。
3. 展開したフォルダの中身を、GitHubリポジトリの main ブランチ直下へアップロードします。
   .github フォルダも必ず含めてください。
4. GitHubの「Actions」タブを開き、「Build Android APK」を選びます。
5. 「Run workflow」を押します。
6. ビルド完了後、実行結果ページ下部の「Artifacts」から
   AmazonShuffleHelper-debug-apk をダウンロードします。
7. ZIPを展開すると app-debug.apk があります。これをAndroid端末へ移してインストールします。

【アプリの試作仕様】
・開始／停止の切り替えボタン
・通知アクセスを使ってAndroidのMediaSession情報を参照
・Amazon MusicのMediaSessionを優先して次の曲操作を送信
・曲終了の推定後、ランダムに1～20回曲送り（間隔約0.65秒）

【重要な制限】
・これは試作版で、Amazon Musicとの連携・曲終了検知は実機未検証です。
・Amazon Musicが再生時間や曲長をMediaSessionで公開しない場合、終了検知できません。
・Amazon MusicのダウンロードファイルやDRMにはアクセスしません。
・通知アクセス許可が必要です。許可する前に、Androidの設定画面でアプリ名を確認してください。
・APKはGitHub Actionsが生成するDebug版です。Playストア配布用ではありません。
・GitHubのアカウント作成やリポジトリ公開範囲の設定はユーザー側で必要です。
