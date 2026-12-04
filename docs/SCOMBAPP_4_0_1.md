# ScombApp 4.0.1の互換性調査

| 項目 | 値 |
| --- | --- |
| 調査日 | 2026-12-05（日本時間） |
| versionName / versionCode | 4.0.1 / 102 |
| package | `jp.ac.shibaura_it.sic.scombmobile` |
| Dart / ABI | 3.12.2 / arm64-v8a |
| minSdk / targetSdk | 28 / 36 |
| base APK SHA-256 | `3d92c97b378932a55a212c025cc5fdddc66b088461865464f604cc5c95ce4f1f` |
| ARM64 split SHA-256 | `2fb1c2cd693d7cd794a27f104499b825b9780da568bf0daebcd8e6204a0dc415` |
| libapp.so SHA-256 | `0ef85a70e2c4c328d9193d10aaeb483cb926a81c0cf96cb8a0dff3e992945793` |

## 確認できた変更

4.0.1には`package:scomb_mobile_api/`のOpenAPI生成クライアントが追加されています。既存APIのパスと主要JSONキー、Bearer認証関連の文字列は引き続き含まれています。3.8.0の詳細な処理追跡結果は[従来の調査記録](SCOMBAPP_3_8_0.md)を参照してください。

| HTTPメソッド | パス | 生成クライアント名 |
| --- | --- | --- |
| GET | `/smob/api/bulletin_list` | `smobApiBulletinListGetWithHttpInfo` |
| GET | `/smob/api/bulletin_img/{image_identifier}` | `smobApiBulletinImgImageIdentifierGetWithHttpInfo` |

`BulletinData.fromJson`、`fetchBulletinList`、`fetchBulletinImageBytes`、`detectNewBulletins`、`BulletinLikeDao`のシンボルも確認しました。公式アプリには掲示物一覧・画像、新着検出、ローカルのお気に入りに関連する処理が含まれます。

## SUKOMBUの変更

- お知らせのトップバーから掲示板を閲覧できる画面を追加。検索、詳細、画像、既読、お気に入りを実装する。
- 自端末の登録済みFCMトークンをログアウト時に解除する。解除に失敗してもローカルのセッションを消去する。
- `customizedNumberOfCredit`を通常の単位数と別に保存し、時間割更新時に既知の値を保持する。
- Room 5から6への非破壊マイグレーションを追加する。

## 確度と未検証事項

4.0.1で行った確認はマニフェスト、バイナリの文字列・シンボルの調査に限ります。新しい掲示板APIのJSON構造は確定していません。SUKOMBUの掲示板パーサーは一覧または候補の一覧ラッパーを受理し、識別子・画像・リンクなどの候補キーを安全に変換しますが、実際のレスポンスとの互換性は要検証です。

大学への試験リクエスト、ログイン、実運用データの取得は実施していません。認証情報・実ユーザーのレスポンスは記録していません。
